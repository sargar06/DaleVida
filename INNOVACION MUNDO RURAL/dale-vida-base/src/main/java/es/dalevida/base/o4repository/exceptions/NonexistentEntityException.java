package es.dalevida.base.o4repository.exceptions;

/**
 * La fila que se quería modificar o borrar ya no existe
 * (por ejemplo, otra persona la borró mientras tanto).
 */
public class NonexistentEntityException extends Exception {

    public NonexistentEntityException(String mensaje) {
        super(mensaje);
    }
}
