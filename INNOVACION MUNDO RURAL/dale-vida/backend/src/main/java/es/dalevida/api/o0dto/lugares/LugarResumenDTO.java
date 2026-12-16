package es.dalevida.api.o0dto.lugares;

import es.dalevida.api.o4repository.consultas.LugaresCercanosConsulta.LugarCercanoFila;
import java.util.UUID;

/**
 * Un lugar en la lista de «cerca de mí». Solo lo necesario para pintar la lista y el mapa.
 *
 * @param distanciaM distancia en metros desde el punto de búsqueda
 */
public record LugarResumenDTO(
        UUID id,
        String nombre,
        String categoria,
        double lat,
        double lon,
        int distanciaM,
        EstadoApertura estado) {

    /** Constructor de conversión: fila de la consulta → DTO (como EmpleadoDTO en clase). */
    public LugarResumenDTO(LugarCercanoFila fila, EstadoApertura estado) {
        this(fila.id(), fila.nombre(), fila.categoriaCodigo(), fila.lat(), fila.lon(),
                (int) Math.round(fila.distanciaM()), estado);
    }
}
