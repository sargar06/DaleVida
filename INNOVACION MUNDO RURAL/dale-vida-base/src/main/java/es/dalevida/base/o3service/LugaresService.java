package es.dalevida.base.o3service;

import es.dalevida.base.o0dto.Categoria;
import es.dalevida.base.o0dto.LugarDTO;
import es.dalevida.base.o4repository.LugaresRepository;
import es.dalevida.base.o4repository.exceptions.NonexistentEntityException;
import es.dalevida.base.o4repository.modelo.Lugar;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

/**
 * Lógica de negocio de los lugares (servicios cercanos y turismo).
 *
 *   1. Comprueba los datos (validar) ANTES de ir a la base de datos.
 *   2. Convierte DTO <--> modelo y llama al repositorio.
 *   3. Traduce los errores de PostgreSQL a mensajes que entiende el usuario.
 *
 * Las mismas reglas están también en la tabla (CHECK en sql/01_tablas.sql).
 * Si se cambia una regla aquí, hay que cambiarla allí también.
 */
public class LugaresService {

    public static final int NOMBRE_MAXIMO = 120;
    public static final int DIRECCION_MAXIMO = 200;
    public static final int HORARIO_MAXIMO = 200;
    public static final int BUSQUEDA_MAXIMO = 100;
    /** Una búsqueda devuelve como mucho estos lugares. */
    public static final int MAXIMO_RESULTADOS = LugaresRepository.MAXIMO_RESULTADOS;
    /** Solo números, espacios y "+", de 9 a 20 caracteres. Ej: "987 000 001", "+34 600000000". */
    public static final String PATRON_TELEFONO = "[0-9 +]{9,20}";

    // España (con Canarias): lo mismo que los CHECK de la tabla
    private static final BigDecimal LATITUD_MIN = new BigDecimal("27");
    private static final BigDecimal LATITUD_MAX = new BigDecimal("44");
    private static final BigDecimal LONGITUD_MIN = new BigDecimal("-19");
    private static final BigDecimal LONGITUD_MAX = new BigDecimal("5");

    private final LugaresRepository repo;

    public LugaresService() {
        this.repo = new LugaresRepository();
    }

    /**
     * Busca lugares. Los dos filtros son opcionales.
     *
     * @param texto     trozo del nombre del lugar o del municipio (null o vacío = todos)
     * @param categoria categoría (null = todas)
     */
    public List<LugarDTO> buscar(String texto, Categoria categoria) throws SQLException {
        String limpio = Textos.limpiar(texto);
        if (limpio != null && limpio.length() > BUSQUEDA_MAXIMO) {
            limpio = limpio.substring(0, BUSQUEDA_MAXIMO);
        }
        String cat = categoria == null ? null : categoria.name();
        return repo.buscar(limpio, cat).stream().map(LugarDTO::new).toList();
    }

    /**
     * Da de alta un lugar.
     *
     * @return el lugar guardado, ya con el id que le ha puesto la base de datos
     */
    public LugarDTO insertar(LugarDTO dto) throws DatosNoValidosException, SQLException {
        LugarDTO limpio = validar(dto);
        try {
            long id = repo.crear(new Lugar(limpio));
            return limpio.conId(id);
        } catch (SQLException ex) {
            throw traducir(ex);
        }
    }

    /**
     * Guarda los cambios de un lugar que ya existía.
     *
     * @throws NonexistentEntityException si alguien lo ha borrado mientras se editaba
     */
    public LugarDTO modificar(LugarDTO dto)
            throws DatosNoValidosException, NonexistentEntityException, SQLException {
        if (dto.id() == null) {
            throw new DatosNoValidosException("Para modificar un lugar hace falta su id.");
        }
        LugarDTO limpio = validar(dto);
        int filas;
        try {
            filas = repo.modificar(new Lugar(limpio));
        } catch (SQLException ex) {
            throw traducir(ex);
        }
        if (filas == 0) {
            throw new NonexistentEntityException("El lugar \"" + dto.nombre() + "\" ya no existe.");
        }
        return limpio;
    }

    /** Borra un lugar. */
    public void eliminar(LugarDTO dto) throws NonexistentEntityException, SQLException {
        if (repo.eliminar(dto.id()) == 0) {
            throw new NonexistentEntityException("El lugar \"" + dto.nombre() + "\" ya no existe.");
        }
    }

    /**
     * Comprueba y limpia los datos de un lugar.
     *
     * @return una copia con los textos sin espacios a los lados, los vacíos como null
     *         y las coordenadas redondeadas a 6 decimales (unos 10 cm)
     * @throws DatosNoValidosException con TODOS los problemas encontrados, uno por línea
     */
    public LugarDTO validar(LugarDTO dto) throws DatosNoValidosException {
        String nombre = Textos.limpiar(dto.nombre());
        String direccion = Textos.limpiar(dto.direccion());
        String telefono = Textos.limpiar(dto.telefono());
        String horario = Textos.limpiar(dto.horario());
        BigDecimal latitud = redondear(dto.latitud());
        BigDecimal longitud = redondear(dto.longitud());

        StringBuilder errores = new StringBuilder();

        Textos.comprobarObligatorio(errores, nombre, "El nombre", NOMBRE_MAXIMO);
        if (dto.categoria() == null) {
            errores.append("- Elige una categoría.\n");
        }
        if (dto.municipio() == null || dto.municipio().codigoIne() == null) {
            errores.append("- Elige un municipio.\n");
        }
        Textos.comprobarLongitud(errores, direccion, "La dirección", DIRECCION_MAXIMO);
        Textos.comprobarLongitud(errores, horario, "El horario", HORARIO_MAXIMO);
        if (telefono != null && !telefono.matches(PATRON_TELEFONO)) {
            errores.append("- El teléfono solo puede tener números, espacios y \"+\" (de 9 a 20).\n");
        }

        if ((latitud == null) != (longitud == null)) {
            errores.append("- Pon las dos coordenadas (latitud y longitud) o ninguna.\n");
        }
        if (latitud != null && fuera(latitud, LATITUD_MIN, LATITUD_MAX)) {
            errores.append("- La latitud debe estar entre 27 y 44 (España).\n");
        }
        if (longitud != null && fuera(longitud, LONGITUD_MIN, LONGITUD_MAX)) {
            errores.append("- La longitud debe estar entre -19 y 5 (España).\n");
        }

        if (!errores.isEmpty()) {
            throw new DatosNoValidosException(errores.toString().trim());
        }
        return new LugarDTO(dto.id(), nombre, dto.categoria(), dto.municipio(),
                direccion, telefono, horario, latitud, longitud);
    }

    private static BigDecimal redondear(BigDecimal valor) {
        return valor == null ? null : valor.setScale(6, RoundingMode.HALF_UP);
    }

    private static boolean fuera(BigDecimal valor, BigDecimal minimo, BigDecimal maximo) {
        return valor.compareTo(minimo) < 0 || valor.compareTo(maximo) > 0;
    }

    /**
     * Traduce los errores de PostgreSQL que puede provocar el usuario a un
     * DatosNoValidosException (que el que llama lanza con "throw traducir(ex)").
     * El resto (sin conexión, etc.) se vuelven a lanzar tal cual.
     */
    private DatosNoValidosException traducir(SQLException ex) throws SQLException {
        if (ErroresBD.es(ex, ErroresBD.CLAVE_FORANEA)) {
            return new DatosNoValidosException("El municipio elegido ya no existe. Recarga la lista.", ex);
        }
        if (ErroresBD.es(ex, ErroresBD.CHECK)) {
            return new DatosNoValidosException("La base de datos ha rechazado los datos. Revisa el formulario.", ex);
        }
        throw ex;
    }
}
