package es.dalevida.api.o0dto.lugares;

import es.dalevida.api.o4repository.entidades.Lugar;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Ficha completa de un lugar.
 *
 * <p>Nunca se devuelve la entidad JPA {@link Lugar} directamente: así controlamos
 * exactamente qué campos salen (por ejemplo, {@code version} o {@code fuente} no salen).
 *
 * @param precios precios de carburante (solo gasolineras; en el resto, lista vacía)
 */
public record LugarDetalleDTO(
        UUID id,
        String nombre,
        String categoria,
        String municipioIne,
        String municipio,
        double lat,
        double lon,
        @Nullable String direccion,
        @Nullable String telefono,
        @Nullable String web,
        @Nullable String horario,
        EstadoApertura estado,
        boolean verificado,
        OffsetDateTime actualizadoEn,
        List<PrecioCarburanteDTO> precios) {

    /** Constructor de conversión: entidad → DTO. */
    public LugarDetalleDTO(Lugar l, EstadoApertura estado, List<PrecioCarburanteDTO> precios) {
        this(l.getId(), l.getNombre(), l.getCategoria().getCodigo(),
                l.getMunicipio().getCodigoIne(), l.getMunicipio().getNombre(),
                l.getLat(), l.getLon(), l.getDireccion(), l.getTelefono(), l.getWeb(),
                l.getHorario(), estado, l.isVerificado(), l.getActualizadoEn(), List.copyOf(precios));
    }
}
