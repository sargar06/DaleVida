package es.dalevida.api.o3service.horario;

import static org.assertj.core.api.Assertions.assertThat;

import es.dalevida.api.o0dto.lugares.EstadoApertura;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Prueba unitaria (sin base de datos ni Spring) del cálculo «abierto ahora». */
class CalculadoraHorarioTest {

    private final CalculadoraHorario calculadora = new CalculadoraHorario();

    /** Un momento concreto: «el MONDAY de la semana del 1 de enero de 2030 a las 10:00». */
    private static ZonedDateTime momento(DayOfWeek dia, String hora) {
        LocalDate fecha = LocalDate.of(2030, 1, 1).with(TemporalAdjusters.nextOrSame(dia));
        return ZonedDateTime.of(fecha, LocalTime.parse(hora), ZonaHoraria.PENINSULA);
    }

    @ParameterizedTest(name = "{0} · {1} {2} → {3}")
    @CsvSource(delimiter = '|', textBlock = """
            24/7                                      | SUNDAY    | 03:00 | ABIERTO
            Mo-Fr 09:00-14:00                         | MONDAY    | 10:00 | ABIERTO
            Mo-Fr 09:00-14:00                         | MONDAY    | 09:00 | ABIERTO
            Mo-Fr 09:00-14:00                         | MONDAY    | 14:00 | CERRADO
            Mo-Fr 09:00-14:00                         | MONDAY    | 15:00 | CERRADO
            Mo-Fr 09:00-14:00                         | SATURDAY  | 10:00 | CERRADO
            Mo-Fr 09:00-14:00,17:00-20:00             | MONDAY    | 18:00 | ABIERTO
            Mo-Fr 09:00-14:00,17:00-20:00             | MONDAY    | 16:00 | CERRADO
            Mo-Fr 09:00-14:00; We off                 | WEDNESDAY | 10:00 | CERRADO
            Mo-Fr 09:00-14:00; Sa 10:00-13:00         | SATURDAY  | 11:00 | ABIERTO
            Mo,We,Fr 10:00-12:00                      | FRIDAY    | 11:00 | ABIERTO
            Mo,We,Fr 10:00-12:00                      | TUESDAY   | 11:00 | CERRADO
            Fr-Mo 10:00-12:00                         | SUNDAY    | 11:00 | ABIERTO
            Fr-Mo 10:00-12:00                         | WEDNESDAY | 11:00 | CERRADO
            08:00-15:00                               | SUNDAY    | 09:00 | ABIERTO
            Mo-Su 09:00-24:00                         | MONDAY    | 23:30 | ABIERTO
            Mo-Fr 22:00-02:00                         | MONDAY    | 23:00 | DESCONOCIDO
            Mo-Fr 09:00-14:00; PH off                 | MONDAY    | 10:00 | DESCONOCIDO
            sunrise-sunset                            | MONDAY    | 10:00 | DESCONOCIDO
            Mo-Fr 25:00-26:00                         | MONDAY    | 10:00 | DESCONOCIDO
            Mo-Fr 09:60-14:00                         | MONDAY    | 10:00 | DESCONOCIDO
            cerrado por vacaciones                    | MONDAY    | 10:00 | DESCONOCIDO
            """)
    void calcula_el_estado(String horario, DayOfWeek dia, String hora, EstadoApertura esperado) {
        assertThat(calculadora.estado(horario, momento(dia, hora))).isEqualTo(esperado);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void sin_horario_es_desconocido_nunca_cerrado(String horario) {
        assertThat(calculadora.estado(horario, momento(DayOfWeek.MONDAY, "10:00")))
                .isEqualTo(EstadoApertura.DESCONOCIDO);
    }
}
