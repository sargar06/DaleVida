package es.dalevida.base;

import es.dalevida.base.o1controller.utilidades.OperacionesFXML;
import java.io.IOException;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Clase principal de JavaFX.
 *
 * JavaFX llama a start() al arrancar. Lo primero que se enseña es la
 * pantalla de carga (splash), que comprueba la conexión con la base de datos.
 *
 * No hace falta cerrar nada en stop(): cada consulta abre y cierra su propia
 * conexión (ver ConexionBD).
 */
public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        new OperacionesFXML().loadScene(stage, "splash", null, null);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
