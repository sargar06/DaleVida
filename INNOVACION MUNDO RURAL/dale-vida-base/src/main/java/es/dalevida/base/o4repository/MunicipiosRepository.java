package es.dalevida.base.o4repository;

import es.dalevida.base.o4repository.bbdd.ConexionBD;
import es.dalevida.base.o4repository.modelo.Municipio;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * REPOSITORIO de municipios (JDBC).
 *
 * Es la ÚNICA clase con SQL de la tabla municipios. Las capas de arriba
 * no saben que debajo hay PostgreSQL.
 *
 * No decide qué error enseñar: deja pasar la SQLException y el Service
 * la traduce (igual que EmpleadosJdbcRepository de clase).
 */
public class MunicipiosRepository {

    /** Todos los municipios, ordenados por nombre. */
    public List<Municipio> listarTodos() throws SQLException {
        String sql = "SELECT codigo_ine, nombre, provincia "
                + "FROM dalevida_base.municipios ORDER BY nombre";

        List<Municipio> resultado = new ArrayList<>();
        // try-with-resources: conexión, sentencia y resultados se cierran solos al terminar
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Municipio m = new Municipio();
                m.setCodigoIne(rs.getString("codigo_ine"));
                m.setNombre(rs.getString("nombre"));
                m.setProvincia(rs.getString("provincia"));
                resultado.add(m);
            }
        }
        return resultado;
    }

    /**
     * INSERT de un municipio.
     * Si el código ya existe, PostgreSQL lanza SQLException con SQLState 23505.
     */
    public void crear(Municipio m) throws SQLException {
        String sql = "INSERT INTO dalevida_base.municipios (codigo_ine, nombre, provincia) VALUES (?, ?, ?)";
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ConexionBD.ponerParametros(ps, m.getCodigoIne(), m.getNombre(), m.getProvincia());
            ps.executeUpdate();
        }
    }

    /**
     * DELETE de un municipio.
     * Si todavía tiene lugares, PostgreSQL lanza SQLException con SQLState 23503 (clave foránea).
     *
     * @return filas borradas (0 = no existía)
     */
    public int eliminar(String codigoIne) throws SQLException {
        String sql = "DELETE FROM dalevida_base.municipios WHERE codigo_ine = ?";
        try (Connection con = ConexionBD.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ConexionBD.ponerParametros(ps, codigoIne);
            return ps.executeUpdate();
        }
    }
}
