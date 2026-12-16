package es.dalevida.base.o4repository.exceptions;

/**
 * Ya existe una fila con esa clave (por ejemplo, un municipio con ese código INE).
 * Mismo nombre que la que generaba NetBeans con JPA en el proyecto de clase.
 */
public class PreexistingEntityException extends Exception {

    public PreexistingEntityException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
