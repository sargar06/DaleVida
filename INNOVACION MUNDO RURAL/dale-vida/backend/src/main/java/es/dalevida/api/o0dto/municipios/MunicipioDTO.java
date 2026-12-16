package es.dalevida.api.o0dto.municipios;

import es.dalevida.api.o4repository.entidades.Municipio;

/** Un municipio para el selector de la app (para quien no quiere activar el GPS). */
public record MunicipioDTO(String codigoIne, String nombre, String provincia, double lat, double lon) {

    /** Constructor de conversión: entidad → DTO. */
    public MunicipioDTO(Municipio m) {
        this(m.getCodigoIne(), m.getNombre(), m.getProvincia(), m.getLat(), m.getLon());
    }
}
