package es.dalevida.api.o4externo.carburantes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import es.dalevida.api.config.DaleVidaProperties;
import es.dalevida.api.o4externo.ErrorFuenteExterna;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cliente del Ministerio contra un servidor FALSO: los tests nunca llaman a Internet.
 */
class CarburantesClienteTest {

    private static final String BASE = "https://carburantes.test/api";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final CarburantesCliente cliente = new CarburantesCliente(builder, new DaleVidaProperties(
            URI.create("https://auth.test/auth/v1"), URI.create("https://auth.test/jwks"),
            new DaleVidaProperties.Importacion(
                    new DaleVidaProperties.Carburantes(URI.create(BASE), List.of("24"), false))),
            JsonMapper.builder().build());

    @Test
    void lee_las_estaciones_con_tildes_y_espacios_en_las_claves() {
        servidor.expect(requestTo(BASE + "/EstacionesTerrestres/FiltroProvincia/24"))
                .andExpect(header(HttpHeaders.USER_AGENT, "DaleVida/1.0 (proyecto educativo)"))
                .andRespond(withSuccess(new ClassPathResource("externo/carburantes-leon.json"),
                        MediaType.APPLICATION_JSON));

        RespuestaCarburantes respuesta = cliente.porProvincia("24");

        assertThat(respuesta.resultado()).isEqualTo("OK");
        assertThat(respuesta.fecha()).isEqualTo("12/12/2026 08:30:00");
        assertThat(respuesta.estaciones()).hasSize(8);
        EstacionCarburantes primera = respuesta.estaciones().getFirst();
        assertThat(primera.id()).isEqualTo("990001");
        assertThat(primera.rotulo()).isEqualTo("ESTACIÓN PRUEBA UNO");
        assertThat(primera.direccion()).isEqualTo("AVENIDA DE PRUEBA, 1");
        assertThat(primera.longitud()).isEqualTo("-5,571000");
        assertThat(primera.precioGasolina95()).isEqualTo("1,559");
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "123", "2a", "../", "13/../../x", "", " 13"})
    void rechaza_provincias_mal_formadas_sin_llamar_a_nadie(String provincia) {
        assertThatThrownBy(() -> cliente.porProvincia(provincia))
                .isInstanceOf(IllegalArgumentException.class);
        servidor.verify();   // no se ha hecho ninguna llamada
    }

    @Test
    void un_error_del_ministerio_es_un_error_de_fuente_externa() {
        servidor.expect(requestTo(BASE + "/EstacionesTerrestres/FiltroProvincia/24"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> cliente.porProvincia("24"))
                .isInstanceOf(ErrorFuenteExterna.class)
                .hasMessageContaining("500");
    }

    @Test
    void una_respuesta_que_no_es_json_es_un_error_de_fuente_externa() {
        servidor.expect(requestTo(BASE + "/EstacionesTerrestres/FiltroProvincia/24"))
                .andRespond(withSuccess("<html>Mantenimiento</html>", MediaType.TEXT_HTML));

        assertThatThrownBy(() -> cliente.porProvincia("24"))
                .isInstanceOf(ErrorFuenteExterna.class);
    }

    @Test
    void una_respuesta_demasiado_grande_se_rechaza() {
        byte[] enorme = new byte[CarburantesCliente.MAXIMO_BYTES + 10];
        servidor.expect(requestTo(BASE + "/EstacionesTerrestres/FiltroProvincia/24"))
                .andRespond(withSuccess(enorme, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> cliente.porProvincia("24"))
                .isInstanceOf(ErrorFuenteExterna.class)
                .hasMessageContaining("demasiado grande");
    }
}
