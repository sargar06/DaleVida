package es.dalevida.api.o3service.importacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Traduce el horario del Ministerio al formato de OpenStreetMap ({@code opening_hours}), que es
 * el que entiende {@code CalculadoraHorario}.
 *
 * <pre>
 *   L-D: 24H                           →  24/7
 *   L-V: 06:00-22:00; S: 07:00-15:00   →  Mo-Fr 06:00-22:00; Sa 07:00-15:00
 *   L-S: 07:00-14:00 y 16:00-21:00     →  Mo-Sa 07:00-14:00,16:00-21:00
 * </pre>
 *
 * Días del Ministerio: L, M, X, J, V, S, D. Si el texto no encaja, devuelve {@code null}
 * (la app mostrará «horario desconocido»: nunca nos inventamos un horario).
 */
@Component
public class TraductorHorarioMinetur {

    private static final String LETRAS = "LMXJVSD";
    private static final String[] DIAS_OSM = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};

    private static final String DIA = "[" + LETRAS + "]";
    private static final String GRUPO_DIAS = DIA + "(?:\\s*-\\s*" + DIA + ")?";
    private static final Pattern REGLA = Pattern.compile(
            "^(" + GRUPO_DIAS + "(?:\\s*,\\s*" + GRUPO_DIAS + ")*)\\s*:\\s*(.+)$");
    private static final Pattern TRAMO = Pattern.compile("^(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})$");
    private static final Pattern SEPARADOR_TRAMOS = Pattern.compile("\\s*(?:Y|,)\\s*");

    private static final int LONGITUD_MAXIMA = 255;   // la columna horario es varchar(255)

    public @Nullable String traducir(@Nullable String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        List<String> reglas = new ArrayList<>();
        for (String regla : texto.trim().toUpperCase(Locale.ROOT).split("\\s*;\\s*")) {
            String traducida = traducirRegla(regla);
            if (traducida == null) {
                return null;
            }
            reglas.add(traducida);
        }
        if (reglas.equals(List.of("Mo-Su 00:00-24:00"))) {
            return "24/7";
        }
        String resultado = String.join("; ", reglas);
        return resultado.length() <= LONGITUD_MAXIMA ? resultado : null;
    }

    private @Nullable String traducirRegla(String regla) {
        Matcher m = REGLA.matcher(regla);
        if (!m.matches()) {
            return null;
        }
        String dias = traducirDias(m.group(1));
        String horas = m.group(2).trim();
        if (horas.equals("24H")) {
            return dias + " 00:00-24:00";
        }
        List<String> tramos = new ArrayList<>();
        for (String tramo : SEPARADOR_TRAMOS.split(horas)) {
            String traducido = traducirTramo(tramo);
            if (traducido == null) {
                return null;
            }
            tramos.add(traducido);
        }
        return dias + " " + String.join(",", tramos);
    }

    /** {@code "L-V"} → {@code "Mo-Fr"}; {@code "L, X"} → {@code "Mo,We"}. */
    private static String traducirDias(String dias) {
        StringBuilder sb = new StringBuilder();
        for (char c : dias.toCharArray()) {
            int posicion = LETRAS.indexOf(c);
            if (posicion >= 0) {
                sb.append(DIAS_OSM[posicion]);
            } else if (c == '-' || c == ',') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** {@code "7:00-22:00"} → {@code "07:00-22:00"}. Null si la hora no es válida. */
    private static @Nullable String traducirTramo(String tramo) {
        Matcher m = TRAMO.matcher(tramo);
        if (!m.matches()) {
            return null;
        }
        int h1 = Integer.parseInt(m.group(1));
        int m1 = Integer.parseInt(m.group(2));
        int h2 = Integer.parseInt(m.group(3));
        int m2 = Integer.parseInt(m.group(4));
        if (!horaValida(h1, m1) || !horaValida(h2, m2)) {
            return null;
        }
        return "%02d:%02d-%02d:%02d".formatted(h1, m1, h2, m2);
    }

    private static boolean horaValida(int h, int m) {
        return (h >= 0 && h <= 23 && m >= 0 && m <= 59) || (h == 24 && m == 0);
    }
}
