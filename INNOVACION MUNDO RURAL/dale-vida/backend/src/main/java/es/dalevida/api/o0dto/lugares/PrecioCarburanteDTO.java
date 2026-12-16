package es.dalevida.api.o0dto.lugares;

import es.dalevida.api.o4repository.consultas.PreciosConsulta.PrecioFila;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Precio de un combustible en una gasolinera.
 *
 * @param precio euros por litro, con 3 decimales (como los publica el Ministerio)
 * @param fecha  día al que corresponde el precio
 */
public record PrecioCarburanteDTO(Combustible combustible, BigDecimal precio, LocalDate fecha) {

    /** Constructor de conversión: fila de la base de datos → DTO. */
    public PrecioCarburanteDTO(PrecioFila fila) {
        this(Combustible.valueOf(fila.combustible()), fila.precio(), fila.fecha());
    }
}
