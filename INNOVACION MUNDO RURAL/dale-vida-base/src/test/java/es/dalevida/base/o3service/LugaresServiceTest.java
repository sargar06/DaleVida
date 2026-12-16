package es.dalevida.base.o3service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o0dto.MunicipioDTO;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Tests de las reglas de un lugar (LugaresService.validar).
 *
 * No necesitan base de datos: validar() se ejecuta ANTES de ir a ella.
 * Se ejecutan con "Test" en NetBeans o con: mvn test
 */
class LugaresServiceTest {

    private final LugaresService service = new LugaresService();
    private static final MunicipioDTO LEON = new MunicipioDTO("24089", "León", "León");

    /** Un lugar correcto, para ir cambiándole un dato en cada test. */
    private static LugarDTO lugar(String nombre, String telefono, BigDecimal lat, BigDecimal lon) {
        return new LugarDTO(null, nombre, Categoria.FARMACIA, LEON, null, telefono, null, lat, lon);
    }

    @Test
    void un_lugar_correcto_pasa_y_se_limpian_los_espacios() throws Exception {
        LugarDTO limpio = service.validar(new LugarDTO(null, "  Farmacia  ", Categoria.FARMACIA, LEON,
                "   ", " 987 000 001 ", null, new BigDecimal("42.5987"), new BigDecimal("-5.5671")));

        assertEquals("Farmacia", limpio.nombre());
        assertNull(limpio.direccion(), "un texto vacío se guarda como null");
        assertEquals("987 000 001", limpio.telefono());
        assertEquals(new BigDecimal("42.598700"), limpio.latitud(), "se redondea a 6 decimales");
    }

    @Test
    void el_nombre_es_obligatorio() {
        DatosNoValidosException ex = assertThrows(DatosNoValidosException.class,
                () -> service.validar(lugar("   ", null, null, null)));
        assertTrue(ex.getMessage().contains("nombre"));
    }

    @Test
    void el_nombre_no_puede_pasar_de_120() {
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(lugar("a".repeat(121), null, null, null)));
    }

    @Test
    void categoria_y_municipio_son_obligatorios_y_se_avisa_de_los_dos_a_la_vez() {
        DatosNoValidosException ex = assertThrows(DatosNoValidosException.class,
                () -> service.validar(new LugarDTO(null, "Algo", null, null, null, null, null, null, null)));
        assertTrue(ex.getMessage().contains("categoría"));
        assertTrue(ex.getMessage().contains("municipio"));
    }

    @Test
    void el_telefono_no_admite_letras() {
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(lugar("Farmacia", "987-ABC-001", null, null)));
    }

    @Test
    void hay_que_poner_las_dos_coordenadas_o_ninguna() {
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(lugar("Farmacia", null, new BigDecimal("42.5"), null)));
    }

    @Test
    void las_coordenadas_tienen_que_estar_en_espana() {
        // París
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(lugar("Farmacia", null, new BigDecimal("48.85"), new BigDecimal("2.35"))));
    }

    @Test
    void canarias_si_vale() throws Exception {
        service.validar(lugar("Farmacia", null, new BigDecimal("28.1"), new BigDecimal("-15.4")));
    }

    @Test
    void para_modificar_hace_falta_el_id() {
        assertThrows(DatosNoValidosException.class,
                () -> service.modificar(lugar("Farmacia", null, null, null)));
    }
}
