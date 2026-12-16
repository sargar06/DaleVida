package es.dalevida.base.o1controller;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o1controller.utilidades.Dialogos;
import es.dalevida.base.o1controller.utilidades.Formatos;
import es.dalevida.base.o1controller.utilidades.Tareas;
import es.dalevida.base.o2viewmodel.ListadoLugaresViewModel;
import es.dalevida.base.o3service.LugaresService;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controlador del listado de lugares (lugares-listado.fxml).
 *
 * Configura la tabla, enlaza el buscador con el ViewModel y responde a los
 * botones. No tiene SQL ni reglas: eso está en las capas de abajo.
 */
public class ListadoLugaresController implements Initializable {

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<Categoria> cmbCategoria;
    @FXML private TableView<LugarDTO> tabla;
    @FXML private TableColumn<LugarDTO, String> colNombre;
    @FXML private TableColumn<LugarDTO, String> colCategoria;
    @FXML private TableColumn<LugarDTO, String> colMunicipio;
    @FXML private TableColumn<LugarDTO, String> colTelefono;
    @FXML private TableColumn<LugarDTO, String> colHorario;
    @FXML private Label lblTotal;
    @FXML private Button btnModificar;
    @FXML private Button btnEliminar;

    private ListadoLugaresViewModel viewModel;
    private PrincipalController principal;

    public void setPrincipal(PrincipalController principal) {
        this.principal = principal;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        viewModel = new ListadoLugaresViewModel(new LugaresService());

        // Buscador y filtro enlazados con el ViewModel (en los dos sentidos)
        Formatos.longitudMaxima(txtBuscar, LugaresService.BUSQUEDA_MAXIMO);
        txtBuscar.textProperty().bindBidirectional(viewModel.textoBusquedaProperty());
        cmbCategoria.setItems(viewModel.getCategorias());
        cmbCategoria.valueProperty().bindBidirectional(viewModel.categoriaFiltroProperty());
        // Para que vuelva a salir "Todas las categorías" al quitar el filtro (si no, JavaFX deja la caja en blanco)
        cmbCategoria.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Categoria categoria, boolean vacia) {
                super.updateItem(categoria, vacia);
                setText(vacia || categoria == null ? cmbCategoria.getPromptText() : categoria.toString());
            }
        });

        // Qué enseña cada columna: se saca del LugarDTO de cada fila
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nombre()));
        colCategoria.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().categoria().getEtiqueta()));
        colMunicipio.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().municipio().toString()));
        colTelefono.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().telefono()));
        colHorario.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().horario()));

        tabla.setItems(viewModel.getLugares());
        // Las columnas se reparten el ancho de la tabla (sin barra de desplazamiento horizontal)
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        // El contador de abajo se recalcula solo cada vez que cambia la lista
        lblTotal.textProperty().bind(Bindings.createStringBinding(
                () -> textoTotal(viewModel.getLugares().size()), viewModel.getLugares()));
        tabla.setPlaceholder(new Label("No hay lugares que coincidan con la búsqueda."));

        // Doble clic en una fila = modificar
        tabla.setRowFactory(t -> {
            TableRow<LugarDTO> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) {
                    modificar();
                }
            });
            return fila;
        });

        // Modificar y Eliminar solo se pueden pulsar con una fila seleccionada
        btnModificar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());
        btnEliminar.disableProperty().bind(tabla.getSelectionModel().selectedItemProperty().isNull());

        buscar();
    }

    /** Botón Buscar o Enter en el buscador. */
    @FXML
    private void buscar() {
        // Cuando termina bien, el ViewModel rellena la lista él solo (y la tabla se actualiza).
        // Aquí solo hace falta decir qué hacer si falla.
        Task<List<LugarDTO>> task = viewModel.buscarAsync();
        task.setOnFailed(e ->
                Dialogos.error("Error", "No se pudieron cargar los lugares", task.getException()));
        Tareas.ejecutar(task);
    }

    @FXML
    private void quitarFiltros() {
        viewModel.quitarFiltros();
        buscar();
    }

    @FXML
    private void nuevo() {
        principal.mostrarNuevoLugar();
    }

    @FXML
    private void modificar() {
        LugarDTO seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado != null) {
            principal.mostrarModificarLugar(seleccionado);
        }
    }

    @FXML
    private void eliminar() {
        LugarDTO seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null
                || !Dialogos.confirmar("Eliminar", "¿Seguro que quieres borrar \"" + seleccionado.nombre() + "\"?")) {
            return;
        }
        try {
            viewModel.eliminar(seleccionado);
        } catch (Exception ex) {
            Dialogos.error("Error al eliminar", "No se pudo borrar el lugar", ex);
        }
    }

    private static String textoTotal(int total) {
        if (total >= LugaresService.MAXIMO_RESULTADOS) {
            return "Se enseñan los " + total + " primeros. Afina la búsqueda.";
        }
        return total == 1 ? "1 lugar" : total + " lugares";
    }
}
