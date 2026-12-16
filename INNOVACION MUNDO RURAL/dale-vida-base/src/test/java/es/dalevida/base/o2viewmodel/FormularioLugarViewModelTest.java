package es.dalevida.base.o2viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.dalevida.base.o3service.DatosNoValidosException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Cómo se convierte lo escrito en las cajas de coordenadas en un número. */
class FormularioLugarViewModelTest {

    @Test
    void acepta_punto_y_coma() throws Exception {
        assertEquals(new BigDecimal("42.5987"), FormularioLugarViewModel.leerCoordenada("42.5987", "Latitud"));
        assertEquals(new BigDecimal("-5.5671"), FormularioLugarViewModel.leerCoordenada(" -5,5671 ", "Longitud"));
    }

    @Test
    void vacio_es_sin_coordenada() throws Exception {
        assertNull(FormularioLugarViewModel.leerCoordenada("  ", "Latitud"));
    }

    @Test
    void un_texto_que_no_es_numero_da_error_entendible() {
        assertThrows(DatosNoValidosException.class, () -> FormularioLugarViewModel.leerCoordenada("-", "Latitud"));
    }
}
