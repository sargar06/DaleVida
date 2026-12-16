package es.dalevida.base.o3service;

/**
 * Los datos que ha escrito el usuario no cumplen las reglas
 * (nombre vacío, teléfono con letras, coordenadas fuera de España...).
 *
 * El mensaje está pensado para enseñarse tal cual en pantalla.
 */
public class DatosNoValidosException extends Exception {

    public DatosNoValidosException(String mensaje) {
        super(mensaje);
    }

    public DatosNoValidosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
