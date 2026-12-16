package es.dalevida.base.o3service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.dalevida.base.o0dto.MunicipioDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests de las reglas de un municipio (sin base de datos). */
class MunicipiosServiceTest {

    private final MunicipiosService service = new MunicipiosService();

    @Test
    void un_municipio_correcto_pasa_limpio() throws Exception {
        MunicipioDTO limpio = service.validar(new MunicipioDTO(" 24089 ", " León ", "León"));
        assertEquals(new MunicipioDTO("24089", "León", "León"), limpio);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2408", "240890", "24O89", "abcde"})
    void el_codigo_ine_son_5_cifras(String codigo) {
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(new MunicipioDTO(codigo, "León", "León")));
    }

    @Test
    void nombre_y_provincia_son_obligatorios() {
        assertThrows(DatosNoValidosException.class,
                () -> service.validar(new MunicipioDTO("24089", " ", null)));
    }
}
