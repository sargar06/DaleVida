package es.dalevida.api.o1controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.dalevida.api.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Endpoints públicos de lugares, de punta a punta (HTTP → servicio → PostGIS). */
class LugaresApiTest extends PruebaIntegracion {

    private static final String CERCA = "/api/v1/lugares?lat=39&lon=-3";

    @Autowired
    private MockMvc mvc;

    @Test
    void devuelve_los_lugares_cercanos_ordenados_por_distancia_sin_los_ocultos() throws Exception {
        mvc.perform(get(CERCA + "&radioKm=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nombre").value("Farmacia Centro"))
                .andExpect(jsonPath("$[0].estado").value("ABIERTO"))       // 24/7
                .andExpect(jsonPath("$[1].nombre").value("Tienda de la Plaza"))
                .andExpect(jsonPath("$[2].nombre").value("Farmacia Otraprueba"))
                .andExpect(jsonPath("$[2].estado").value("DESCONOCIDO"))   // sin horario: nunca «cerrado»
                .andExpect(content().string(not(containsString("Cerrada Definitivamente"))));
    }

    @Test
    void filtra_por_categoria_y_respeta_el_radio() throws Exception {
        mvc.perform(get(CERCA + "&radioKm=50&categoria=FARMACIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))                   // la de 55 km queda fuera
                .andExpect(jsonPath("$[0].distanciaM").value(111));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/lugares?lat=200&lon=-3",                  // latitud imposible
        "/api/v1/lugares?lat=39&lon=-3&radioKm=51",        // radio por encima del máximo
        "/api/v1/lugares?lat=39&lon=-3&radioKm=0",
        "/api/v1/lugares?lat=39&lon=-3&categoria=XXX",     // categoría que no existe
        "/api/v1/lugares?lat=39&lon=-3&categoria=FARMACIA'--",
        "/api/v1/lugares?lon=-3",                          // falta la latitud
        "/api/v1/lugares?lat=abc&lon=-3",
        "/api/v1/lugares/no-es-un-uuid"
    })
    void rechaza_entradas_invalidas_con_400_sin_detalles_internos(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("es.dalevida"))));
    }

    @Test
    void devuelve_la_ficha_de_un_lugar() throws Exception {
        mvc.perform(get("/api/v1/lugares/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Farmacia Centro"))
                .andExpect(jsonPath("$.municipio").value("Villaprueba"))
                .andExpect(jsonPath("$.web").value("https://farmacia.example"))
                .andExpect(jsonPath("$.precios").isEmpty())             // no es gasolinera: sin precios
                .andExpect(jsonPath("$.version").doesNotExist())        // campos internos no salen
                .andExpect(jsonPath("$.fuente").doesNotExist());
    }

    @Test
    void un_lugar_oculto_y_uno_inexistente_dan_exactamente_el_mismo_404() throws Exception {
        String oculto = mvc.perform(get("/api/v1/lugares/00000000-0000-0000-0000-000000000004"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"))
                .andReturn().getResponse().getContentAsString();
        String inexistente = mvc.perform(get("/api/v1/lugares/00000000-0000-0000-0000-0000000000ff"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        // Solo puede cambiar el campo "instance" (la URL pedida).
        org.assertj.core.api.Assertions.assertThat(sinInstance(oculto)).isEqualTo(sinInstance(inexistente));
    }

    private static String sinInstance(String json) {
        return json.replaceAll("\"instance\":\"[^\"]*\"", "");
    }
}
