package es.dalevida.base.o3service;

import es.dalevida.base.o0dto.MunicipioDTO;
import es.dalevida.base.o4repository.MunicipiosRepository;
import es.dalevida.base.o4repository.exceptions.NonexistentEntityException;
import es.dalevida.base.o4repository.exceptions.PreexistingEntityException;
import es.dalevida.base.o4repository.modelo.Municipio;
import java.sql.SQLException;
import java.util.List;

/**
 * Lógica de negocio de los municipios.
 *
 * Hace tres cosas:
 *   1. Comprueba los datos (validar) ANTES de ir a la base de datos.
 *   2. Convierte DTO <--> modelo y llama al repositorio.
 *   3. Traduce los errores de PostgreSQL a mensajes que entiende el usuario.
 */
public class MunicipiosService {

    private final MunicipiosRepository repo;

    public MunicipiosService() {
        this.repo = new MunicipiosRepository();
    }

    /** Todos los municipios (para la tabla de municipios y el ComboBox de lugares). */
    public List<MunicipioDTO> listar() throws SQLException {
        return repo.listarTodos().stream().map(MunicipioDTO::new).toList();
    }

    /**
     * Da de alta un municipio.
     *
     * @throws DatosNoValidosException     si los datos no cumplen las reglas
     * @throws PreexistingEntityException  si ya existe un municipio con ese código
     */
    public void crear(MunicipioDTO dto) throws DatosNoValidosException, PreexistingEntityException, SQLException {
        MunicipioDTO limpio = validar(dto);
        try {
            repo.crear(new Municipio(limpio));
        } catch (SQLException ex) {
            if (ErroresBD.es(ex, ErroresBD.CLAVE_REPETIDA)) {
                throw new PreexistingEntityException(
                        "Ya existe un municipio con el código " + limpio.codigoIne() + ".", ex);
            }
            throw ex;
        }
    }

    /**
     * Borra un municipio.
     *
     * @throws DatosNoValidosException    si todavía tiene lugares (la clave foránea no deja)
     * @throws NonexistentEntityException si ya no existía
     */
    public void eliminar(MunicipioDTO dto) throws DatosNoValidosException, NonexistentEntityException, SQLException {
        int filas;
        try {
            filas = repo.eliminar(dto.codigoIne());
        } catch (SQLException ex) {
            if (ErroresBD.es(ex, ErroresBD.CLAVE_FORANEA)) {
                throw new DatosNoValidosException("No se puede borrar " + dto.nombre()
                        + ": todavía tiene lugares. Bórralos o cámbialos de municipio antes.", ex);
            }
            throw ex;
        }
        if (filas == 0) {
            throw new NonexistentEntityException("El municipio " + dto.nombre() + " ya no existe.");
        }
    }

    /**
     * Comprueba y limpia (quita espacios de los lados) los datos de un municipio.
     *
     * @return una copia con los datos limpios
     * @throws DatosNoValidosException con TODOS los problemas encontrados, uno por línea
     */
    public MunicipioDTO validar(MunicipioDTO dto) throws DatosNoValidosException {
        String codigo = Textos.limpiar(dto.codigoIne());
        String nombre = Textos.limpiar(dto.nombre());
        String provincia = Textos.limpiar(dto.provincia());

        StringBuilder errores = new StringBuilder();
        if (codigo == null || !codigo.matches("\\d{5}")) {
            errores.append("- El código INE debe tener 5 cifras (ej. 24089).\n");
        }
        Textos.comprobarObligatorio(errores, nombre, "El nombre", 100);
        Textos.comprobarObligatorio(errores, provincia, "La provincia", 50);

        if (!errores.isEmpty()) {
            throw new DatosNoValidosException(errores.toString().trim());
        }
        return new MunicipioDTO(codigo, nombre, provincia);
    }
}
