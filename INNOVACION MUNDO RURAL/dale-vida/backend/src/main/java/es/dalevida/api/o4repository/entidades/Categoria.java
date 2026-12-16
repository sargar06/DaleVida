package es.dalevida.api.o4repository.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla {@code dalevida.categoria}: catálogo de tipos de lugar. Solo lectura para la API. */
@Entity
@Table(name = "categoria", schema = "dalevida")
public class Categoria {

    @Id
    @Column(length = 40)
    private String codigo;

    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false)
    private boolean esencial;

    /** Lo exige JPA. */
    protected Categoria() {
    }

    public String getCodigo() {
        return codigo;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isEsencial() {
        return esencial;
    }
}
