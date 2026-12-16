package es.dalevida.base.o0dto;

/**
 * Los dos apartados del proyecto que son nuestros.
 * Cada categoría de lugar pertenece a uno de ellos.
 */
public enum Apartado {

    SERVICIOS_CERCANOS("Servicios cercanos"),
    TURISMO("Turismo");

    /** Texto que ve el usuario. */
    private final String etiqueta;

    Apartado(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
