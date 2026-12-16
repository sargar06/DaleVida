package es.dalevida.base.o2viewmodel;

import es.dalevida.base.o3service.ConexionService;
import javafx.concurrent.Task;

/**
 * ViewModel de la pantalla de carga.
 *
 * Prepara una tarea (Task) que comprueba la conexión con la base de datos
 * en segundo plano, para que la ventana no se quede congelada mientras.
 */
public class SplashViewModel {

    private final ConexionService conexionService = new ConexionService();

    /**
     * @return tarea que, al ejecutarse, comprueba la conexión. Si falla, la tarea
     *         termina en "failed" y su excepción dice por qué.
     */
    public Task<Void> inicializarAplicacion() {
        return new Task<>() {
            @Override
            protected Void call() throws Exception {
                // updateMessage/updateProgress: el Label y la barra de la vista están enlazados (bind) a esto
                updateMessage("Conectando con la base de datos...");
                updateProgress(1, 3);

                conexionService.comprobarConexion();

                updateMessage("Preparando la aplicación...");
                updateProgress(2, 3);

                updateMessage("Listo");
                updateProgress(3, 3);
                return null;
            }
        };
    }
}
