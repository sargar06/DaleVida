package es.dalevida.base.o1controller;

import es.dalevida.base.o1controller.utilidades.Dialogos;
import es.dalevida.base.o1controller.utilidades.OperacionesFXML;
import es.dalevida.base.o1controller.utilidades.Tareas;
import es.dalevida.base.o2viewmodel.SplashViewModel;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.stage.Stage;

/**
 * Controlador de la pantalla de carga (splash.fxml).
 *
 * Comprueba la conexión con la base de datos. Si va bien, abre la ventana
 * principal; si no, explica el problema y cierra la aplicación.
 */
public class SplashController implements Initializable {

    @FXML
    private Label lblEstado;

    @FXML
    private ProgressBar progressBar;

    private final SplashViewModel viewModel = new SplashViewModel();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        Task<Void> task = viewModel.inicializarAplicacion();

        // El texto y la barra siguen solos a la tarea (binding)
        lblEstado.textProperty().bind(task.messageProperty());
        progressBar.progressProperty().bind(task.progressProperty());

        task.setOnSucceeded(e -> abrirVentanaPrincipal());
        task.setOnFailed(e -> {
            Dialogos.error("Sin conexión", "No se puede conectar con la base de datos", task.getException());
            Platform.exit();
        });

        Tareas.ejecutar(task);
    }

    private void abrirVentanaPrincipal() {
        try {
            Stage splash = (Stage) progressBar.getScene().getWindow();
            new OperacionesFXML().loadScene(new Stage(), "principal", 1100.0, 680.0);
            splash.close();
        } catch (IOException ex) {
            Dialogos.error("Error", "No se pudo abrir la ventana principal", ex);
            Platform.exit();
        }
    }
}
