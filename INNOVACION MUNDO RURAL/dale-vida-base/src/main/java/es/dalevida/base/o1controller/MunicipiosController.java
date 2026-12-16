package es.dalevida.base.o1controller;

import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o1controller.utilidades.Dialogos;
import es.dalevida.base.o1controller.utilidades.Formatos;
import es.dalevida.base.o1controller.utilidades.Tareas;
import es.dalevida.base.o2viewmodel.MunicipiosViewModel;
import es.dalevida.base.o3service.MunicipiosService;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controlador de la pantalla de municipios (municipios.fxml): tabla + alta + borrar.
 */
public class MunicipiosController implements Initializable {

    @FXML private TableView<MunicipioDTO> tabla;
    @FXML private TableColumn<MunicipioDTO, String> colCodigo;
    @FXML private TableColumn<MunicipioDTO, String> colNombre;
    @FXML private TableColumn<MunicipioDTO, String> colProvincia;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombre;
    @FXML private TextField txtProvincia;
    @FXML private Button btnAnadir;
    @FXML private Button btnEliminar;

    private MunicipiosViewModel viewModel;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        viewModel = new MunicipiosViewModel(new MunicipiosService());

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigoIne()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nombre()));
        colProvincia.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().provincia()));
        tabla.setItems(viewModel.getMunicipios());
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Todavía no hay municipios."));

        Formatos.soloSi(txtCodigo, "[0-9]{0,5}");
        Formatos.longitudMaxima(txtNombre, 100);
        Formatos.longitudMaxima(txtProvincia, 50);
        txtCodigo.textProperty().bindBidirectional(viewModel.codigoIneProperty());
        txtNombre.textProperty().bindBidirectional(viewModel.nombreProperty());
        txtProvincia.textProperty().bindBidirectional(viewModel.provinciaProperty());

        btnAnadir.disableProperty().bind(
                txtCodigo.textProperty().length().lessThan(5)
                        .or(txtNombre.textProperty().isEmpty())
                        .or(txtProvincia.textProperty().isEmpty()));
        btnEliminar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());

        cargar();
    }

    private void cargar() {
        Task<List<MunicipioDTO>> task = viewModel.cargarAsync();
        task.setOnFailed(e ->
                Dialogos.error("Error", "No se pudieron cargar los municipios", task.getException()));
        Tareas.ejecutar(task);
    }

    @FXML
    private void anadir() {
        try {
            viewModel.crear();
            cargar();   // se recarga para que salga en su sitio (ordenado por nombre)
        } catch (Exception ex) {
            Dialogos.error("No se ha guardado", "Revisa los datos", ex);
        }
    }

    @FXML
    private void eliminar() {
        MunicipioDTO seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null
                || !Dialogos.confirmar("Eliminar", "¿Seguro que quieres borrar " + seleccionado.nombre() + "?")) {
            return;
        }
        try {
            viewModel.eliminar(seleccionado);
        } catch (Exception ex) {
            Dialogos.error("Error al eliminar", "No se pudo borrar el municipio", ex);
        }
    }
}
