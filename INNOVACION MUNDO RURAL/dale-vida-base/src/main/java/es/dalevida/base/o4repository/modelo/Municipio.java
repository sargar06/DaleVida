package es.dalevida.base.o4repository.modelo;

import es.dalevida.base.o0dto.MunicipioDTO;

/**
 * Una fila de la tabla MUNICIPIOS, tal y como la lee JDBC.
 *
 * Clase normal (POJO): atributos, getters y setters. Sin anotaciones.
 * Los nombres de las columnas están en las consultas de MunicipiosRepository.
 */
public class Municipio {

    private String codigoIne;
    private String nombre;
    private String provincia;

    /** Constructor vacío: lo usa el repositorio para ir rellenando cada fila. */
    public Municipio() {
    }

    /** Convierte un DTO en este modelo (DTO --> fila). */
    public Municipio(MunicipioDTO dto) {
        this.codigoIne = dto.codigoIne();
        this.nombre = dto.nombre();
        this.provincia = dto.provincia();
    }

    public String getCodigoIne() { return codigoIne; }
    public void setCodigoIne(String codigoIne) { this.codigoIne = codigoIne; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
}
