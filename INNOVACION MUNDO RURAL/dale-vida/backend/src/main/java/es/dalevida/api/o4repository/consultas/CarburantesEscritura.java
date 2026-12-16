package es.dalevida.api.o4repository.consultas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Todo el SQL que necesita el importador de gasolineras.
 *
 * <p>Como en el resto de consultas: todos los valores van como parámetros ({@code :nombre}),
 * nunca concatenados en el texto del SQL.
 */
@Repository
public class CarburantesEscritura {

    private static final String PUNTO = """
            extensions.st_setsrid(extensions.st_makepoint(:lon, :lat), 4326)::extensions.geography""";

    /**
     * Inserta la gasolinera o, si ya existe (misma fuente y mismo id), la actualiza.
     * <ul>
     *   <li>Si un ayuntamiento la ha marcado como {@code verificado}, NO se toca.</li>
     *   <li>Si no ha cambiado nada, tampoco se toca (así no sube la versión sin motivo).</li>
     * </ul>
     * Solo devuelve fila si ha insertado o actualizado. {@code xmax = 0} significa «fila nueva».
     */
    private static final String GUARDAR_LUGAR = """
            INSERT INTO dalevida.lugar AS l (categoria_codigo, municipio_ine, nombre, lat, lon,
                                             direccion, horario, fuente, id_en_fuente)
            VALUES ('GASOLINERA', :municipio, :nombre, :lat, :lon, :direccion, :horario,
                    :fuente, :idEnFuente)
            ON CONFLICT (fuente, id_en_fuente) DO UPDATE
               SET municipio_ine = EXCLUDED.municipio_ine, nombre = EXCLUDED.nombre,
                   lat = EXCLUDED.lat, lon = EXCLUDED.lon, direccion = EXCLUDED.direccion,
                   horario = EXCLUDED.horario, version = l.version + 1
             WHERE l.verificado = false
               AND (l.municipio_ine, l.nombre, l.lat, l.lon, l.direccion, l.horario)
                   IS DISTINCT FROM
                   (EXCLUDED.municipio_ine, EXCLUDED.nombre, EXCLUDED.lat, EXCLUDED.lon,
                    EXCLUDED.direccion, EXCLUDED.horario)
            RETURNING l.id, (l.xmax::text = '0') AS insertado
            """;

    private final JdbcClient jdbc;

    public CarburantesEscritura(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Municipios de una provincia (código INE de 2 cifras). */
    public List<MunicipioFila> municipiosDeProvincia(String provincia) {
        return jdbc.sql("SELECT codigo_ine, nombre FROM dalevida.municipio WHERE left(codigo_ine, 2) = :provincia")
                .param("provincia", provincia)
                .query(MunicipioFila.class)
                .list();
    }

    /** El municipio de la provincia más cercano al punto, si hay alguno a menos de {@code maximoM} metros. */
    public Optional<String> municipioMasCercano(String provincia, double lat, double lon, double maximoM) {
        return jdbc.sql("""
                        SELECT m.codigo_ine
                        FROM dalevida.municipio m
                        WHERE left(m.codigo_ine, 2) = :provincia
                          AND extensions.st_dwithin(m.ubicacion, %s, :maximo)
                        ORDER BY extensions.st_distance(m.ubicacion, %s)
                        LIMIT 1
                        """.formatted(PUNTO, PUNTO))
                .param("provincia", provincia)
                .param("lat", lat)
                .param("lon", lon)
                .param("maximo", maximoM)
                .query(String.class)
                .optional();
    }

    /** Dónde están ahora las gasolineras de una fuente en una provincia: id en la fuente → posición. */
    public Map<String, Posicion> posicionesActuales(String fuente, String provincia) {
        return jdbc.sql("""
                        SELECT id_en_fuente, lat, lon
                        FROM dalevida.lugar
                        WHERE fuente = :fuente AND left(municipio_ine, 2) = :provincia
                        """)
                .param("fuente", fuente)
                .param("provincia", provincia)
                .query(PosicionFila.class)
                .list()
                .stream()
                .collect(Collectors.toMap(PosicionFila::idEnFuente, f -> new Posicion(f.lat(), f.lon())));
    }

    /** Guarda una gasolinera (ver {@link #GUARDAR_LUGAR}) y dice qué ha pasado. */
    public LugarGuardado guardarLugar(LugarImportado l) {
        Optional<FilaGuardada> fila = jdbc.sql(GUARDAR_LUGAR)
                .param("municipio", l.municipioIne())
                .param("nombre", l.nombre())
                .param("lat", l.lat())
                .param("lon", l.lon())
                .param("direccion", l.direccion())
                .param("horario", l.horario())
                .param("fuente", l.fuente())
                .param("idEnFuente", l.idEnFuente())
                .query(FilaGuardada.class)
                .optional();
        if (fila.isPresent()) {
            return new LugarGuardado(fila.get().id(),
                    fila.get().insertado() ? Cambio.INSERTADO : Cambio.ACTUALIZADO);
        }
        UUID id = jdbc.sql("SELECT id FROM dalevida.lugar WHERE fuente = :fuente AND id_en_fuente = :idEnFuente")
                .param("fuente", l.fuente())
                .param("idEnFuente", l.idEnFuente())
                .query(UUID.class)
                .single();
        return new LugarGuardado(id, Cambio.SIN_CAMBIOS);
    }

    /** Sustituye todos los precios de un lugar por los nuevos (los que ya no vienen, desaparecen). */
    public void reemplazarPrecios(UUID lugarId, Map<String, BigDecimal> precios, LocalDate fecha) {
        jdbc.sql("DELETE FROM dalevida.precio_carburante WHERE lugar_id = :lugar")
                .param("lugar", lugarId)
                .update();
        precios.forEach((combustible, precio) -> jdbc.sql("""
                        INSERT INTO dalevida.precio_carburante (lugar_id, combustible, precio, fecha)
                        VALUES (:lugar, :combustible, :precio, :fecha)
                        """)
                .param("lugar", lugarId)
                .param("combustible", combustible)
                .param("precio", precio)
                .param("fecha", fecha)
                .update());
    }

    /** Datos ya validados de una gasolinera, listos para guardar. */
    public record LugarImportado(String fuente, String idEnFuente, String municipioIne, String nombre,
                                 double lat, double lon, @Nullable String direccion,
                                 @Nullable String horario) {
    }

    public record LugarGuardado(UUID id, Cambio cambio) {
    }

    public enum Cambio { INSERTADO, ACTUALIZADO, SIN_CAMBIOS }

    public record MunicipioFila(String codigoIne, String nombre) {
    }

    public record Posicion(double lat, double lon) {
    }

    public record PosicionFila(String idEnFuente, double lat, double lon) {
    }

    public record FilaGuardada(UUID id, boolean insertado) {
    }
}
