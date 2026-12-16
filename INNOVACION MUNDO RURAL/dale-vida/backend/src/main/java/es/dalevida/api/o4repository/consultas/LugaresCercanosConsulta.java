package es.dalevida.api.o4repository.consultas;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Búsqueda de lugares por distancia con PostGIS.
 *
 * <p>Va con JDBC ({@code JdbcClient}) y no con JPA porque usa funciones espaciales.
 * Es el equivalente a {@code EmpleadosJdbcRepository} de clase: el SQL está a la vista y
 * <b>todos los valores van como parámetros</b> ({@code :lat}, {@code :lon}…), nunca
 * concatenados, así que no hay inyección SQL posible.
 *
 * <p>{@code st_dwithin} usa el índice espacial: PostgreSQL no calcula la distancia
 * a todos los lugares, solo a los que están dentro del radio.
 */
@Repository
public class LugaresCercanosConsulta {

    private static final String SQL = """
            SELECT l.id, l.nombre, l.categoria_codigo, l.municipio_ine, l.lat, l.lon, l.horario,
                   extensions.st_distance(l.ubicacion, p.punto) AS distancia_m
            FROM dalevida.lugar l,
                 (SELECT extensions.st_setsrid(extensions.st_makepoint(:lon, :lat), 4326)
                         ::extensions.geography AS punto) p
            WHERE l.oculto = false
              AND (CAST(:categoria AS varchar) IS NULL OR l.categoria_codigo = :categoria)
              AND extensions.st_dwithin(l.ubicacion, p.punto, :radioM)
            ORDER BY distancia_m, l.id
            LIMIT :limite
            """;

    private final JdbcClient jdbc;

    public LugaresCercanosConsulta(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * @param categoria código de categoría o {@code null} para todas
     * @param radioM    radio de búsqueda en metros
     * @param limite    máximo de resultados
     */
    public List<LugarCercanoFila> buscar(double lat, double lon, int radioM,
                                         @Nullable String categoria, int limite) {
        return jdbc.sql(SQL)
                .param("lat", lat)
                .param("lon", lon)
                .param("radioM", radioM)
                .param("categoria", categoria)
                .param("limite", limite)
                .query(LugarCercanoFila.class)   // columnas snake_case → campos camelCase
                .list();
    }

    /** Una fila del resultado, tal cual sale de la base de datos. */
    public record LugarCercanoFila(
            UUID id,
            String nombre,
            String categoriaCodigo,
            String municipioIne,
            double lat,
            double lon,
            @Nullable String horario,
            double distanciaM) {
    }
}
