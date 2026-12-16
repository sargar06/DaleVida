package es.dalevida.api.o3service.importacion;

import org.jspecify.annotations.Nullable;

/**
 * Cómo ha ido la importación de una provincia.
 *
 * @param estado       OK, ERROR o ABORTADA
 * @param insertados   gasolineras nuevas
 * @param actualizados gasolineras que han cambiado (nombre, sitio, horario…)
 * @param descartados  gasolineras rechazadas por datos no válidos
 * @param motivo       explicación si no ha ido bien
 */
public record ResultadoImportacion(String provincia, Estado estado, int insertados, int actualizados,
                                   int descartados, @Nullable String motivo) {

    public enum Estado { OK, ERROR, ABORTADA }

    static ResultadoImportacion fallida(String provincia, Estado estado, String motivo) {
        return new ResultadoImportacion(provincia, estado, 0, 0, 0, motivo);
    }
}
