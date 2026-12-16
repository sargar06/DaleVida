package es.dalevida.base.o3service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o4repository.fichero.LectorCSV;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests del importador SIN base de datos: se prueba preparar(), que convierte y valida.
 * El fichero de muestra (src/test/resources) imita al de la Junta, con sus casos raros.
 */
class ImportacionAlojamientosServiceTest {

    private static final List<MunicipioDTO> MUNICIPIOS = List.of(
            new MunicipioDTO("16002", "El Acebrón", "Cuenca"),
            new MunicipioDTO("02029", "Chinchilla de Montearagón", "Albacete"),
            new MunicipioDTO("13006", "Alcoba de los Montes", "Ciudad Real"),
            new MunicipioDTO("45030", "La Calzada de Oropesa", "Toledo"));

    private final ImportacionAlojamientosService service = new ImportacionAlojamientosService();

    private ImportacionAlojamientosService.Preparacion prepararMuestra() throws Exception {
        Path muestra = Path.of(getClass().getResource("/es/dalevida/base/alojamientos-muestra.csv").toURI());
        List<Map<String, String>> filas = LectorCSV.leer(muestra, StandardCharsets.ISO_8859_1, ';');
        return service.preparar(filas, MUNICIPIOS);
    }

    @Test
    void cuenta_buenas_y_descartadas_por_motivo() throws Exception {
        ImportacionAlojamientosService.Preparacion p = prepararMuestra();

        assertEquals(4, p.lugares().size());
        assertEquals(2, p.descartadas().get(ImportacionAlojamientosService.SIN_MUNICIPIO), "'-' y el pueblo inventado");
        assertEquals(1, p.descartadas().get(ImportacionAlojamientosService.REPETIDA), "misma casa, otra vez");
        assertEquals(1, p.telefonosQuitados(), "926-11-22 no es un teléfono válido");
    }

    @Test
    void convierte_cada_fila_en_un_alojamiento_limpio() throws Exception {
        List<LugarDTO> lugares = List.copyOf(prepararMuestra().lugares().values());

        LugarDTO encinar = lugares.get(0);
        assertEquals("CASA RURAL EL ENCINAR", encinar.nombre());
        assertEquals(Categoria.ALOJAMIENTO, encinar.categoria());
        assertEquals("16002", encinar.municipio().codigoIne());
        assertEquals("969123456", encinar.telefono());

        LugarDTO molino = lugares.get(2);
        assertEquals("CASA \"EL MOLINO\"", molino.nombre());
        assertNull(molino.direccion(), "'-' significa sin dato");
        assertNull(molino.telefono());

        assertNull(lugares.get(3).telefono(), "el teléfono raro se quita, el alojamiento se queda");
    }

    @Test
    void la_clave_no_cambia_por_mayusculas_ni_tildes() {
        MunicipioDTO m = MUNICIPIOS.get(0);
        LugarDTO a = new LugarDTO(null, "Casa Rural El Encinar", Categoria.ALOJAMIENTO, m, "C/ Mayor, 1", null, null, null, null);
        LugarDTO b = new LugarDTO(null, "CASA RURAL EL ENCINAR", Categoria.ALOJAMIENTO, m, "c/ mayor 1", null, null, null, null);

        assertEquals(ImportacionAlojamientosService.clave(a), ImportacionAlojamientosService.clave(b));
    }

    @Test
    void un_fichero_que_no_es_el_de_alojamientos_se_rechaza() {
        List<Map<String, String>> filas = List.of(Map.of("Nombre", "Gasolinera", "Pueblo", "León"));

        assertThrows(DatosNoValidosException.class, () -> service.preparar(filas, MUNICIPIOS));
    }
}
