package es.dalevida.base.o2viewmodel;

import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o3service.MunicipiosService;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;

/**
 * ViewModel de la pantalla de municipios: lista + pequeño formulario de alta.
 */
public class MunicipiosViewModel {

    private final MunicipiosService municipiosService;

    private final ObservableList<MunicipioDTO> municipios = FXCollections.observableArrayList();

    private final StringProperty codigoIne = new SimpleStringProperty("");
    private final StringProperty nombre = new SimpleStringProperty("");
    private final StringProperty provincia = new SimpleStringProperty("");

    public MunicipiosViewModel(MunicipiosService municipiosService) {
        this.municipiosService = municipiosService;
    }

    /** Tarea que carga los municipios en segundo plano. */
    public Task<List<MunicipioDTO>> cargarAsync() {
        Task<List<MunicipioDTO>> task = new Task<>() {
            @Override
            protected List<MunicipioDTO> call() throws Exception {
                return municipiosService.listar();
            }
        };
        task.setOnSucceeded(e -> municipios.setAll(task.getValue()));
        return task;
    }

    /** Da de alta el municipio del formulario y limpia el formulario. */
    public void crear() throws Exception {
        MunicipioDTO dto = new MunicipioDTO(codigoIne.get(), nombre.get(), provincia.get());
        municipiosService.crear(dto);
        codigoIne.set("");
        nombre.set("");
        provincia.set("");
    }

    /** Borra el municipio y, si va bien, lo quita de la lista. */
    public void eliminar(MunicipioDTO municipio) throws Exception {
        municipiosService.eliminar(municipio);
        municipios.remove(municipio);
    }

    public ObservableList<MunicipioDTO> getMunicipios() { return municipios; }
    public StringProperty codigoIneProperty() { return codigoIne; }
    public StringProperty nombreProperty() { return nombre; }
    public StringProperty provinciaProperty() { return provincia; }
}
