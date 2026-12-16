package es.dalevida.api.o4repository.entidades;

/** De dónde sale el dato de un lugar. */
public enum Fuente {
    /** OpenStreetMap, vía Overpass. */
    OSM,
    /** API de precios de carburantes del Ministerio. */
    MINETUR,
    /** Dado de alta a mano por un ayuntamiento desde el panel. */
    MANUAL
}
