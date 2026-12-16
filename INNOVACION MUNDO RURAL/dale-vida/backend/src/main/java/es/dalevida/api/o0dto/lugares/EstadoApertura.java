package es.dalevida.api.o0dto.lugares;

/**
 * Si un lugar está abierto en este momento.
 *
 * <p>DESCONOCIDO cuando no hay horario o no lo sabemos interpretar: nunca se dice
 * «cerrado» sin estar seguros (criterio de aceptación CA-5).
 */
public enum EstadoApertura {
    ABIERTO,
    CERRADO,
    DESCONOCIDO
}
