package es.dalevida.api.o3service.importacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Conversión de los textos del Ministerio y de los nombres de municipio. */
class LectorDatosMineturTest {

    @Test
    void lee_numeros_con_coma_decimal() {
        assertThat(LectorDatosMinetur.coordenada("38,985972")).isEqualTo(38.985972);
        assertThat(LectorDatosMinetur.coordenada("-3,927306")).isEqualTo(-3.927306);
        assertThat(LectorDatosMinetur.precio("1,559")).isEqualByComparingTo(new BigDecimal("1.559"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "0", "0,000", "-1,5", "10,000", "99,999", "1,5591", "1e3", "NaN"})
    void descarta_precios_no_validos(String texto) {
        assertThat(LectorDatosMinetur.precio(texto)).isNull();
    }

    @Test
    void limpia_textos_y_respeta_la_longitud_maxima() {
        assertThat(LectorDatosMinetur.texto("  REPSOL \n  CENTRO  ", 120)).isEqualTo("REPSOL CENTRO");
        assertThat(LectorDatosMinetur.texto("   ", 120)).isNull();
        assertThat(LectorDatosMinetur.texto("x".repeat(121), 120)).isNull();
    }

    @Test
    void lee_la_fecha_de_los_precios() {
        assertThat(LectorDatosMinetur.fecha("12/12/2026 08:30:00")).isEqualTo(LocalDate.of(2026, 12, 12));
        assertThat(LectorDatosMinetur.fecha("2026-12-12")).isNull();
        assertThat(LectorDatosMinetur.fecha(null)).isNull();
    }

    @Test
    void solo_acepta_coordenadas_de_espana() {
        assertThat(LectorDatosMinetur.enEspana(40.4, -3.7)).isTrue();     // Madrid
        assertThat(LectorDatosMinetur.enEspana(28.1, -15.4)).isTrue();    // Las Palmas
        assertThat(LectorDatosMinetur.enEspana(0, 0)).isFalse();
        assertThat(LectorDatosMinetur.enEspana(48.8, 2.3)).isFalse();     // París
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Bañeza (La)               | la baneza
            La Bañeza                 | la baneza
            Coruña, A                 | a coruna
            San Andrés del Rabanedo   | san andres del rabanedo
            ALCÁZAR DE SAN JUAN       | alcazar de san juan
            """)
    void normaliza_nombres_de_municipio(String nombre, String esperado) {
        assertThat(NormalizadorNombres.normalizar(nombre)).isEqualTo(esperado);
    }
}
