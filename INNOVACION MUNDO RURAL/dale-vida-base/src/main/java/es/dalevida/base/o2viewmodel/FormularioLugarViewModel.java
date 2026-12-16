package es.dalevida.base.o2viewmodel;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o3service.DatosNoValidosException;
import es.dalevida.base.o3service.LugaresService;
import es.dalevida.base.o3service.MunicipiosService;
import java.math.BigDecimal;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;

/**
 * ViewModel del formulario de lugar (sirve para dar de alta y para modificar).
 *
 * Cada campo del formulario tiene aquí su propiedad. El controlador las
 * enlaza en los dos sentidos (bindBidirectional): lo que se escribe en
 * pantalla llega aquí, y lo que se pone aquí aparece en pantalla.
 */
public class FormularioLugarViewModel {

    private final LugaresService lugaresService;
    private final MunicipiosService municipiosService;

    /** id del lugar que se está modificando. null = es un alta. */
    private Long idEnEdicion;

    private final StringProperty nombre = new SimpleStringProperty("");
    private final ObjectProperty<Categoria> categoria = new SimpleObjectProperty<>();
    private final ObjectProperty<MunicipioDTO> municipio = new SimpleObjectProperty<>();
    private final StringProperty direccion = new SimpleStringProperty("");
    private final StringProperty telefono = new SimpleStringProperty("");
    private final StringProperty horario = new SimpleStringProperty("");
    // Las coordenadas se guardan como texto aquí y se convierten a número al guardar
    private final StringProperty latitud = new SimpleStringProperty("");
    private final StringProperty longitud = new SimpleStringProperty("");

    // Contenido de los ComboBox
    private final ObservableList<Categoria> categorias =
            FXCollections.observableArrayList(Categoria.values());
    private final ObservableList<MunicipioDTO> municipios = FXCollections.observableArrayList();

    public FormularioLugarViewModel(LugaresService lugaresService, MunicipiosService municipiosService) {
        this.lugaresService = lugaresService;
        this.municipiosService = municipiosService;
    }

    /** Tarea que carga los municipios del ComboBox en segundo plano. */
    public Task<List<MunicipioDTO>> cargarMunicipiosAsync() {
        Task<List<MunicipioDTO>> task = new Task<>() {
            @Override
            protected List<MunicipioDTO> call() throws Exception {
                return municipiosService.listar();
            }
        };
        task.setOnSucceeded(e -> municipios.setAll(task.getValue()));
        return task;
    }

    /** Rellena el formulario con un lugar existente (modo modificar). */
    public void cargarDatos(LugarDTO lugar) {
        idEnEdicion = lugar.id();
        nombre.set(lugar.nombre());
        categoria.set(lugar.categoria());
        municipio.set(lugar.municipio());
        direccion.set(vacioSiNull(lugar.direccion()));
        telefono.set(vacioSiNull(lugar.telefono()));
        horario.set(vacioSiNull(lugar.horario()));
        latitud.set(lugar.latitud() == null ? "" : lugar.latitud().toPlainString());
        longitud.set(lugar.longitud() == null ? "" : lugar.longitud().toPlainString());
    }

    /**
     * Guarda: si es un alta, inserta y limpia el formulario; si es una
     * modificación, guarda los cambios.
     *
     * @return el lugar tal y como ha quedado guardado
     * @throws Exception con un mensaje que se puede enseñar al usuario
     */
    public LugarDTO guardar() throws Exception {
        LugarDTO dto = new LugarDTO(
                idEnEdicion,
                nombre.get(),
                categoria.get(),
                municipio.get(),
                direccion.get(),
                telefono.get(),
                horario.get(),
                leerCoordenada(latitud.get(), "La latitud"),
                leerCoordenada(longitud.get(), "La longitud"));

        if (esModificacion()) {
            return lugaresService.modificar(dto);
        }
        LugarDTO guardado = lugaresService.insertar(dto);
        limpiar();
        return guardado;
    }

    public boolean esModificacion() {
        return idEnEdicion != null;
    }

    /** Deja el formulario en blanco (para dar de alta otro). */
    public void limpiar() {
        idEnEdicion = null;
        nombre.set("");
        categoria.set(null);
        municipio.set(null);
        direccion.set("");
        telefono.set("");
        horario.set("");
        latitud.set("");
        longitud.set("");
    }

    /**
     * Convierte el texto de una coordenada en número. Acepta coma o punto
     * ("42,3001" o "42.3001"). Vacío = sin coordenada (null).
     */
    static BigDecimal leerCoordenada(String texto, String campo) throws DatosNoValidosException {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(texto.strip().replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new DatosNoValidosException(campo + " no es un número (ejemplo: 42.5987).");
        }
    }

    private static String vacioSiNull(String texto) {
        return texto == null ? "" : texto;
    }

    // ---- Propiedades para el binding desde el controlador ----

    public StringProperty nombreProperty() { return nombre; }
    public ObjectProperty<Categoria> categoriaProperty() { return categoria; }
    public ObjectProperty<MunicipioDTO> municipioProperty() { return municipio; }
    public StringProperty direccionProperty() { return direccion; }
    public StringProperty telefonoProperty() { return telefono; }
    public StringProperty horarioProperty() { return horario; }
    public StringProperty latitudProperty() { return latitud; }
    public StringProperty longitudProperty() { return longitud; }

    public ObservableList<Categoria> getCategorias() { return categorias; }
    public ObservableList<MunicipioDTO> getMunicipios() { return municipios; }
}
