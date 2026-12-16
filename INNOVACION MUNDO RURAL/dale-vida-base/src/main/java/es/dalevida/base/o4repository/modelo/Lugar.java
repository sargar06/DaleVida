package es.dalevida.base.o4repository.modelo;

import es.dalevida.base.o0dto.LugarDTO;
import java.math.BigDecimal;

/**
 * Una fila de la tabla LUGARES, tal y como la lee JDBC.
 *
 * Como en el Empleados de JDBC de clase: no lleva un objeto Municipio dentro,
 * sino el código (columna codigo_ine). El nombre y la provincia del municipio
 * son SOLO DE LECTURA: llegan del JOIN al consultar y sirven para rellenar
 * el MunicipioDTO. Nunca se escriben desde aquí.
 */
public class Lugar {

    private Long id;
    private String nombre;
    private String categoria;     // nombre de la constante: "FARMACIA", "RUTA"...
    private String codigoIne;
    private String direccion;
    private String telefono;
    private String horario;
    private BigDecimal latitud;
    private BigDecimal longitud;

    // Del JOIN con municipios (solo lectura)
    private String municipioNombre;
    private String municipioProvincia;

    public Lugar() {
    }

    /** Convierte un DTO en este modelo (DTO --> fila). Del municipio solo hace falta el código. */
    public Lugar(LugarDTO dto) {
        this.id = dto.id();
        this.nombre = dto.nombre();
        this.categoria = dto.categoria().name();
        this.codigoIne = dto.municipio().codigoIne();
        this.direccion = dto.direccion();
        this.telefono = dto.telefono();
        this.horario = dto.horario();
        this.latitud = dto.latitud();
        this.longitud = dto.longitud();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getCodigoIne() { return codigoIne; }
    public void setCodigoIne(String codigoIne) { this.codigoIne = codigoIne; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getHorario() { return horario; }
    public void setHorario(String horario) { this.horario = horario; }

    public BigDecimal getLatitud() { return latitud; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }

    public BigDecimal getLongitud() { return longitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }

    public String getMunicipioNombre() { return municipioNombre; }
    public void setMunicipioNombre(String municipioNombre) { this.municipioNombre = municipioNombre; }

    public String getMunicipioProvincia() { return municipioProvincia; }
    public void setMunicipioProvincia(String municipioProvincia) { this.municipioProvincia = municipioProvincia; }
}
