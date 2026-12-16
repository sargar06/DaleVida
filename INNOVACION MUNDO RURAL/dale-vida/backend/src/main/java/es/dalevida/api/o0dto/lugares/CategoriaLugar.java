package es.dalevida.api.o0dto.lugares;

/**
 * Categorías que se pueden pedir en {@code ?categoria=}.
 *
 * <p>Al ser un enum, Spring rechaza con 400 cualquier valor que no esté aquí
 * (validación en el borde). Debe coincidir con la tabla {@code dalevida.categoria}
 * (lo vigila CategoriasSincronizadasTest). Para añadir una: migración nueva + valor aquí.
 */
public enum CategoriaLugar {
    // Apartado 2 · Servicios cercanos
    CENTRO_SALUD,
    FARMACIA,
    SUPERMERCADO,
    GASOLINERA,
    CAJERO,
    BANCO,
    CORREOS,
    AYUNTAMIENTO,
    OFICINA_ADMIN,
    // Apartado 6 · Turismo y recursos del entorno
    ALOJAMIENTO_RURAL,
    RESTAURANTE,
    PATRIMONIO,
    ESPACIO_NATURAL,
    MIRADOR,
    AREA_RECREATIVA
}
