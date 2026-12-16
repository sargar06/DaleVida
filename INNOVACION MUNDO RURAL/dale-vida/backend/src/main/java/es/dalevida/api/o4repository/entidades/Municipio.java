package es.dalevida.api.o4repository.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabla {@code dalevida.municipio}.
 *
 * <p>La columna {@code ubicacion} (PostGIS) no se mapea: la calcula PostgreSQL a partir
 * de lat/lon y solo se usa en las consultas espaciales con SQL.
 */
@Entity
@Table(name = "municipio", schema = "dalevida")
public class Municipio {

    @Id
    @Column(name = "codigo_ine", length = 5)
    private String codigoIne;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 60)
    private String provincia;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lon;

    /** Lo exige JPA. */
    protected Municipio() {
    }

    public String getCodigoIne() {
        return codigoIne;
    }

    public String getNombre() {
        return nombre;
    }

    public String getProvincia() {
        return provincia;
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }
}
