package es.dalevida.base.o2viewmodel;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o3service.LugaresService;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;

/**
 * ViewModel del listado de lugares.
 *
 * Guarda:
 *   - la lista observable que enseña la tabla (TableView),
 *   - lo escrito en el buscador y la categoría elegida (enlazados con bind).
 */
public class ListadoLugaresViewModel {

    private final LugaresService lugaresService;

    /** Lugares que se ven en la tabla. Si cambia, la tabla cambia sola. */
    private final ObservableList<LugarDTO> lugares = FXCollections.observableArrayList();

    /** Categorías para el ComboBox del filtro. */
    private final ObservableList<Categoria> categorias =
            FXCollections.observableArrayList(Categoria.values());

    /** Texto del buscador (enlazado con el TextField). */
    private final StringProperty textoBusqueda = new SimpleStringProperty("");

    /** Categoría del filtro (enlazada con el ComboBox). null = todas. */
    private final ObjectProperty<Categoria> categoriaFiltro = new SimpleObjectProperty<>();

    public ListadoLugaresViewModel(LugaresService lugaresService) {
        this.lugaresService = lugaresService;
    }

    /**
     * Crea una tarea que busca en la base de datos en segundo plano.
     *
     * Los filtros se leen AHORA (en el hilo de JavaFX), antes de lanzar la tarea.
     * Al terminar bien (setOnSucceeded), JavaFX ejecuta ese código en su hilo,
     * así que se puede tocar la lista sin Platform.runLater.
     */
    public Task<List<LugarDTO>> buscarAsync() {
        String texto = textoBusqueda.get();
        Categoria categoria = categoriaFiltro.get();

        Task<List<LugarDTO>> task = new Task<>() {
            @Override
            protected List<LugarDTO> call() throws Exception {
                return lugaresService.buscar(texto, categoria);   // hilo secundario
            }
        };
        task.setOnSucceeded(e -> lugares.setAll(task.getValue()));  // hilo de JavaFX
        return task;
    }

    /** Vacía los filtros (después hay que volver a buscar). */
    public void quitarFiltros() {
        textoBusqueda.set("");
        categoriaFiltro.set(null);
    }

    /** Borra el lugar en la base de datos y, si va bien, lo quita de la lista. */
    public void eliminar(LugarDTO lugar) throws Exception {
        lugaresService.eliminar(lugar);
        lugares.remove(lugar);
    }

    public ObservableList<LugarDTO> getLugares() {
        return lugares;
    }

    public ObservableList<Categoria> getCategorias() {
        return categorias;
    }

    public StringProperty textoBusquedaProperty() {
        return textoBusqueda;
    }

    public ObjectProperty<Categoria> categoriaFiltroProperty() {
        return categoriaFiltro;
    }
}
