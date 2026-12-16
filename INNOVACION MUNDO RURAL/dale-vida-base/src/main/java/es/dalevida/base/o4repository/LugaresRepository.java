package es.dalevida.base.o4repository;

import es.dalevida.base.o4repository.bbdd.ConexionBD;
import es.dalevida.base.o4repository.modelo.Lugar;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * REPOSITORIO de lugares (JDBC).
 *
 * Correspondencia con lo que ya conoces de clase:
 *
 *   EmpleadosJdbcRepository        LugaresRepository
 *   -----------------------        -----------------------------
 *   crear(emp)                     crear(lugar)        -> INSERT ... RETURNING id
 *   modificar(emp, original)       modificar(lugar)    -> UPDATE ... WHERE id = ?
 *   eliminar(id)                   eliminar(id)        -> DELETE
 *   buscarPorId(id)                buscarPorId(id)     -> SELECT ... WHERE
 *   listarTodos()                  buscar(texto, cat)  -> SELECT con filtros opcionales
 */
public class LugaresRepository {

    /** Como máximo se devuelven estas filas en una búsqueda (para no traer miles de golpe). */
    public static final int MAXIMO_RESULTADOS = 500;

    /**
     * SELECT base: lugares + nombre y provincia de su municipio (JOIN).
     * JOIN normal (no LEFT): todo lugar tiene municipio, la tabla lo obliga.
     */
    private static final String SELECT_LUGARES =
            "SELECT l.id, l.nombre, l.categoria, l.codigo_ine, l.direccion, l.telefono, "
            + "l.horario, l.latitud, l.longitud, "
            + "m.nombre AS municipio_nombre, m.provincia AS municipio_provincia "
            + "FROM dalevida_base.lugares l "
            + "JOIN dalevida_base.municipios m ON m.codigo_ine = l.codigo_ine";

    /**
     * INSERT de un lugar.
     *
     * El id lo pone la base de datos. Con "RETURNING id" nos lo devuelve en la
     * misma sentencia, por eso se usa executeQuery() y no executeUpdate().
     *
     * @return id que ha puesto la base de datos
     */
    public long crear(Lugar l) throws SQLException {
        String sql = "INSERT INTO dalevida_base.lugares "
                + "(nombre, categoria, codigo_ine, direccion, telefono, horario, latitud, longitud) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ConexionBD.ponerParametros(ps,
                    l.getNombre(), l.getCategoria(), l.getCodigoIne(), l.getDireccion(),
                    l.getTelefono(), l.getHorario(), l.getLatitud(), l.getLongitud());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong("id");
            }
        }
    }

    /**
     * UPDATE de un lugar (se localiza por su id, que nunca cambia).
     *
     * @return filas modificadas: 1 = bien; 0 = ya no existía
     */
    public int modificar(Lugar l) throws SQLException {
        String sql = "UPDATE dalevida_base.lugares SET nombre = ?, categoria = ?, codigo_ine = ?, "
                + "direccion = ?, telefono = ?, horario = ?, latitud = ?, longitud = ? "
                + "WHERE id = ?";
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ConexionBD.ponerParametros(ps,
                    l.getNombre(), l.getCategoria(), l.getCodigoIne(), l.getDireccion(),
                    l.getTelefono(), l.getHorario(), l.getLatitud(), l.getLongitud(),
                    l.getId());   // el último ? es el del WHERE
            return ps.executeUpdate();
        }
    }

    /**
     * DELETE de un lugar.
     *
     * @return filas borradas (0 = no existía)
     */
    public int eliminar(long id) throws SQLException {
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement("DELETE FROM dalevida_base.lugares WHERE id = ?")) {
            ConexionBD.ponerParametros(ps, id);
            return ps.executeUpdate();
        }
    }

    /** Busca un lugar por su id. Optional.empty() si no existe. */
    public Optional<Lugar> buscarPorId(long id) throws SQLException {
        List<Lugar> lista = consultar(SELECT_LUGARES + " WHERE l.id = ?", id);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    /**
     * Busca lugares. Los dos filtros son opcionales (null = sin filtro).
     *
     * La sentencia se construye por trozos, pero los VALORES siempre van
     * como parámetros (?), nunca pegados al texto: así no hay inyección SQL.
     *
     * @param texto     trozo del nombre del lugar o del municipio (sin mayúsculas/minúsculas)
     * @param categoria nombre de la categoría ("FARMACIA"...)
     */
    public List<Lugar> buscar(String texto, String categoria) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_LUGARES).append(" WHERE 1 = 1");
        List<Object> valores = new ArrayList<>();

        if (texto != null) {
            // ILIKE = LIKE sin distinguir mayúsculas. ESCAPE: ver escaparComodines().
            sql.append(" AND (l.nombre ILIKE ? ESCAPE '\\' OR m.nombre ILIKE ? ESCAPE '\\')");
            String patron = "%" + escaparComodines(texto) + "%";
            valores.add(patron);
            valores.add(patron);
        }
        if (categoria != null) {
            sql.append(" AND l.categoria = ?");
            valores.add(categoria);
        }
        // ORDER BY: SQL no garantiza ningún orden si no se pide. LIMIT: tope de filas.
        sql.append(" ORDER BY m.nombre, l.nombre LIMIT ").append(MAXIMO_RESULTADOS);

        return consultar(sql.toString(), valores.toArray());
    }

    /**
     * En LIKE, "%" y "_" son comodines. Si alguien busca "50%" no queremos que
     * el % signifique "cualquier cosa", así que se escapan con "\".
     */
    static String escaparComodines(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** Ejecuta un SELECT de lugares y convierte cada fila en un objeto Lugar. */
    private List<Lugar> consultar(String sql, Object... valores) throws SQLException {
        List<Lugar> resultado = new ArrayList<>();
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ConexionBD.ponerParametros(ps, valores);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {           // next() avanza fila a fila; false cuando no quedan
                    resultado.add(filaALugar(rs));
                }
            }
        }
        return resultado;
    }

    /**
     * Convierte la fila actual del ResultSet en un Lugar.
     * getString/getBigDecimal devuelven null si la columna es NULL (bien).
     * Ojo: getInt/getLong devolverían 0 con un NULL; id nunca es NULL, así que vale.
     */
    private Lugar filaALugar(ResultSet rs) throws SQLException {
        Lugar l = new Lugar();
        l.setId(rs.getLong("id"));
        l.setNombre(rs.getString("nombre"));
        l.setCategoria(rs.getString("categoria"));
        l.setCodigoIne(rs.getString("codigo_ine"));
        l.setDireccion(rs.getString("direccion"));
        l.setTelefono(rs.getString("telefono"));
        l.setHorario(rs.getString("horario"));
        l.setLatitud(rs.getBigDecimal("latitud"));
        l.setLongitud(rs.getBigDecimal("longitud"));
        l.setMunicipioNombre(rs.getString("municipio_nombre"));
        l.setMunicipioProvincia(rs.getString("municipio_provincia"));
        return l;
    }
}
