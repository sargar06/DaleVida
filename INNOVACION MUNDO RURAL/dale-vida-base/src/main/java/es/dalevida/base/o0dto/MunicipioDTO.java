package es.dalevida.base.o0dto;

import es.dalevida.base.o4repository.modelo.Municipio;

/**
 * DTO (Data Transfer Object) de un municipio.
 *
 * Es lo que viaja entre las capas (Service, ViewModel, Controller).
 * Es un record: datos de solo lectura, con equals/hashCode automáticos
 * (el ComboBox los usa para saber qué municipio está seleccionado).
 *
 * @param codigoIne código del INE, 5 cifras (ej. "24089")
 * @param nombre    nombre del municipio
 * @param provincia nombre de la provincia
 */
public record MunicipioDTO(String codigoIne, String nombre, String provincia) {

    /**
     * Constructor de conversión: fila de la base de datos (modelo) --> DTO.
     */
    public MunicipioDTO(Municipio m) {
        this(m.getCodigoIne(), m.getNombre(), m.getProvincia());
    }

    /** Lo que enseña el ComboBox de municipios. */
    @Override
    public String toString() {
        return nombre + " (" + provincia + ")";
    }
}
