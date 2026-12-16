package es.dalevida.api.o1controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.dalevida.api.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** Buscador de municipios. */
class MunicipiosApiTest extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    @Test
    void busca_sin_distinguir_mayusculas_y_ordena_por_nombre() throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", "PRUEBA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nombre").value("Lejosprueba"))
                .andExpect(jsonPath("$[0].codigoIne").value("99003"));
    }

    @Test
    void estan_cargados_los_municipios_reales() throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", "Ciudad Real"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoIne").value("13034"))
                .andExpect(jsonPath("$[0].provincia").value("Ciudad Real"));
    }

    @Test
    void no_distingue_tildes_y_pone_primero_los_que_empiezan_por_el_texto() throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", "alcazar de san"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Alcázar de San Juan"));
        mvc.perform(get("/api/v1/municipios").param("q", "PEÑA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value(org.hamcrest.Matchers.startsWith("Peña")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%%", "__", "\\\\", "%a%", "' OR '1'='1"})
    void los_comodines_y_comillas_se_tratan_como_texto(String q) throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", q))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void los_comodines_de_sql_se_tratan_como_texto() throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", "%%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void exige_al_menos_dos_letras() throws Exception {
        mvc.perform(get("/api/v1/municipios").param("q", "a"))
                .andExpect(status().isBadRequest());
    }
}
