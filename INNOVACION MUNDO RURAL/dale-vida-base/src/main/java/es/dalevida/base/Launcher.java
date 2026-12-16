package es.dalevida.base;

/**
 * Clase lanzadora de la aplicación (igual que en el proyecto de clase).
 *
 * No hereda de javafx.application.Application: así se puede arrancar
 * con "java" normal y con NetBeans sin configurar módulos de JavaFX.
 * Su única tarea es llamar a App.main().
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
