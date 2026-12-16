package es.dalevida.api.config;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.dalevida.api.soporte.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas S-3 y relacionadas de SEGURIDAD.md: lo que no está abierto, está cerrado. */
class SeguridadTest extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    @Test
    void la_zona_de_gestion_exige_token() throws Exception {
        mvc.perform(get("/api/v1/gestion/lugares"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void un_token_falso_se_rechaza() throws Exception {
        mvc.perform(get("/api/v1/gestion/lugares")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer esto.no.es-un-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void la_api_publica_es_de_solo_lectura() throws Exception {
        mvc.perform(post("/api/v1/lugares")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/lugares/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void las_rutas_no_declaradas_estan_cerradas() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void health_responde_sin_dar_detalles() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(content().string(not(containsString("postgres"))));
    }

    @Test
    void envia_cabeceras_de_seguridad() throws Exception {
        mvc.perform(get("/api/v1/lugares?lat=39&lon=-3"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("Cache-Control"));
    }
}
