package es.dalevida.base.o0dto;

import es.dalevida.base.o4repository.modelo.Lugar;
import java.math.BigDecimal;

/**
 * DTO de un lugar (farmacia, ruta, alojamiento...).
 *
 * Igual que EmpleadoDTO llevaba dentro su DepartamentoDTO,
 * LugarDTO lleva dentro su MunicipioDTO completo.
 *
 * @param id        número que pone la base de datos (null si aún no se ha guardado)
 * @param nombre    obligatorio, máximo 120 caracteres
 * @param categoria obligatoria
 * @param municipio obligatorio
 * @param direccion opcional
 * @param telefono  opcional, solo números, espacios y "+"
 * @param horario   opcional, texto libre ("L-V 9:00-14:00")
 * @param latitud   opcional (si se pone, también la longitud)
 * @param longitud  opcional (si se pone, también la latitud)
 */
public record LugarDTO(
        Long id,
        String nombre,
        Categoria categoria,
        MunicipioDTO municipio,
        String direccion,
        String telefono,
        String horario,
        BigDecimal latitud,
        BigDecimal longitud) {

    /**
     * Constructor de conversión: fila leída de la base de datos (modelo) --> DTO.
     * El municipio viene completo gracias al JOIN de LugaresRepository.
     */
    public LugarDTO(Lugar l) {
        this(
                l.getId(),
                l.getNombre(),
                Categoria.valueOf(l.getCategoria()),
                new MunicipioDTO(l.getCodigoIne(), l.getMunicipioNombre(), l.getMunicipioProvincia()),
                l.getDireccion(),
                l.getTelefono(),
                l.getHorario(),
                l.getLatitud(),
                l.getLongitud());
    }

    /** Copia de este lugar con otro id (se usa al insertar: la BD nos da el id). */
    public LugarDTO conId(Long nuevoId) {
        return new LugarDTO(nuevoId, nombre, categoria, municipio, direccion, telefono, horario, latitud, longitud);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
