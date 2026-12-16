package es.dalevida.api.o3service.importacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Convierte los textos del Ministerio en datos válidos, o en {@code null} si no lo son.
 * Nunca lanza excepciones: un dato malo se descarta, no rompe la importación.
 */
final class LectorDatosMinetur {

    private static final Pattern NUMERO = Pattern.compile("^-?\\d{1,3}(?:[.,]\\d{1,8})?$");
    private static final Pattern CONTROL = Pattern.compile("\\p{Cntrl}");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final BigDecimal PRECIO_MAXIMO = BigDecimal.TEN;

    private LectorDatosMinetur() {
    }

    /** Texto limpio: sin caracteres de control ni espacios repetidos. Null si queda vacío o es demasiado largo. */
    static @Nullable String texto(@Nullable String valor, int longitudMaxima) {
        if (valor == null) {
            return null;
        }
        String limpio = CONTROL.matcher(valor).replaceAll(" ").replaceAll("\\s+", " ").trim();
        if (limpio.isEmpty() || limpio.length() > longitudMaxima) {
            return null;
        }
        return limpio;
    }

    /** {@code "38,985972"} → 38.985972. Null si no es un número. */
    static @Nullable Double coordenada(@Nullable String valor) {
        if (valor == null || !NUMERO.matcher(valor.trim()).matches()) {
            return null;
        }
        return Double.valueOf(valor.trim().replace(',', '.'));
    }

    /** {@code "1,559"} → 1.559 €/l. Null si está vacío, no es un número o no está entre 0 y 10. */
    static @Nullable BigDecimal precio(@Nullable String valor) {
        if (valor == null || !NUMERO.matcher(valor.trim()).matches()) {
            return null;
        }
        BigDecimal precio = new BigDecimal(valor.trim().replace(',', '.'));
        if (precio.signum() <= 0 || precio.compareTo(PRECIO_MAXIMO) >= 0 || precio.scale() > 3) {
            return null;
        }
        return precio;
    }

    /** {@code "12/12/2026 08:30:00"} → 2026-12-12. Null si no tiene ese formato. */
    static @Nullable LocalDate fecha(@Nullable String valor) {
        if (valor == null || valor.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(valor.substring(0, 10), FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** ¿Está el punto en España (península, Baleares, Canarias, Ceuta o Melilla)? */
    static boolean enEspana(double lat, double lon) {
        boolean peninsulaYBaleares = lat >= 35.0 && lat <= 44.0 && lon >= -9.5 && lon <= 4.5;
        boolean canarias = lat >= 27.5 && lat <= 29.5 && lon >= -18.5 && lon <= -13.3;
        return peninsulaYBaleares || canarias;
    }
}
