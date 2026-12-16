package es.dalevida.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** Prueba S-1 de SEGURIDAD.md: sin configuración, la API no arranca y dice qué falta. */
class ComprobadorConfiguracionTest {

    @Test
    void detecta_las_variables_que_faltan_o_estan_vacias() {
        MockEnvironment entorno = new MockEnvironment()
                .withProperty("DB_URL", "jdbc:postgresql://localhost/x")
                .withProperty("DB_USER", "   ");

        assertThat(ComprobadorConfiguracion.faltan(entorno))
                .contains("DB_USER", "DB_PASSWORD", "SUPABASE_JWKS_URI")
                .doesNotContain("DB_URL");
    }

    @Test
    void con_todo_definido_no_falta_nada() {
        MockEnvironment entorno = new MockEnvironment();
        ComprobadorConfiguracion.OBLIGATORIAS.forEach(nombre -> entorno.setProperty(nombre, "valor"));

        assertThat(ComprobadorConfiguracion.faltan(entorno)).isEmpty();
    }
}
