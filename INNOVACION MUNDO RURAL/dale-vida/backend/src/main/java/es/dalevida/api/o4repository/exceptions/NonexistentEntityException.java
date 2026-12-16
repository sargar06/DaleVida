package es.dalevida.api.o4repository.exceptions;

/**
 * «Eso no existe». Es la misma excepción que en los proyectos de Acceso a Datos, pero hereda
 * de {@link RuntimeException} para no tener que arrastrar {@code throws} por todas las capas.
 *
 * <p>El manejador global la convierte en un {@code 404} con el mismo mensaje siempre,
 * tanto si el recurso no existe como si es de otra persona (no se da ninguna pista).
 */
public class NonexistentEntityException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NonexistentEntityException(String recurso) {
        super("No existe: " + recurso);
    }
}
