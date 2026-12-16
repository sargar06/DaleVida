package es.dalevida.api.o3service.importacion;

import static org.assertj.core.api.Assertions.assertThat;

import es.dalevida.api.o0dto.lugares.EstadoApertura;
import es.dalevida.api.o3service.horario.CalculadoraHorario;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Horarios del Ministerio → formato OpenStreetMap. */
class TraductorHorarioMineturTest {

    private final TraductorHorarioMinetur traductor = new TraductorHorarioMinetur();

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            L-D: 24H                              | 24/7
            l-d: 24h                              | 24/7
            L-V: 24H                              | Mo-Fr 00:00-24:00
            L-D: 07:00-23:00                      | Mo-Su 07:00-23:00
            L-V: 06:00-22:00; S: 07:00-15:00      | Mo-Fr 06:00-22:00; Sa 07:00-15:00
            L-S: 6:00-14:00 y 16:00-22:00         | Mo-Sa 06:00-14:00,16:00-22:00
            L, X, V: 09:00-13:00                  | Mo,We,Fr 09:00-13:00
            L-V: 07:00-21:00; S-D: 08:00-14:00    | Mo-Fr 07:00-21:00; Sa-Su 08:00-14:00
            D: 09:00-14:00                        | Su 09:00-14:00
            """)
    void traduce_los_formatos_habituales(String ministerio, String osm) {
        assertThat(traductor.traducir(ministerio)).isEqualTo(osm);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "   ",
        "Consultar en la estación",
        "L-D: 25:00-26:00",          // horas imposibles
        "L-D: 07:00-22:61",
        "Lunes a viernes: 07:00-22:00",
        "L-D: 07:00-22:00; ¿festivos?",
        "Z: 07:00-22:00"
    })
    void lo_que_no_entiende_queda_como_desconocido(String ministerio) {
        assertThat(traductor.traducir(ministerio)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "L-D: 24H",
        "L-V: 06:00-22:00; S: 07:00-15:00",
        "L-S: 6:00-14:00 y 16:00-22:00",
        "L, X, V: 09:00-13:00"
    })
    void lo_traducido_lo_entiende_la_calculadora_de_horarios(String ministerio) {
        // Lunes 7 de enero de 2030 a las 10:00: en todos estos ejemplos está abierto.
        ZonedDateTime lunesPorLaManana = ZonedDateTime.of(2030, 1, 7, 10, 0, 0, 0, ZoneId.of("Europe/Madrid"));
        assertThat(new CalculadoraHorario().estado(traductor.traducir(ministerio), lunesPorLaManana))
                .isEqualTo(EstadoApertura.ABIERTO);
    }
}
