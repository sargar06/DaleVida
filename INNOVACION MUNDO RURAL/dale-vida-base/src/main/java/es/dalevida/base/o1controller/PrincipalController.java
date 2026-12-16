package es.dalevida.base.o1controller;

import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o1controller.utilidades.OperacionesFXML;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.layout.StackPane;

/**
 * Controlador de la ventana principal (principal.fxml): menú a la izquierda
 * y, en el centro, la pantalla que toque (listado, formulario, municipios).
 *
 * Las demás pantallas reciben este controlador para poder pedirle que cambie
 * la vista (por ejemplo, el listado abre el formulario al pulsar Modificar).
 */
public class PrincipalController implements Initializable {

    @FXML
    private StackPane contenedor;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        mostrarListado();
    }

    @FXML
    public void mostrarListado() {
        this.<ListadoLugaresController>cargarVista("lugares-listado", c -> c.setPrincipal(this));
    }

    @FXML
    public void mostrarNuevoLugar() {
        this.<FormularioLugarController>cargarVista("lugares-formulario", c -> c.setPrincipal(this));
    }

    /** Abre el formulario con los datos de un lugar, para modificarlo. */
    public void mostrarModificarLugar(LugarDTO lugar) {
        this.<FormularioLugarController>cargarVista("lugares-formulario", c -> {
            c.setPrincipal(this);
            c.cargarLugar(lugar);
        });
    }

    @FXML
    public void mostrarMunicipios() {
        this.<MunicipiosController>cargarVista("municipios", c -> { });
    }

    private <T> void cargarVista(String fichero, Consumer<T> configurar) {
        new OperacionesFXML().loadView(contenedor, fichero, configurar);
    }
}
