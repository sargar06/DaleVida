package es.dalevida.api.o3service.importacion;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deja un nombre de municipio «comparable»: sin tildes, en minúsculas y con el artículo delante.
 *
 * <pre>
 *   "Bañeza (La)"  →  "la baneza"
 *   "Coruña, A"    →  "a coruna"
 *   "La Bañeza"    →  "la baneza"
 * </pre>
 *
 * Sirve para encontrar el código INE de un municipio a partir del nombre que manda una
 * fuente externa, que no siempre lo escribe igual que nosotros.
 */
public final class NormalizadorNombres {

    private static final Pattern ARTICULO_ENTRE_PARENTESIS = Pattern.compile("^(.+?)\\s*\\(([^)]+)\\)$");
    private static final Pattern ARTICULO_TRAS_COMA = Pattern.compile("^(.+?),\\s*([^,]{1,4})$");

    private NormalizadorNombres() {
    }

    public static String normalizar(String nombre) {
        String texto = nombre.trim();
        texto = moverArticulo(ARTICULO_ENTRE_PARENTESIS.matcher(texto), texto);
        texto = moverArticulo(ARTICULO_TRAS_COMA.matcher(texto), texto);
        texto = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return texto.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private static String moverArticulo(Matcher m, String texto) {
        return m.matches() ? m.group(2) + " " + m.group(1) : texto;
    }
}
