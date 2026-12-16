package es.dalevida.base.o4repository.fichero;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lee un fichero CSV (streams de caracteres, como en el tema 1).
 *
 * Devuelve una fila por línea, como un Map "nombre de columna -> valor",
 * usando la primera línea como cabecera. Así el que lo usa escribe
 * fila.get("Municipio") en vez de acordarse de que es la columna 7.
 *
 * Entiende lo básico del formato CSV:
 *   - el separador se elige (la Junta usa ';'),
 *   - un valor entre comillas puede llevar el separador dentro: "Calle Mayor; 3",
 *   - dos comillas seguidas dentro de comillas son una comilla: "La ""Casa""",
 *   - unas comillas en mitad de un valor sin comillas son texto: CASA "EL MOLINO".
 */
public final class LectorCSV {

    /** No se leen ficheros de más de 50 MB (seguridad: que un fichero raro no llene la memoria). */
    public static final long TAMANO_MAXIMO = 50L * 1024 * 1024;

    private LectorCSV() {
    }

    /**
     * @param fichero   ruta del CSV
     * @param juegoCaracteres la codificación del fichero (la Junta usa ISO-8859-1, "latin1")
     * @param separador el carácter que separa columnas
     * @return las filas (sin la cabecera). Las líneas vacías se saltan.
     */
    public static List<Map<String, String>> leer(Path fichero, Charset juegoCaracteres, char separador)
            throws IOException {
        if (Files.size(fichero) > TAMANO_MAXIMO) {
            throw new IOException("El fichero es demasiado grande (más de 50 MB): " + fichero);
        }
        List<List<String>> lineas;
        try (BufferedReader lector = Files.newBufferedReader(fichero, juegoCaracteres)) {
            lineas = partir(lector, separador);
        }
        if (lineas.isEmpty()) {
            throw new IOException("El fichero está vacío: " + fichero);
        }

        // Primera línea = nombres de las columnas
        List<String> cabecera = new ArrayList<>();
        for (String columna : lineas.get(0)) {
            cabecera.add(columna.replace("﻿", "").strip());   // ﻿: marca invisible que ponen algunos programas
        }

        List<Map<String, String>> filas = new ArrayList<>();
        for (List<String> valores : lineas.subList(1, lineas.size())) {
            Map<String, String> fila = new LinkedHashMap<>();
            for (int i = 0; i < cabecera.size(); i++) {
                fila.put(cabecera.get(i), i < valores.size() ? valores.get(i) : "");
            }
            filas.add(fila);
        }
        return filas;
    }

    /**
     * Lee carácter a carácter y va separando valores y líneas.
     * Es un pequeño "autómata": dentroDeComillas dice si el separador cuenta o no.
     */
    private static List<List<String>> partir(BufferedReader lector, char separador) throws IOException {
        List<List<String>> lineas = new ArrayList<>();
        List<String> actual = new ArrayList<>();
        StringBuilder valor = new StringBuilder();
        boolean dentroDeComillas = false;
        int c;
        while ((c = lector.read()) != -1) {
            char ch = (char) c;
            if (dentroDeComillas) {
                if (ch == '"') {
                    lector.mark(1);
                    int siguiente = lector.read();
                    if (siguiente == '"') {
                        valor.append('"');            // "" dentro de comillas = una comilla
                    } else {
                        dentroDeComillas = false;     // se cierran las comillas
                        if (siguiente != -1) {
                            lector.reset();
                        }
                    }
                } else {
                    valor.append(ch);
                }
            } else if (ch == '"' && valor.isEmpty()) {
                dentroDeComillas = true;              // comillas al principio de un valor
                                                      // (en mitad, como en CASA "EL MOLINO", son texto normal)
            } else if (ch == separador) {
                actual.add(valor.toString());
                valor.setLength(0);
            } else if (ch == '\n') {
                terminarLinea(lineas, actual, valor);
                actual = new ArrayList<>();
            } else if (ch != '\r') {                  // \r\n = fin de línea de Windows
                valor.append(ch);
            }
        }
        terminarLinea(lineas, actual, valor);
        return lineas;
    }

    private static void terminarLinea(List<List<String>> lineas, List<String> actual, StringBuilder valor) {
        actual.add(valor.toString());
        valor.setLength(0);
        boolean vacia = actual.size() == 1 && actual.get(0).isBlank();
        if (!vacia) {
            lineas.add(actual);
        }
    }
}
