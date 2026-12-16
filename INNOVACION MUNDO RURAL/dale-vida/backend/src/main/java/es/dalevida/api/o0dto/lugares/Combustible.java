package es.dalevida.api.o0dto.lugares;

/**
 * Combustibles de los que guardamos precio. Deben coincidir con el CHECK de la tabla
 * {@code precio_carburante} (V1__esquema.sql). El orden es el que ve el usuario.
 */
public enum Combustible {
    GASOLINA_95,
    GASOLINA_98,
    GASOLEO_A,
    GASOLEO_B,
    GLP
}
