package es.dalevida.base.o3service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import es.dalevida.base.o0dto.MunicipioDTO;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests del buscador de municipios por nombre (con casos reales del CSV de la Junta).
 */
class NombresMunicipioTest {

    private static final MunicipioDTO ACEBRON = new MunicipioDTO("16002", "El Acebrón", "Cuenca");
    private static final MunicipioDTO CHINCHILLA = new MunicipioDTO("02029", "Chinchilla de Montearagón", "Albacete");
    private static final MunicipioDTO ALCOBA = new MunicipioDTO("13006", "Alcoba de los Montes", "Ciudad Real");
    private static final MunicipioDTO CALZADA = new MunicipioDTO("45030", "La Calzada de Oropesa", "Toledo");
    private static final MunicipioDTO OROPESA = new MunicipioDTO("45125", "Oropesa", "Toledo");

    private final NombresMunicipio buscador =
            new NombresMunicipio(List.of(ACEBRON, CHINCHILLA, ALCOBA, CALZADA, OROPESA));

    @ParameterizedTest
    @CsvSource({
        "'ACEBRÓN, EL',            el acebron",
        "CHINCHILLA DE MONTE-ARAGÓN, chinchilla de montearagon",
        "'  Villanueva   de la  Jara ', villanueva de la jara",
        "'CASAS DE LOS PINOS, LAS', las casas de los pinos"
    })
    void simplificar(String original, String esperado) {
        assertEquals(esperado, NombresMunicipio.simplificar(original));
    }

    @Test
    void encuentra_los_casos_dificiles_del_csv() {
        assertEquals(ACEBRON, buscador.buscar("CUENCA", "ACEBRÓN, EL"), "artículo al final");
        assertEquals(CHINCHILLA, buscador.buscar("ALBACETE", "CHINCHILLA DE MONTE-ARAGÓN"), "guion");
        assertEquals(ALCOBA, buscador.buscar("CIUDAD REAL", "ALCOBA"), "alias escrito a mano");
        assertEquals(CALZADA, buscador.buscar("TOLEDO", "CALZADA DE OROPESA"), "sin el artículo");
        assertEquals(OROPESA, buscador.buscar("TOLEDO", "OROPESA"));
    }

    @Test
    void no_inventa_cuando_no_esta() {
        assertNull(buscador.buscar("CUENCA", "CHINCHILLA DE MONTE-ARAGÓN"), "otra provincia");
        assertNull(buscador.buscar("-", "-"));
        assertNull(buscador.buscar("TOLEDO", "PUEBLO QUE NO EXISTE"));
        assertNull(buscador.buscar(null, "OROPESA"));
    }
}
