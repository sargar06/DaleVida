package es.dalevida.base.o4repository;

import es.dalevida.base.o4repository.bbdd.ConexionBD;
import es.dalevida.base.o4repository.modelo.Lugar;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * REPOSITORIO para guardar de golpe los lugares que vienen de un fichero (importación).
 *
 * ¿Por qué no se usa LugaresRepository.crear() uno a uno?
 *   Con Supabase cada viaje por Internet tarda. 3.000 filas, una a una y con una
 *   conexión cada vez, serían varios minutos. Aquí:
 *     - se usa UNA conexión para todo,
 *     - las sentencias se mandan en lotes (addBatch / executeBatch),
 *     - y todo va en UNA transacción: o se guarda el fichero entero, o nada
 *       (si falla a mitad, no se queda medio importado).
 */
public class ImportacionRepository {

    /** Cuántas filas tocó la importación. */
    public record Recuento(int insertadas, int actualizadas, int sinCambios) {
    }

    private static final String INSERT =
            "INSERT INTO dalevida_base.lugares "
            + "(nombre, categoria, codigo_ine, direccion, telefono, horario, latitud, longitud, fuente, id_en_fuente) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    /**
     * El WHERE con "IS DISTINCT FROM" hace que solo se actualice si algo ha cambiado.
     * Así se puede saber cuántos han cambiado de verdad (los demás devuelven 0 filas).
     */
    private static final String UPDATE =
            "UPDATE dalevida_base.lugares SET nombre = ?, categoria = ?, codigo_ine = ?, direccion = ?, "
            + "telefono = ?, horario = ?, latitud = ?, longitud = ? "
            + "WHERE id = ? AND (nombre, categoria, codigo_ine, direccion, telefono, horario, latitud, longitud) "
            + "IS DISTINCT FROM (?, ?, ?, ?, ?, ?, ?::numeric, ?::numeric)";

    /**
     * Guarda los lugares de una fuente: los nuevos se insertan, los que ya estaban se actualizan.
     *
     * @param fuente    nombre corto de la fuente (ej. "JCCM_RURALES")
     * @param porClave  cada lugar con su id_en_fuente (la clave que lo reconoce en esa fuente)
     */
    public Recuento guardar(String fuente, Map<String, Lugar> porClave) throws SQLException {
        try (Connection con = ConexionBD.abrir()) {
            con.setAutoCommit(false);     // empieza la transacción: nada se guarda hasta commit()
            try {
                Map<String, Long> existentes = idsExistentes(con, fuente);
                int insertadas = 0;
                int actualizadas = 0;
                int sinCambios = 0;

                try (PreparedStatement insert = con.prepareStatement(INSERT);
                     PreparedStatement update = con.prepareStatement(UPDATE)) {

                    for (Map.Entry<String, Lugar> e : porClave.entrySet()) {
                        Lugar l = e.getValue();
                        Long id = existentes.get(e.getKey());
                        if (id == null) {
                            ConexionBD.ponerParametros(insert,
                                    l.getNombre(), l.getCategoria(), l.getCodigoIne(), l.getDireccion(),
                                    l.getTelefono(), l.getHorario(), l.getLatitud(), l.getLongitud(),
                                    fuente, e.getKey());
                            insert.addBatch();     // se apunta; se manda luego todo junto
                            insertadas++;
                        } else {
                            ConexionBD.ponerParametros(update,
                                    l.getNombre(), l.getCategoria(), l.getCodigoIne(), l.getDireccion(),
                                    l.getTelefono(), l.getHorario(), l.getLatitud(), l.getLongitud(),
                                    id,
                                    l.getNombre(), l.getCategoria(), l.getCodigoIne(), l.getDireccion(),
                                    l.getTelefono(), l.getHorario(), l.getLatitud(), l.getLongitud());
                            update.addBatch();
                        }
                    }
                    insert.executeBatch();
                    for (int filas : update.executeBatch()) {   // 1 = cambió, 0 = estaba igual
                        if (filas > 0) {
                            actualizadas++;
                        } else {
                            sinCambios++;
                        }
                    }
                }
                con.commit();             // ahora sí se guarda todo
                return new Recuento(insertadas, actualizadas, sinCambios);
            } catch (SQLException ex) {
                con.rollback();           // algo falló: se deshace todo
                throw ex;
            }
        }
    }

    /** id_en_fuente -> id de los lugares que ya hay de esa fuente (una sola consulta). */
    private Map<String, Long> idsExistentes(Connection con, String fuente) throws SQLException {
        Map<String, Long> ids = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id_en_fuente, id FROM dalevida_base.lugares WHERE fuente = ?")) {
            ConexionBD.ponerParametros(ps, fuente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.put(rs.getString("id_en_fuente"), rs.getLong("id"));
                }
            }
        }
        return ids;
    }
}
