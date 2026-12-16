package es.dalevida.base.o1controller.utilidades;

import es.dalevida.base.App;
import java.io.IOException;
import java.net.URL;
import java.util.function.Consumer;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Cargar ventanas (.fxml) y cambiar la vista del centro de la ventana principal.
 * Igual que OperacionesFXML del proyecto de clase.
 *
 * Los .fxml y la hoja de estilos están en src/main/resources/es/dalevida/base/
 */
public class OperacionesFXML {

    private static final String CARPETA = "/es/dalevida/base/";
    private static final String HOJA_ESTILOS = "estilos.css";

    /**
     * Carga un .fxml en una ventana (Stage) y la enseña.
     *
     * @param ancho null = el tamaño que diga el propio .fxml
     * @param alto  null = el tamaño que diga el propio .fxml
     */
    public Scene loadScene(Stage stage, String nombreFXML, Double ancho, Double alto) throws IOException {
        Parent raiz = new FXMLLoader(recurso(nombreFXML + ".fxml")).load();
        Scene scene = (ancho == null || alto == null) ? new Scene(raiz) : new Scene(raiz, ancho, alto);
        scene.getStylesheets().add(recurso(HOJA_ESTILOS).toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Dale Vida");
        stage.show();
        return scene;
    }

    /**
     * Carga un .fxml dentro del contenedor del centro de la ventana principal.
     *
     * @param configurarControlador qué hacer con el controlador recién creado
     *        (por ejemplo, pasarle el lugar que se va a modificar)
     */
    public <T> void loadView(StackPane contenedor, String nombreFXML, Consumer<T> configurarControlador) {
        try {
            FXMLLoader loader = new FXMLLoader(recurso(nombreFXML + ".fxml"));
            Parent vista = loader.load();          // crea la vista Y su controlador
            T controlador = loader.getController();
            configurarControlador.accept(controlador);
            contenedor.getChildren().setAll(vista);
        } catch (IOException ex) {
            Dialogos.error("Error", "No se pudo abrir la pantalla " + nombreFXML, ex);
        }
    }

    private URL recurso(String nombre) throws IOException {
        URL url = App.class.getResource(CARPETA + nombre);
        if (url == null) {
            throw new IOException("No existe el recurso " + CARPETA + nombre);
        }
        return url;
    }
}
