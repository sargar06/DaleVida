package es.dalevida.api.o3service.importacion;

import es.dalevida.api.o0dto.lugares.Combustible;
import es.dalevida.api.o3service.importacion.ResultadoImportacion.Estado;
import es.dalevida.api.o4externo.carburantes.CarburantesCliente;
import es.dalevida.api.o4externo.carburantes.EstacionCarburantes;
import es.dalevida.api.o4externo.carburantes.RespuestaCarburantes;
import es.dalevida.api.o4repository.consultas.CarburantesEscritura;
import es.dalevida.api.o4repository.consultas.CarburantesEscritura.LugarGuardado;
import es.dalevida.api.o4repository.consultas.CarburantesEscritura.LugarImportado;
import es.dalevida.api.o4repository.consultas.CarburantesEscritura.MunicipioFila;
import es.dalevida.api.o4repository.consultas.CarburantesEscritura.Posicion;
import es.dalevida.api.o4repository.consultas.ImportacionesRegistro;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Importa las gasolineras y sus precios desde el Ministerio, provincia a provincia.
 *
 * <p>Pasos para cada provincia:
 * <ol>
 *   <li>Abre un registro en la tabla {@code importacion} (EN_CURSO).</li>
 *   <li>Descarga las gasolineras (cliente de {@code o4externo}).</li>
 *   <li>Valida cada una con las mismas reglas que la base de datos. Las que no pasan se
 *       cuentan como «descartadas».</li>
 *   <li>Le asigna su municipio: primero por nombre y, si no lo encuentra, el más cercano.</li>
 *   <li>Comprueba los <b>umbrales</b> (SEGURIDAD §5). Si desaparecen o cambian de sitio más
 *       del 20 % de las gasolineras que ya teníamos, algo va mal en la fuente: se para
 *       (ABORTADA) sin tocar nada.</li>
 *   <li>Guarda todo en <b>una sola transacción</b>: o se guarda todo, o nada.</li>
 *   <li>Cierra el registro con OK, ERROR o ABORTADA.</li>
 * </ol>
 * Lo que un ayuntamiento ha marcado como verificado no se sobrescribe (pero sus precios sí
 * se actualizan: los precios siempre los manda el Ministerio).
 */
@Service
public class ImportacionCarburantesService {

    static final String FUENTE = "MINETUR";
    /** Más gasolineras que esto en una provincia es sospechoso (Madrid tiene unas 800). */
    static final int MAXIMO_ESTACIONES = 5000;
    /** Por debajo de este número no se comparan umbrales (con pocas, un 20 % es una o dos). */
    static final int MINIMO_PARA_COMPARAR = 10;
    static final double UMBRAL_CAMBIO = 0.20;
    /** Si una gasolinera «se mueve» más de esto, cuenta como cambio sospechoso. */
    static final double DISTANCIA_MOVIDA_M = 1_000;
    /** Distancia máxima a un municipio para asignárselo por cercanía. */
    static final double DISTANCIA_MAXIMA_MUNICIPIO_M = 30_000;

    private static final Logger LOG = LoggerFactory.getLogger(ImportacionCarburantesService.class);
    private static final Pattern ID_ESTACION = Pattern.compile("\\d{1,20}");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private final CarburantesCliente cliente;
    private final CarburantesEscritura escritura;
    private final ImportacionesRegistro registro;
    private final TraductorHorarioMinetur traductorHorario;
    private final TransactionTemplate transaccion;
    private final Clock reloj;
    private final AtomicBoolean enMarcha = new AtomicBoolean(false);

    public ImportacionCarburantesService(CarburantesCliente cliente, CarburantesEscritura escritura,
                                         ImportacionesRegistro registro,
                                         TraductorHorarioMinetur traductorHorario,
                                         TransactionTemplate transaccion, Clock reloj) {
        this.cliente = cliente;
        this.escritura = escritura;
        this.registro = registro;
        this.traductorHorario = traductorHorario;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    /**
     * Importa varias provincias, una detrás de otra. Si ya hay una importación en marcha
     * (por ejemplo, la programada y la de arranque a la vez), no hace nada.
     */
    public List<ResultadoImportacion> importar(List<String> provincias) {
        if (!enMarcha.compareAndSet(false, true)) {
            LOG.warn("Ya hay una importación de carburantes en marcha: se omite esta.");
            return List.of();
        }
        try {
            return provincias.stream().map(this::importarProvincia).toList();
        } finally {
            enMarcha.set(false);
        }
    }

    private ResultadoImportacion importarProvincia(String provincia) {
        long idRegistro = registro.abrir(FUENTE);
        ResultadoImportacion resultado;
        try {
            RespuestaCarburantes respuesta = cliente.porProvincia(provincia);
            resultado = Objects.requireNonNull(transaccion.execute(estado -> guardar(provincia, respuesta)));
            LOG.info("Carburantes provincia {}: {} nuevas, {} actualizadas, {} descartadas",
                    provincia, resultado.insertados(), resultado.actualizados(), resultado.descartados());
        } catch (ImportacionAbortada e) {
            LOG.warn("Carburantes provincia {}: ABORTADA. {}", provincia, e.getMessage());
            resultado = ResultadoImportacion.fallida(provincia, Estado.ABORTADA, e.getMessage());
        } catch (RuntimeException e) {
            LOG.error("Carburantes provincia {}: ERROR", provincia, e);
            resultado = ResultadoImportacion.fallida(provincia, Estado.ERROR, "Error en la importación");
        }
        registro.cerrar(idRegistro, resultado.estado().name(), resultado.insertados(),
                resultado.actualizados(), resultado.descartados());
        return resultado;
    }

    /** Se ejecuta dentro de la transacción: si lanza una excepción, no se guarda nada. */
    private ResultadoImportacion guardar(String provincia, RespuestaCarburantes respuesta) {
        if (!"OK".equalsIgnoreCase(respuesta.resultado())) {
            throw new IllegalStateException("El Ministerio no ha respondido OK");
        }
        List<EstacionCarburantes> estaciones = respuesta.estaciones() == null ? List.of() : respuesta.estaciones();
        if (estaciones.size() > MAXIMO_ESTACIONES) {
            throw new ImportacionAbortada("Demasiadas gasolineras en la respuesta: " + estaciones.size());
        }
        LocalDate fecha = Optional.ofNullable(LectorDatosMinetur.fecha(respuesta.fecha()))
                .orElseGet(() -> LocalDate.now(reloj.withZone(MADRID)));

        AsignadorMunicipio municipios = new AsignadorMunicipio(provincia);
        List<EstacionValida> validas = new ArrayList<>();
        Set<String> vistas = new HashSet<>();
        int descartadas = 0;
        for (EstacionCarburantes estacion : estaciones) {
            EstacionValida valida = validar(estacion, provincia, municipios);
            if (valida == null || !vistas.add(valida.lugar().idEnFuente())) {
                descartadas++;          // no válida, o repetida en la misma respuesta
            } else {
                validas.add(valida);
            }
        }

        comprobarUmbrales(escritura.posicionesActuales(FUENTE, provincia), validas);

        int insertadas = 0;
        int actualizadas = 0;
        for (EstacionValida valida : validas) {
            LugarGuardado guardado = escritura.guardarLugar(valida.lugar());
            switch (guardado.cambio()) {
                case INSERTADO -> insertadas++;
                case ACTUALIZADO -> actualizadas++;
                case SIN_CAMBIOS -> { }
            }
            escritura.reemplazarPrecios(guardado.id(), valida.precios(), fecha);
        }
        return new ResultadoImportacion(provincia, Estado.OK, insertadas, actualizadas, descartadas, null);
    }

    /** Devuelve la gasolinera lista para guardar, o null si algún dato obligatorio no es válido. */
    private @Nullable EstacionValida validar(EstacionCarburantes e, String provincia, AsignadorMunicipio municipios) {
        String id = LectorDatosMinetur.texto(e.id(), 20);
        String nombre = LectorDatosMinetur.texto(e.rotulo(), 120);
        Double lat = LectorDatosMinetur.coordenada(e.latitud());
        Double lon = LectorDatosMinetur.coordenada(e.longitud());
        if (id == null || !ID_ESTACION.matcher(id).matches() || nombre == null
                || lat == null || lon == null || !LectorDatosMinetur.enEspana(lat, lon)
                || !provincia.equals(LectorDatosMinetur.texto(e.idProvincia(), 2))) {
            return null;
        }
        String municipio = municipios.asignar(e.municipio(), lat, lon);
        if (municipio == null) {
            return null;
        }
        String direccion = LectorDatosMinetur.texto(e.direccion(), 200);
        String horario = traductorHorario.traducir(LectorDatosMinetur.texto(e.horario(), 500));

        Map<Combustible, BigDecimal> precios = new EnumMap<>(Combustible.class);
        ponerPrecio(precios, Combustible.GASOLINA_95, e.precioGasolina95());
        ponerPrecio(precios, Combustible.GASOLINA_98, e.precioGasolina98());
        ponerPrecio(precios, Combustible.GASOLEO_A, e.precioGasoleoA());
        ponerPrecio(precios, Combustible.GASOLEO_B, e.precioGasoleoB());
        ponerPrecio(precios, Combustible.GLP, e.precioGlp());
        Map<String, BigDecimal> preciosPorCodigo = new LinkedHashMap<>();
        precios.forEach((combustible, precio) -> preciosPorCodigo.put(combustible.name(), precio));

        return new EstacionValida(
                new LugarImportado(FUENTE, id, municipio, nombre, lat, lon, direccion, horario),
                preciosPorCodigo);
    }

    private static void ponerPrecio(Map<Combustible, BigDecimal> precios, Combustible combustible,
                                    @Nullable String texto) {
        BigDecimal precio = LectorDatosMinetur.precio(texto);
        if (precio != null) {
            precios.put(combustible, precio);
        }
    }

    /** Para si la respuesta parece rota: demasiadas gasolineras desaparecen o cambian de sitio. */
    private static void comprobarUmbrales(Map<String, Posicion> actuales, List<EstacionValida> nuevas) {
        if (actuales.size() < MINIMO_PARA_COMPARAR) {
            return;
        }
        Set<String> llegan = new HashSet<>();
        int movidas = 0;
        for (EstacionValida nueva : nuevas) {
            LugarImportado l = nueva.lugar();
            llegan.add(l.idEnFuente());
            Posicion antes = actuales.get(l.idEnFuente());
            if (antes != null && distanciaM(antes.lat(), antes.lon(), l.lat(), l.lon()) > DISTANCIA_MOVIDA_M) {
                movidas++;
            }
        }
        long desaparecen = actuales.keySet().stream().filter(id -> !llegan.contains(id)).count();
        double limite = actuales.size() * UMBRAL_CAMBIO;
        if (desaparecen > limite) {
            throw new ImportacionAbortada("Desaparecen " + desaparecen + " de " + actuales.size() + " gasolineras");
        }
        if (movidas > limite) {
            throw new ImportacionAbortada("Cambian de sitio " + movidas + " de " + actuales.size() + " gasolineras");
        }
    }

    /** Distancia en metros entre dos puntos (fórmula del haversine). */
    static double distanciaM(double lat1, double lon1, double lat2, double lon2) {
        double radioTierraM = 6_371_000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * radioTierraM * Math.asin(Math.sqrt(a));
    }

    /**
     * Busca el código INE del municipio de una gasolinera: primero por nombre dentro de la
     * provincia y, si no lo encuentra, el municipio más cercano (como mucho a 30 km).
     */
    private final class AsignadorMunicipio {

        private final String provincia;
        private final Map<String, String> porNombre = new HashMap<>();

        AsignadorMunicipio(String provincia) {
            this.provincia = provincia;
            Set<String> repetidos = new HashSet<>();
            for (MunicipioFila m : escritura.municipiosDeProvincia(provincia)) {
                String clave = NormalizadorNombres.normalizar(m.nombre());
                if (porNombre.putIfAbsent(clave, m.codigoIne()) != null) {
                    repetidos.add(clave);   // dos municipios con el mismo nombre: no fiarse del nombre
                }
            }
            repetidos.forEach(porNombre::remove);
        }

        @Nullable String asignar(@Nullable String nombre, double lat, double lon) {
            if (nombre != null) {
                String codigo = porNombre.get(NormalizadorNombres.normalizar(nombre));
                if (codigo != null) {
                    return codigo;
                }
            }
            return escritura.municipioMasCercano(provincia, lat, lon, DISTANCIA_MAXIMA_MUNICIPIO_M).orElse(null);
        }
    }

    private record EstacionValida(LugarImportado lugar, Map<String, BigDecimal> precios) {
    }

    /** La importación se para a propósito porque los datos parecen rotos. */
    private static final class ImportacionAbortada extends RuntimeException {

        private static final long serialVersionUID = 1L;

        ImportacionAbortada(String motivo) {
            super(motivo);
        }
    }
}
