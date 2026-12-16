package es.dalevida.base.o1controller;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o1controller.utilidades.Dialogos;
import es.dalevida.base.o1controller.utilidades.Formatos;
import es.dalevida.base.o1controller.utilidades.Tareas;
import es.dalevida.base.o2viewmodel.FormularioLugarViewModel;
import es.dalevida.base.o3service.LugaresService;
import es.dalevida.base.o3service.MunicipiosService;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * Controlador del formulario de lugar (lugares-formulario.fxml).
 * Sirve para dar de alta (por defecto) y para modificar (cargarLugar).
 */
public class FormularioLugarController implements Initializable {

    @FXML private Label lblTitulo;
    @FXML private TextField txtNombre;
    @FXML private ComboBox<Categoria> cmbCategoria;
    @FXML private ComboBox<MunicipioDTO> cmbMunicipio;
    @FXML private TextField txtDireccion;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtHorario;
    @FXML private TextField txtLatitud;
    @FXML private TextField txtLongitud;
    @FXML private Button btnGuardar;

    private FormularioLugarViewModel viewModel;
    private PrincipalController principal;

    public void setPrincipal(PrincipalController principal) {
        this.principal = principal;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        viewModel = new FormularioLugarViewModel(new LugaresService(), new MunicipiosService());

        // Primera barrera: no dejar escribir cosas imposibles
        Formatos.longitudMaxima(txtNombre, LugaresService.NOMBRE_MAXIMO);
        Formatos.longitudMaxima(txtDireccion, LugaresService.DIRECCION_MAXIMO);
        Formatos.longitudMaxima(txtHorario, LugaresService.HORARIO_MAXIMO);
        Formatos.soloSi(txtTelefono, "[0-9 +]{0,20}");
        Formatos.soloSi(txtLatitud, "-?[0-9]{0,2}([.,][0-9]{0,6})?");
        Formatos.soloSi(txtLongitud, "-?[0-9]{0,2}([.,][0-9]{0,6})?");

        // Binding en los dos sentidos: pantalla <--> ViewModel
        txtNombre.textProperty().bindBidirectional(viewModel.nombreProperty());
        cmbCategoria.setItems(viewModel.getCategorias());
        cmbCategoria.valueProperty().bindBidirectional(viewModel.categoriaProperty());
        cmbMunicipio.setItems(viewModel.getMunicipios());
        cmbMunicipio.valueProperty().bindBidirectional(viewModel.municipioProperty());
        txtDireccion.textProperty().bindBidirectional(viewModel.direccionProperty());
        txtTelefono.textProperty().bindBidirectional(viewModel.telefonoProperty());
        txtHorario.textProperty().bindBidirectional(viewModel.horarioProperty());
        txtLatitud.textProperty().bindBidirectional(viewModel.latitudProperty());
        txtLongitud.textProperty().bindBidirectional(viewModel.longitudProperty());

        // Guardar solo se puede pulsar con lo obligatorio relleno
        btnGuardar.disableProperty().bind(
                txtNombre.textProperty().isEmpty()
                        .or(cmbCategoria.valueProperty().isNull())
                        .or(cmbMunicipio.valueProperty().isNull()));

        cargarMunicipios();
    }

    /** Modo modificar: rellena el formulario con el lugar elegido en el listado. */
    public void cargarLugar(LugarDTO lugar) {
        viewModel.cargarDatos(lugar);
        lblTitulo.setText("Modificar lugar");
    }

    private void cargarMunicipios() {
        Task<List<MunicipioDTO>> task = viewModel.cargarMunicipiosAsync();
        task.setOnFailed(e ->
                Dialogos.error("Error", "No se pudieron cargar los municipios", task.getException()));
        Tareas.ejecutar(task);
    }

    @FXML
    private void guardar() {
        boolean eraModificacion = viewModel.esModificacion();
        try {
            LugarDTO guardado = viewModel.guardar();
            Dialogos.informacion("Guardado", null, "Se ha guardado \"" + guardado.nombre() + "\".");
            if (eraModificacion) {
                principal.mostrarListado();
            } else {
                txtNombre.requestFocus();   // listo para dar de alta otro
            }
        } catch (Exception ex) {
            Dialogos.error("No se ha guardado", "Revisa los datos", ex);
        }
    }

    @FXML
    private void volver() {
        principal.mostrarListado();
    }
}
