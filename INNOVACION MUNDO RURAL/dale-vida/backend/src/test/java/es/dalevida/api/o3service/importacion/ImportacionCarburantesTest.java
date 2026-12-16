package es.dalevida.api.o3service.importacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.dalevida.api.o3service.importacion.ResultadoImportacion.Estado;
import es.dalevida.api.o4externo.ErrorFuenteExterna;
import es.dalevida.api.o4externo.carburantes.CarburantesCliente;
import es.dalevida.api.o4externo.carburantes.EstacionCarburantes;
import es.dalevida.api.o4externo.carburantes.RespuestaCarburantes;
import es.dalevida.api.soporte.PruebaIntegracion;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

/**
 * Importación de carburantes contra la base de datos real (Testcontainers), con el
 * Ministerio sustituido por un doble: nunca se llama a Internet.
 *
 * <p>Cada test usa una provincia distinta para no pisarse con los demás.
 */
class ImportacionCarburantesTest extends PruebaIntegracion {

    @MockitoBean
    private CarburantesCliente ministerio;

    @Autowired
    private ImportacionCarburantesService servicio;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private MockMvc mvc;

    // ---------- León (24): el ejemplo completo ----------

    @Test
    void importa_valida_y_asigna_municipios() throws IOException {
        given(ministerio.porProvincia("24")).willReturn(ejemplo("externo/carburantes-leon.json"));

        ResultadoImportacion r = unica(servicio.importar(List.of("24")));

        // 8 en el ejemplo: 5 válidas; 3 descartadas (coordenadas 0,0 · sin nombre · de Asturias)
        assertThat(r.estado()).isEqualTo(Estado.OK);
        assertThat(r.descartados()).isEqualTo(3);
        assertThat(contarDeProvincia("24")).isEqualTo(5);
        assertThat(lugar("990001")).containsEntry("municipio_ine", "24089")      // por nombre: León
                .containsEntry("horario", "24/7")
                .containsEntry("categoria_codigo", "GASOLINERA");
        assertThat(lugar("990002")).containsEntry("municipio_ine", "24142")      // San Andrés del Rabanedo
                .containsEntry("horario", "Mo-Fr 07:00-22:00; Sa 08:00-15:00");
        assertThat(lugar("990003")).containsEntry("municipio_ine", "24010")      // «Bañeza (La)»
                .containsEntry("horario", "Mo-Sa 06:00-14:00,16:00-22:00");
        assertThat(lugar("990004")).containsEntry("municipio_ine", "24008")      // nombre raro → el más cercano
                .containsEntry("horario", null);                                 // «Consultar…» → desconocido
        assertThat(existe("990005")).isFalse();
        assertThat(existe("990006")).isFalse();
        assertThat(existe("990007")).isFalse();

        assertThat(precios("990001")).containsOnly(
                Map.entry("GASOLINA_95", new BigDecimal("1.559")),
                Map.entry("GASOLINA_98", new BigDecimal("1.699")),
                Map.entry("GASOLEO_A", new BigDecimal("1.459")));
        assertThat(precios("990002")).containsOnlyKeys("GASOLINA_95", "GASOLEO_A", "GASOLEO_B", "GLP");
        // 99,999 € y «abc» se ignoran; la gasolinera se queda con el precio que sí es válido.
        assertThat(precios("990008")).containsOnly(Map.entry("GLP", new BigDecimal("0.909")));
    }

    @Test
    void repetir_la_importacion_no_cambia_nada() throws IOException {
        given(ministerio.porProvincia("24")).willReturn(ejemplo("externo/carburantes-leon.json"));
        servicio.importar(List.of("24"));

        ResultadoImportacion segunda = unica(servicio.importar(List.of("24")));

        assertThat(segunda.estado()).isEqualTo(Estado.OK);
        assertThat(segunda.insertados()).isZero();
        assertThat(segunda.actualizados()).isZero();
        assertThat(ultimoRegistro()).containsEntry("estado", "OK").containsEntry("fuente", "MINETUR");
    }

    @Test
    void la_ficha_de_una_gasolinera_muestra_sus_precios() throws Exception {
        given(ministerio.porProvincia("24")).willReturn(ejemplo("externo/carburantes-leon.json"));
        servicio.importar(List.of("24"));

        mvc.perform(get("/api/v1/lugares/{id}", idDe("990001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("GASOLINERA"))
                .andExpect(jsonPath("$.estado").value("ABIERTO"))
                .andExpect(jsonPath("$.precios.length()").value(3))
                .andExpect(jsonPath("$.precios[0].combustible").value("GASOLINA_95"))
                .andExpect(jsonPath("$.precios[0].precio").value(1.559))
                .andExpect(jsonPath("$.precios[0].fecha").value("2026-12-12"));
    }

    // ---------- Palencia (34): lo verificado no se pisa ----------

    @Test
    void lo_verificado_por_un_ayuntamiento_no_se_sobrescribe_pero_el_precio_si() {
        given(ministerio.porProvincia("34")).willReturn(respuesta(
                estacion("340001", "34", "Palencia", "NOMBRE DEL MINISTERIO", 42.0167, -4.5333, "1,500")));
        servicio.importar(List.of("34"));
        jdbc.sql("UPDATE dalevida.lugar SET nombre = 'Nombre corregido', verificado = true "
                        + "WHERE fuente = 'MINETUR' AND id_en_fuente = '340001'").update();

        given(ministerio.porProvincia("34")).willReturn(respuesta(
                estacion("340001", "34", "Palencia", "OTRO NOMBRE", 42.0167, -4.5333, "1,450")));
        ResultadoImportacion r = unica(servicio.importar(List.of("34")));

        assertThat(r.estado()).isEqualTo(Estado.OK);
        assertThat(r.actualizados()).isZero();
        assertThat(lugar("340001")).containsEntry("nombre", "Nombre corregido");
        assertThat(precios("340001")).containsEntry("GASOLINA_95", new BigDecimal("1.450"));
    }

    // ---------- Zamora (49): umbrales de seguridad ----------

    @Test
    void si_desaparecen_o_se_mueven_demasiadas_se_aborta_sin_tocar_nada() {
        List<EstacionCarburantes> doce = IntStream.range(0, 12)
                .mapToObj(i -> estacion("49%04d".formatted(i), "49", "Zamora", "ZAMORA " + i,
                        41.50 + i * 0.001, -5.75, "1,500"))
                .toList();
        given(ministerio.porProvincia("49")).willReturn(respuesta(doce));
        assertThat(unica(servicio.importar(List.of("49"))).insertados()).isEqualTo(12);

        // 1) La fuente «pierde» 7 de 12 gasolineras: parece un fallo, no 7 cierres en un día.
        given(ministerio.porProvincia("49")).willReturn(respuesta(doce.subList(0, 5)));
        ResultadoImportacion perdidas = unica(servicio.importar(List.of("49")));
        assertThat(perdidas.estado()).isEqualTo(Estado.ABORTADA);
        assertThat(perdidas.motivo()).contains("Desaparecen 7 de 12");
        assertThat(ultimoRegistro()).containsEntry("estado", "ABORTADA");

        // 2) 4 de 12 «se mueven» 10 km: también se para.
        List<EstacionCarburantes> movidas = IntStream.range(0, 12)
                .mapToObj(i -> estacion("49%04d".formatted(i), "49", "Zamora", "ZAMORA " + i,
                        41.50 + i * 0.001 + (i < 4 ? 0.09 : 0), -5.75, "1,400"))
                .toList();
        given(ministerio.porProvincia("49")).willReturn(respuesta(movidas));
        assertThat(unica(servicio.importar(List.of("49"))).estado()).isEqualTo(Estado.ABORTADA);

        // Nada ha cambiado: siguen las 12, en su sitio y con el precio de la primera vez.
        assertThat(contarDeProvincia("49")).isEqualTo(12);
        assertThat(lugar("490000")).containsEntry("lat", 41.50);
        assertThat(precios("490011")).containsEntry("GASOLINA_95", new BigDecimal("1.500"));
    }

    // ---------- Valladolid (47): el Ministerio falla ----------

    @Test
    void si_el_ministerio_falla_queda_registrado_como_error() {
        given(ministerio.porProvincia("47")).willThrow(new ErrorFuenteExterna("El Ministerio ha respondido 503"));

        ResultadoImportacion r = unica(servicio.importar(List.of("47")));

        assertThat(r.estado()).isEqualTo(Estado.ERROR);
        assertThat(ultimoRegistro()).containsEntry("estado", "ERROR");
        assertThat(contarDeProvincia("47")).isZero();
    }

    @Test
    void si_el_ministerio_no_responde_ok_es_un_error() {
        given(ministerio.porProvincia("47")).willReturn(new RespuestaCarburantes("12/12/2026 08:30:00", List.of(), "ERROR"));

        assertThat(unica(servicio.importar(List.of("47"))).estado()).isEqualTo(Estado.ERROR);
    }

    // ---------- Ayudantes ----------

    private RespuestaCarburantes ejemplo(String ruta) throws IOException {
        try (InputStream entrada = new ClassPathResource(ruta).getInputStream()) {
            return json.readValue(entrada, RespuestaCarburantes.class);
        }
    }

    private static RespuestaCarburantes respuesta(EstacionCarburantes... estaciones) {
        return respuesta(List.of(estaciones));
    }

    private static RespuestaCarburantes respuesta(List<EstacionCarburantes> estaciones) {
        return new RespuestaCarburantes("12/12/2026 08:30:00", estaciones, "OK");
    }

    private static EstacionCarburantes estacion(String id, String provincia, String municipio, String rotulo,
                                                double lat, double lon, String precio95) {
        return new EstacionCarburantes(id, provincia, municipio, rotulo, "CALLE DE PRUEBA", "L-D: 24H",
                String.format(Locale.ROOT, "%.6f", lat).replace('.', ','),
                String.format(Locale.ROOT, "%.6f", lon).replace('.', ','),
                precio95, null, null, null, null);
    }

    private static ResultadoImportacion unica(List<ResultadoImportacion> resultados) {
        assertThat(resultados).hasSize(1);
        return resultados.getFirst();
    }

    private Map<String, Object> lugar(String idEnFuente) {
        return jdbc.sql("SELECT * FROM dalevida.lugar WHERE fuente = 'MINETUR' AND id_en_fuente = :id")
                .param("id", idEnFuente).query().singleRow();
    }

    private boolean existe(String idEnFuente) {
        return jdbc.sql("SELECT count(*) FROM dalevida.lugar WHERE fuente = 'MINETUR' AND id_en_fuente = :id")
                .param("id", idEnFuente).query(Long.class).single() > 0;
    }

    private UUID idDe(String idEnFuente) {
        return jdbc.sql("SELECT id FROM dalevida.lugar WHERE fuente = 'MINETUR' AND id_en_fuente = :id")
                .param("id", idEnFuente).query(UUID.class).single();
    }

    private Map<String, BigDecimal> precios(String idEnFuente) {
        return jdbc.sql("""
                        SELECT p.combustible, p.precio FROM dalevida.precio_carburante p
                        JOIN dalevida.lugar l ON l.id = p.lugar_id
                        WHERE l.fuente = 'MINETUR' AND l.id_en_fuente = :id
                        """)
                .param("id", idEnFuente)
                .query((rs, n) -> Map.entry(rs.getString(1), rs.getBigDecimal(2)))
                .list().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private long contarDeProvincia(String provincia) {
        return jdbc.sql("SELECT count(*) FROM dalevida.lugar WHERE fuente = 'MINETUR' AND left(municipio_ine, 2) = :p")
                .param("p", provincia).query(Long.class).single();
    }

    private Map<String, Object> ultimoRegistro() {
        return jdbc.sql("SELECT fuente, estado FROM dalevida.importacion ORDER BY id DESC LIMIT 1")
                .query().singleRow();
    }
}
