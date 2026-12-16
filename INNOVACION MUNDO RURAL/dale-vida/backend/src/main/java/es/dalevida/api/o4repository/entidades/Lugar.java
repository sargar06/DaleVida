package es.dalevida.api.o4repository.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Tabla {@code dalevida.lugar}: un servicio (farmacia, gasolinera…) o un recurso turístico.
 *
 * <p>Diferencias con las entidades de clase:
 * <ul>
 *   <li>{@code @Table} lleva {@code schema = "dalevida"}.</li>
 *   <li>{@code @Version}: si dos personas editan a la vez, la segunda recibe un error en vez
 *       de pisar el cambio de la primera (bloqueo optimista).</li>
 *   <li>Fechas y {@code ubicacion} las pone PostgreSQL (por eso {@code insertable = false}).</li>
 *   <li>Sin setters sueltos: los cambios se harán con métodos de negocio (editar, ocultar…)
 *       cuando llegue el panel de gestión.</li>
 * </ul>
 */
@Entity
@Table(name = "lugar", schema = "dalevida")
public class Lugar {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_codigo", referencedColumnName = "codigo")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "municipio_ine", referencedColumnName = "codigo_ine")
    private Municipio municipio;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lon;

    @Column(length = 200)
    private @Nullable String direccion;

    @Column(length = 20)
    private @Nullable String telefono;

    @Column(length = 300)
    private @Nullable String web;

    @Column(length = 255)
    private @Nullable String horario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Fuente fuente;

    @Column(name = "id_en_fuente", length = 60)
    private @Nullable String idEnFuente;

    @Column(nullable = false)
    private boolean verificado;

    @Column(nullable = false)
    private boolean oculto;

    @Version
    private long version;

    @Column(name = "creado_en", insertable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", insertable = false, updatable = false)
    private OffsetDateTime actualizadoEn;

    /** Lo exige JPA. */
    protected Lugar() {
    }

    public UUID getId() {
        return id;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Municipio getMunicipio() {
        return municipio;
    }

    public String getNombre() {
        return nombre;
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }

    public @Nullable String getDireccion() {
        return direccion;
    }

    public @Nullable String getTelefono() {
        return telefono;
    }

    public @Nullable String getWeb() {
        return web;
    }

    public @Nullable String getHorario() {
        return horario;
    }

    public Fuente getFuente() {
        return fuente;
    }

    public @Nullable String getIdEnFuente() {
        return idEnFuente;
    }

    public boolean isVerificado() {
        return verificado;
    }

    public boolean isOculto() {
        return oculto;
    }

    public long getVersion() {
        return version;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}
