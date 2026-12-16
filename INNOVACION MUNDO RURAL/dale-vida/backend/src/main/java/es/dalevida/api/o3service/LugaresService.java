package es.dalevida.api.o3service;

import es.dalevida.api.o0dto.lugares.CategoriaLugar;
import es.dalevida.api.o0dto.lugares.EstadoApertura;
import es.dalevida.api.o0dto.lugares.LugarDetalleDTO;
import es.dalevida.api.o0dto.lugares.LugarResumenDTO;
import es.dalevida.api.o0dto.lugares.PrecioCarburanteDTO;
import es.dalevida.api.o3service.horario.CalculadoraHorario;
import es.dalevida.api.o3service.horario.ZonaHoraria;
import es.dalevida.api.o4repository.LugarRepository;
import es.dalevida.api.o4repository.consultas.LugaresCercanosConsulta;
import es.dalevida.api.o4repository.consultas.PreciosConsulta;
import es.dalevida.api.o4repository.exceptions.NonexistentEntityException;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de la parte pública de lugares (apartados 2 y 6).
 *
 * <p>Toda la clase es de solo lectura ({@code readOnly = true}): la app de los vecinos
 * no puede cambiar nada.
 */
@Service
@Transactional(readOnly = true)
public class LugaresService {

    /** Nunca se devuelven más de 50 lugares por búsqueda, pida lo que pida el cliente. */
    static final int MAXIMO_RESULTADOS = 50;

    private final LugaresCercanosConsulta consulta;
    private final LugarRepository repo;
    private final PreciosConsulta precios;
    private final CalculadoraHorario horario;
    private final Clock reloj;

    public LugaresService(LugaresCercanosConsulta consulta, LugarRepository repo, PreciosConsulta precios,
                          CalculadoraHorario horario, Clock reloj) {
        this.consulta = consulta;
        this.repo = repo;
        this.precios = precios;
        this.horario = horario;
        this.reloj = reloj;
    }

    /** Lugares a menos de {@code radioKm} del punto, del más cercano al más lejano. */
    public List<LugarResumenDTO> cercanos(double lat, double lon, int radioKm,
                                          @Nullable CategoriaLugar categoria) {
        Instant ahora = reloj.instant();
        return consulta.buscar(lat, lon, radioKm * 1000,
                        categoria == null ? null : categoria.name(), MAXIMO_RESULTADOS)
                .stream()
                .map(fila -> new LugarResumenDTO(fila,
                        estado(fila.horario(), fila.municipioIne(), ahora)))
                .toList();
    }

    /** Ficha de un lugar, con sus precios si es una gasolinera. Si no existe o está oculto: 404. */
    public LugarDetalleDTO detalle(UUID id) {
        return repo.findByIdAndOcultoFalse(id)
                .map(l -> new LugarDetalleDTO(l,
                        estado(l.getHorario(), l.getMunicipio().getCodigoIne(), reloj.instant()),
                        preciosDe(id)))
                .orElseThrow(() -> new NonexistentEntityException("lugar"));
    }

    /** Precios ordenados como el enum Combustible (gasolina 95 primero). */
    private List<PrecioCarburanteDTO> preciosDe(UUID id) {
        return precios.deLugar(id).stream()
                .map(PrecioCarburanteDTO::new)
                .sorted(Comparator.comparing(PrecioCarburanteDTO::combustible))
                .toList();
    }

    private EstadoApertura estado(@Nullable String textoHorario, String municipioIne, Instant ahora) {
        return horario.estado(textoHorario, ahora.atZone(ZonaHoraria.deMunicipio(municipioIne)));
    }
}
