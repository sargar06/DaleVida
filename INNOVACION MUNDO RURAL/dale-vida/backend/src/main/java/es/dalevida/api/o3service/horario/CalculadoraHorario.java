package es.dalevida.api.o3service.horario;

import es.dalevida.api.o0dto.lugares.EstadoApertura;
import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Dice si un lugar está abierto a partir de su horario en formato OpenStreetMap
 * ({@code opening_hours}).
 *
 * <p>Entiende la parte más habitual del formato:
 * <ul>
 *   <li>{@code 24/7}</li>
 *   <li>{@code Mo-Fr 09:00-14:00,17:00-20:00; Sa 10:00-13:00}</li>
 *   <li>{@code Mo,We,Fr 10:00-12:00} · {@code Su off} · {@code 08:00-15:00} (todos los días)</li>
 * </ul>
 * Cualquier otra cosa (festivos «PH», meses, «sunrise», horarios que pasan de medianoche…)
 * devuelve {@link EstadoApertura#DESCONOCIDO}. Preferimos decir «no lo sé» a decir
 * «cerrado» y mandar a alguien a otro pueblo sin motivo (criterio CA-5).
 *
 * <p>Como en OSM, si una regla posterior menciona un día, sustituye a las anteriores para ese
 * día, y los días que no aparecen en ninguna regla están cerrados.
 */
@Component
public class CalculadoraHorario {

    private static final String DIA = "(?:Mo|Tu|We|Th|Fr|Sa|Su)";
    private static final String DIAS = DIA + "(?:-" + DIA + ")?(?:," + DIA + "(?:-" + DIA + ")?)*";
    private static final String TRAMO = "\\d{2}:\\d{2}-\\d{2}:\\d{2}";
    private static final String TRAMOS = TRAMO + "(?:," + TRAMO + ")*";

    private static final Pattern REGLA_CON_DIAS =
            Pattern.compile("^(" + DIAS + ")\\s+(" + TRAMOS + "|off|closed)$");
    private static final Pattern REGLA_SIN_DIAS = Pattern.compile("^(" + TRAMOS + ")$");

    private static final List<String> CODIGOS_DIA = List.of("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su");

    /**
     * @param horario texto {@code opening_hours} o {@code null}
     * @param momento fecha y hora local del lugar
     */
    public EstadoApertura estado(@Nullable String horario, ZonedDateTime momento) {
        if (horario == null || horario.isBlank()) {
            return EstadoApertura.DESCONOCIDO;
        }
        String texto = horario.trim();
        if (texto.equals("24/7")) {
            return EstadoApertura.ABIERTO;
        }
        Map<DayOfWeek, List<Tramo>> semana = interpretar(texto);
        if (semana == null) {
            return EstadoApertura.DESCONOCIDO;
        }
        List<Tramo> hoy = semana.get(momento.getDayOfWeek());
        if (hoy == null) {
            return EstadoApertura.CERRADO;
        }
        int minuto = momento.getHour() * 60 + momento.getMinute();
        boolean abierto = hoy.stream().anyMatch(t -> t.contiene(minuto));
        return abierto ? EstadoApertura.ABIERTO : EstadoApertura.CERRADO;
    }

    /** Convierte el texto en «qué tramos hay cada día». Devuelve null si no lo entiende. */
    private static @Nullable Map<DayOfWeek, List<Tramo>> interpretar(String texto) {
        Map<DayOfWeek, List<Tramo>> semana = new EnumMap<>(DayOfWeek.class);
        for (String bruta : texto.split(";")) {
            String regla = bruta.trim();
            if (regla.isEmpty()) {
                continue;
            }
            List<DayOfWeek> dias;
            String parteHoras;
            Matcher conDias = REGLA_CON_DIAS.matcher(regla);
            Matcher sinDias = REGLA_SIN_DIAS.matcher(regla);
            if (conDias.matches()) {
                dias = dias(conDias.group(1));
                parteHoras = conDias.group(2);
            } else if (sinDias.matches()) {
                dias = List.of(DayOfWeek.values());
                parteHoras = sinDias.group(1);
            } else {
                return null;
            }
            List<Tramo> tramos;
            if (parteHoras.equals("off") || parteHoras.equals("closed")) {
                tramos = List.of();
            } else {
                tramos = tramos(parteHoras);
                if (tramos == null) {
                    return null;
                }
            }
            for (DayOfWeek dia : dias) {
                semana.put(dia, tramos);   // la regla posterior manda sobre la anterior
            }
        }
        return semana.isEmpty() ? null : semana;
    }

    /** «Mo-Fr,Su» → [lunes … viernes, domingo]. Admite rangos que dan la vuelta (Fr-Mo). */
    private static List<DayOfWeek> dias(String texto) {
        List<DayOfWeek> resultado = new ArrayList<>();
        for (String parte : texto.split(",")) {
            String[] extremos = parte.split("-");
            int desde = CODIGOS_DIA.indexOf(extremos[0]);
            int hasta = extremos.length == 2 ? CODIGOS_DIA.indexOf(extremos[1]) : desde;
            for (int i = desde; ; i = (i + 1) % 7) {
                resultado.add(DayOfWeek.of(i + 1));
                if (i == hasta) {
                    break;
                }
            }
        }
        return resultado;
    }

    /** «09:00-14:00,17:00-20:00» → tramos en minutos. Null si una hora no es válida. */
    private static @Nullable List<Tramo> tramos(String texto) {
        List<Tramo> resultado = new ArrayList<>();
        for (String parte : texto.split(",")) {
            String[] horas = parte.split("-");
            int inicio = minutos(horas[0], false);
            int fin = minutos(horas[1], true);
            if (inicio < 0 || fin < 0 || fin <= inicio) {
                return null;   // hora imposible o tramo que pasa de medianoche: aún no soportado
            }
            resultado.add(new Tramo(inicio, fin));
        }
        return resultado;
    }

    /** «09:30» → 570. Devuelve -1 si no es una hora válida. «24:00» solo vale como final. */
    private static int minutos(String hhmm, boolean esFinal) {
        int horas = Integer.parseInt(hhmm.substring(0, 2));
        int mins = Integer.parseInt(hhmm.substring(3, 5));
        if (mins > 59 || horas > 24 || (horas == 24 && (mins != 0 || !esFinal))) {
            return -1;
        }
        return horas * 60 + mins;
    }

    /** Un tramo abierto: desde el minuto {@code inicio} (incluido) hasta {@code fin} (excluido). */
    private record Tramo(int inicio, int fin) {
        boolean contiene(int minuto) {
            return minuto >= inicio && minuto < fin;
        }
    }
}
