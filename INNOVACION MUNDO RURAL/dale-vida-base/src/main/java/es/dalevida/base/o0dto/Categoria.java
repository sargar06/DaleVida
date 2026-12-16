package es.dalevida.base.o0dto;

/**
 * Tipos de lugar que se pueden guardar.
 *
 * En la base de datos se guarda el NOMBRE de la constante (FARMACIA, RUTA...),
 * y la tabla tiene un CHECK con la misma lista (sql/01_tablas.sql).
 * Para añadir una categoría hay que tocar los DOS sitios.
 *
 * toString() devuelve la etiqueta: es lo que enseñan los ComboBox y la tabla.
 */
public enum Categoria {

    // Apartado 2: servicios cercanos
    FARMACIA("Farmacia", Apartado.SERVICIOS_CERCANOS),
    CENTRO_SALUD("Centro de salud", Apartado.SERVICIOS_CERCANOS),
    CAJERO("Cajero", Apartado.SERVICIOS_CERCANOS),
    GASOLINERA("Gasolinera", Apartado.SERVICIOS_CERCANOS),
    TIENDA("Tienda de alimentación", Apartado.SERVICIOS_CERCANOS),
    CORREOS("Oficina de Correos", Apartado.SERVICIOS_CERCANOS),

    // Apartado 6: turismo
    ALOJAMIENTO("Alojamiento", Apartado.TURISMO),
    RESTAURANTE("Bar / restaurante", Apartado.TURISMO),
    MONUMENTO("Monumento", Apartado.TURISMO),
    MUSEO("Museo", Apartado.TURISMO),
    RUTA("Ruta / sendero", Apartado.TURISMO),
    MIRADOR("Mirador", Apartado.TURISMO);

    private final String etiqueta;
    private final Apartado apartado;

    Categoria(String etiqueta, Apartado apartado) {
        this.etiqueta = etiqueta;
        this.apartado = apartado;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public Apartado getApartado() {
        return apartado;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
