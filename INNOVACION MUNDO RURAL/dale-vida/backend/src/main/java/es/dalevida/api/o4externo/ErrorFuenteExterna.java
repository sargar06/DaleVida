package es.dalevida.api.o4externo;

/**
 * Un servicio externo (Ministerio, OpenStreetMap…) ha fallado o ha respondido algo que no
 * esperábamos. La importación termina en ERROR y no toca los datos que ya teníamos.
 */
public class ErrorFuenteExterna extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ErrorFuenteExterna(String mensaje) {
        super(mensaje);
    }

    public ErrorFuenteExterna(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
