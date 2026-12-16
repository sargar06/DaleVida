package es.dalevida.base.importacion;

import es.dalevida.base.o3service.DatosNoValidosException;
import es.dalevida.base.o3service.ImportacionAlojamientosService;
import es.dalevida.base.o3service.ImportacionAlojamientosService.Resultado;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * HERRAMIENTA INTERNA (no es parte de la aplicación).
 *
 * Carga en la base de datos los alojamientos rurales de Castilla-La Mancha
 * desde el CSV de datos abiertos de la Junta.
 *
 * Cómo se usa (ver datos/LEEME.md):
 *   1. Descargar el CSV y guardarlo como  datos/Alojamientos Rurales.csv
 *   2. En NetBeans: clic derecho sobre este archivo -> Run File.
 *
 * Se puede ejecutar tantas veces como se quiera: no duplica, actualiza.
 */
public class ImportarAlojamientosRurales {

    private static final Path FICHERO_POR_DEFECTO = Path.of("datos", "Alojamientos Rurales.csv");

    public static void main(String[] args) {
        Path fichero = args.length > 0 ? Path.of(args[0]) : FICHERO_POR_DEFECTO;
        if (!Files.isRegularFile(fichero)) {
            System.err.println("No encuentro el fichero " + fichero.toAbsolutePath());
            System.err.println("Descárgalo como explica datos/LEEME.md");
            System.exit(1);
        }

        System.out.println("Importando " + fichero.toAbsolutePath() + " ...");
        try {
            Resultado r = new ImportacionAlojamientosService().importar(fichero);
            imprimir(r);
            System.exit(r.guardado() ? 0 : 2);
        } catch (IOException ex) {
            System.err.println("No se pudo leer el fichero: " + ex.getMessage());
        } catch (DatosNoValidosException ex) {
            System.err.println(ex.getMessage());
        } catch (SQLException ex) {
            System.err.println("Error de base de datos (no se ha guardado nada): " + ex.getMessage());
        }
        System.exit(1);
    }

    private static void imprimir(Resultado r) {
        System.out.println();
        System.out.println("Filas leídas:        " + r.leidas());
        System.out.println("Nuevas:              " + r.insertadas());
        System.out.println("Actualizadas:        " + r.actualizadas());
        System.out.println("Sin cambios:         " + r.sinCambios());
        System.out.println("Descartadas:         " + r.totalDescartadas());
        r.descartadas().forEach((motivo, n) -> System.out.println("   - " + motivo + ": " + n));
        if (r.telefonosQuitados() > 0) {
            System.out.println("Guardadas sin teléfono (el suyo no era válido): " + r.telefonosQuitados());
        }
        System.out.println();
        if (r.guardado()) {
            System.out.println("Hecho.");
        } else {
            System.out.println("NO SE HA GUARDADO NADA: se descartaron demasiadas filas (más del "
                    + Math.round(ImportacionAlojamientosService.MAXIMO_DESCARTADAS * 100) + " %).");
            System.out.println("¿Faltan los municipios? Ejecuta antes sql/04_municipios_clm.sql.");
        }
    }
}
