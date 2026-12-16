package es.dalevida.base.o1controller.utilidades;

import javafx.concurrent.Task;

/**
 * Lanza una Task en un hilo aparte, para que la ventana no se congele
 * mientras se habla con la base de datos.
 */
public final class Tareas {

    private Tareas() {
    }

    public static void ejecutar(Task<?> task) {
        Thread hilo = new Thread(task);
        // daemon: si se cierra la aplicación, este hilo no la mantiene viva
        hilo.setDaemon(true);
        hilo.start();
    }
}
