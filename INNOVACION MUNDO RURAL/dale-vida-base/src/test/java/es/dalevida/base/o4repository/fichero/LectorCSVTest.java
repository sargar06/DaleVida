package es.dalevida.base.o4repository.fichero;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests del lector de CSV. Crean ficheros pequeños en una carpeta temporal
 * (@TempDir: JUnit la crea y la borra sola).
 */
class LectorCSVTest {

    @TempDir
    Path carpeta;

    private List<Map<String, String>> leer(String contenido) throws IOException {
        Path f = carpeta.resolve("prueba.csv");
        Files.writeString(f, contenido, StandardCharsets.UTF_8);
        return LectorCSV.leer(f, StandardCharsets.UTF_8, ';');
    }

    @Test
    void lee_filas_por_nombre_de_columna() throws Exception {
        List<Map<String, String>> filas = leer("Nombre;Pueblo\r\nCasa Uno;Astorga\r\nCasa Dos;León\r\n");

        assertEquals(2, filas.size());
        assertEquals("Casa Uno", filas.get(0).get("Nombre"));
        assertEquals("León", filas.get(1).get("Pueblo"));
    }

    @Test
    void entiende_las_comillas() throws Exception {
        List<Map<String, String>> filas = leer(
                "Nombre;Direccion\n"
                + "\"La \"\"Casa\"\"\";\"Calle Mayor; 3\"\n"
                + "CASA \"EL MOLINO\";-\n");

        assertEquals("La \"Casa\"", filas.get(0).get("Nombre"), "\"\" dentro de comillas es una comilla");
        assertEquals("Calle Mayor; 3", filas.get(0).get("Direccion"), "el ; entre comillas no separa");
        assertEquals("CASA \"EL MOLINO\"", filas.get(1).get("Nombre"), "comillas en mitad = texto");
    }

    @Test
    void salta_lineas_vacias_quita_la_marca_bom_y_rellena_columnas_que_faltan() throws Exception {
        List<Map<String, String>> filas = leer("﻿Nombre;Pueblo;Telefono\n\nCasa Uno;Astorga\n\n");

        assertEquals(1, filas.size());
        assertEquals("Casa Uno", filas.get(0).get("Nombre"), "la cabecera no lleva la marca invisible");
        assertEquals("", filas.get(0).get("Telefono"));
    }

    @Test
    void lee_el_fichero_de_muestra_en_latin1() throws Exception {
        Path muestra = Path.of(getClass().getResource("/es/dalevida/base/alojamientos-muestra.csv").toURI());
        List<Map<String, String>> filas = LectorCSV.leer(muestra, StandardCharsets.ISO_8859_1, ';');

        assertEquals(7, filas.size());
        assertEquals("ACEBRÓN, EL", filas.get(0).get("Municipio"), "las tildes se leen bien");
        assertEquals("CAMINO DEL RÍO; S/N", filas.get(1).get("Dirección Establecimiento"));
    }

    @Test
    void un_fichero_vacio_da_error() {
        assertThrows(IOException.class, () -> leer(""));
    }
}
