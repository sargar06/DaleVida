package es.dalevida.base.o3service;

import es.dalevida.base.o0dto.MunicipioDTO;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Busca un municipio por su NOMBRE escrito "a la manera" de otro fichero.
 *
 * El problema: cada fuente escribe los nombres a su modo.
 *   CSV de la Junta:   "ACEBRÓN, EL"        "CHINCHILLA DE MONTE-ARAGÓN"
 *   Nuestra tabla:     "El Acebrón"         "Chinchilla de Montearagón"
 *
 * La solución: pasar los dos a una forma "simple" y comparar esa:
 *   "ACEBRÓN, EL"  ->  "el acebron"  <-  "El Acebrón"
 *
 * Además se busca siempre DENTRO de la provincia (hay nombres repetidos
 * en provincias distintas, por ejemplo "Villanueva de la Fuente").
 */
public class NombresMunicipio {

    private static final Set<String> ARTICULOS = Set.of("el", "la", "los", "las");

    /** Código INE de provincia (los 2 primeros números del municipio) según el nombre de la provincia. */
    private static final Map<String, String> PROVINCIAS = Map.ofEntries(
            Map.entry("albacete", "02"),
            Map.entry("ciudad real", "13"),
            Map.entry("cuenca", "16"),
            Map.entry("guadalajara", "19"),
            Map.entry("toledo", "45"),
            Map.entry("leon", "24"),
            Map.entry("palencia", "34"),
            Map.entry("valladolid", "47"),
            Map.entry("zamora", "49"));

    /**
     * Nombres que no se parecen lo bastante y hay que decir a mano.
     * Clave: "provincia|nombre simple del fichero" -> nombre simple en nuestra tabla.
     * Si al importar sale "municipio no encontrado", se añade aquí.
     */
    private static final Map<String, String> ALIAS = Map.of(
            "13|alcoba", "alcoba de los montes");

    private final Map<String, MunicipioDTO> porNombre = new HashMap<>();
    private final Map<String, MunicipioDTO> sinArticulo = new HashMap<>();
    private final Set<String> dudosos = new HashSet<>();

    /** Prepara la búsqueda con los municipios que hay en la base de datos. */
    public NombresMunicipio(List<MunicipioDTO> municipios) {
        for (MunicipioDTO m : municipios) {
            String provincia = m.codigoIne().substring(0, 2);
            String nombre = simplificar(m.nombre());
            porNombre.put(provincia + "|" + nombre, m);

            // Segunda forma: sin "el/la/los/las" delante ("La Calzada de Oropesa" -> "calzada de oropesa")
            String clave = provincia + "|" + quitarArticulo(nombre);
            if (sinArticulo.containsKey(clave)) {
                dudosos.add(clave);      // dos municipios quedan igual: esa forma no vale
            }
            sinArticulo.put(clave, m);
        }
    }

    /**
     * @param nombreProvincia como venga en el fichero ("CIUDAD REAL")
     * @param nombreMunicipio como venga en el fichero ("ACEBRÓN, EL")
     * @return el municipio, o null si no se encuentra
     */
    public MunicipioDTO buscar(String nombreProvincia, String nombreMunicipio) {
        if (nombreProvincia == null || nombreMunicipio == null) {
            return null;
        }
        String provincia = PROVINCIAS.get(simplificar(nombreProvincia));
        if (provincia == null) {
            return null;
        }
        String nombre = simplificar(nombreMunicipio);

        MunicipioDTO m = porNombre.get(provincia + "|" + nombre);
        if (m == null && ALIAS.containsKey(provincia + "|" + nombre)) {
            m = porNombre.get(provincia + "|" + ALIAS.get(provincia + "|" + nombre));
        }
        if (m == null) {
            String clave = provincia + "|" + quitarArticulo(nombre);
            if (!dudosos.contains(clave)) {
                m = sinArticulo.get(clave);
            }
        }
        return m;
    }

    /**
     * Forma simple de un nombre: artículo delante, sin tildes, en minúsculas,
     * sin guiones y con un solo espacio entre palabras.
     *   "ACEBRÓN, EL" -> "el acebron"     "MONTE-ARAGÓN" -> "montearagon"
     */
    public static String simplificar(String texto) {
        String s = texto.strip();

        // "ACEBRÓN, EL" -> "EL ACEBRÓN"
        int coma = s.lastIndexOf(',');
        if (coma > 0) {
            String final_ = s.substring(coma + 1).strip();
            if (ARTICULOS.contains(final_.toLowerCase(Locale.ROOT))) {
                s = final_ + " " + s.substring(0, coma).strip();
            }
        }

        // Quitar tildes: "Ó" se separa en "O" + "´" y luego se borra la "´"
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = s.toLowerCase(Locale.ROOT).replace("-", "");
        return s.replaceAll("[^a-z0-9]+", " ").strip();
    }

    private static String quitarArticulo(String nombreSimple) {
        int espacio = nombreSimple.indexOf(' ');
        if (espacio > 0 && ARTICULOS.contains(nombreSimple.substring(0, espacio))) {
            return nombreSimple.substring(espacio + 1);
        }
        return nombreSimple;
    }
}
