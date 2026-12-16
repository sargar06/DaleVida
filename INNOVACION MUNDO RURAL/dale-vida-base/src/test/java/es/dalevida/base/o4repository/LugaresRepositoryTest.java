package es.dalevida.base.o4repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Los comodines de LIKE (% y _) escritos en el buscador se buscan como texto normal. */
class LugaresRepositoryTest {

    @Test
    void escapa_los_comodines() {
        assertEquals("50\\%", LugaresRepository.escaparComodines("50%"));
        assertEquals("a\\_b", LugaresRepository.escaparComodines("a_b"));
        assertEquals("c:\\\\", LugaresRepository.escaparComodines("c:\\"));
        assertEquals("Peña", LugaresRepository.escaparComodines("Peña"));
    }
}
