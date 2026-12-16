package es.dalevida.base.o3service;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o4repository.ImportacionRepository;
import es.dalevida.base.o4repository.fichero.LectorCSV;
import es.dalevida.base.o4repository.modelo.Lugar;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Importa el CSV "Alojamientos Rurales" de los datos abiertos de Castilla-La Mancha.
 *
 * Pasos:
 *   1. Leer el fichero (LectorCSV).
 *   2. Convertir cada fila en un LugarDTO de categoría ALOJAMIENTO.
 *   3. Pasarlo por la MISMA validación que usa la pantalla (LugaresService.validar).
 *   4. Guardar todo de una vez (ImportacionRepository): nuevos se insertan,
 *      los que ya estaban se actualizan. Se puede importar varias veces sin duplicar.
 *
 * Las filas que no valen se DESCARTAN y se cuentan por motivo. Si se descartan
 * demasiadas (más del 20 %), no se guarda nada: seguramente el fichero es otro
 * o la Junta ha cambiado el formato, y es mejor mirarlo antes.
 *
 * Datos: Junta de Comunidades de Castilla-La Mancha, licencia CC BY-SA 3.0 ES.
 */
public class ImportacionAlojamientosService {

    /** Nombre de la fuente en la columna "fuente" de la tabla lugares. */
    public static final String FUENTE = "JCCM_RURALES";

    /** Si se descarta más que esto (20 %), no se guarda nada. */
    public static final double MAXIMO_DESCARTADAS = 0.20;

    // Motivos de descarte (se usan como claves del recuento)
    public static final String SIN_MUNICIPIO = "municipio no encontrado";
    public static final String NO_VALIDA = "datos no válidos";
    public static final String REPETIDA = "repetida en el fichero";

    // Columnas del CSV que se usan
    static final String COL_NOMBRE = "Nombre Establecimiento";
    static final String COL_DIRECCION = "Dirección Establecimiento";
    static final String COL_MUNICIPIO = "Municipio";
    static final String COL_PROVINCIA = "Provincia";
    static final String COL_TELEFONO = "Teléfono Establecimiento";
    private static final List<String> COLUMNAS = List.of(COL_NOMBRE, COL_DIRECCION, COL_MUNICIPIO, COL_PROVINCIA, COL_TELEFONO);

    /**
     * Resumen de la importación (lo que se enseña al terminar).
     *
     * @param telefonosQuitados filas guardadas SIN teléfono porque el suyo no era válido
     * @param guardado false si no se guardó nada (demasiados descartes)
     */
    public record Resultado(int leidas, int insertadas, int actualizadas, int sinCambios,
                            Map<String, Integer> descartadas, int telefonosQuitados, boolean guardado) {

        public int totalDescartadas() {
            return descartadas.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    /** Resultado del paso 2-3 (antes de tocar la base de datos). */
    record Preparacion(Map<String, LugarDTO> lugares, Map<String, Integer> descartadas, int telefonosQuitados) {
    }

    private final MunicipiosService municipiosService;
    private final LugaresService lugaresService;
    private final ImportacionRepository repo;

    public ImportacionAlojamientosService() {
        this.municipiosService = new MunicipiosService();
        this.lugaresService = new LugaresService();
        this.repo = new ImportacionRepository();
    }

    /** Hace la importación completa del fichero. */
    public Resultado importar(Path fichero) throws IOException, DatosNoValidosException, SQLException {
        // La Junta publica el CSV en ISO-8859-1 (latin1) y separado por ';'
        List<Map<String, String>> filas = LectorCSV.leer(fichero, StandardCharsets.ISO_8859_1, ';');
        Preparacion p = preparar(filas, municipiosService.listar());

        int descartadas = p.descartadas().values().stream().mapToInt(Integer::intValue).sum();
        if (filas.isEmpty() || descartadas > filas.size() * MAXIMO_DESCARTADAS) {
            return new Resultado(filas.size(), 0, 0, 0, p.descartadas(), p.telefonosQuitados(), false);
        }

        Map<String, Lugar> porClave = new LinkedHashMap<>();
        p.lugares().forEach((clave, dto) -> porClave.put(clave, new Lugar(dto)));
        ImportacionRepository.Recuento r = repo.guardar(FUENTE, porClave);

        return new Resultado(filas.size(), r.insertadas(), r.actualizadas(), r.sinCambios(),
                p.descartadas(), p.telefonosQuitados(), true);
    }

    /**
     * Convierte y valida las filas. No toca la base de datos: por eso se puede probar
     * con un test normal, pasándole unas filas y unos municipios inventados.
     */
    Preparacion preparar(List<Map<String, String>> filas, List<MunicipioDTO> municipios)
            throws DatosNoValidosException {
        if (!filas.isEmpty()) {
            for (String columna : COLUMNAS) {
                if (!filas.get(0).containsKey(columna)) {
                    throw new DatosNoValidosException("El fichero no parece el de alojamientos rurales: "
                            + "le falta la columna \"" + columna + "\".");
                }
            }
        }

        NombresMunicipio buscador = new NombresMunicipio(municipios);
        Map<String, LugarDTO> lugares = new LinkedHashMap<>();
        Map<String, Integer> descartadas = new LinkedHashMap<>();
        int telefonosQuitados = 0;

        for (Map<String, String> fila : filas) {
            MunicipioDTO municipio = buscador.buscar(fila.get(COL_PROVINCIA), fila.get(COL_MUNICIPIO));
            if (municipio == null) {
                descartadas.merge(SIN_MUNICIPIO, 1, Integer::sum);
                continue;
            }

            String telefono = sinGuion(fila.get(COL_TELEFONO));
            if (telefono != null && !telefono.matches(LugaresService.PATRON_TELEFONO)) {
                telefono = null;          // un teléfono raro no es motivo para perder el alojamiento
                telefonosQuitados++;
            }

            LugarDTO dto = new LugarDTO(null, sinGuion(fila.get(COL_NOMBRE)), Categoria.ALOJAMIENTO, municipio,
                    sinGuion(fila.get(COL_DIRECCION)), telefono, null, null, null);
            try {
                dto = lugaresService.validar(dto);
            } catch (DatosNoValidosException ex) {
                descartadas.merge(NO_VALIDA, 1, Integer::sum);
                continue;
            }

            String clave = clave(dto);
            if (lugares.containsKey(clave)) {
                descartadas.merge(REPETIDA, 1, Integer::sum);
                continue;
            }
            lugares.put(clave, dto);
        }
        return new Preparacion(lugares, descartadas, telefonosQuitados);
    }

    /**
     * Clave que reconoce el mismo alojamiento en la siguiente importación.
     * El CSV no trae un número de registro, así que se usa municipio + nombre + dirección.
     * Si la Junta cambia el nombre o la dirección, se verá como uno nuevo.
     */
    static String clave(LugarDTO dto) {
        String direccion = dto.direccion() == null ? "" : NombresMunicipio.simplificar(dto.direccion());
        return dto.municipio().codigoIne() + "|" + NombresMunicipio.simplificar(dto.nombre()) + "|" + direccion;
    }

    /** La Junta pone "-" cuando no hay dato. */
    private static String sinGuion(String valor) {
        String limpio = Textos.limpiar(valor);
        return "-".equals(limpio) ? null : limpio;
    }
}
