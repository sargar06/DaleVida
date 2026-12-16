package es.dalevida.api.o4repository.consultas;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Tabla {@code importacion}: un registro por cada ejecución de un importador
 * (cuándo empezó, cómo acabó y cuántos lugares tocó).
 *
 * <p>Se escribe <b>fuera</b> de la transacción de la importación: así, si la importación
 * falla y se deshace, el registro del fallo se queda guardado.
 */
@Repository
public class ImportacionesRegistro {

    private final JdbcClient jdbc;

    public ImportacionesRegistro(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Abre un registro EN_CURSO y devuelve su id. */
    public long abrir(String fuente) {
        return jdbc.sql("""
                        INSERT INTO dalevida.importacion (fuente, estado)
                        VALUES (:fuente, 'EN_CURSO')
                        RETURNING id
                        """)
                .param("fuente", fuente)
                .query(Long.class)
                .single();
    }

    /** Cierra el registro con su estado final (OK, ERROR o ABORTADA) y los contadores. */
    public void cerrar(long id, String estado, int insertados, int actualizados, int descartados) {
        jdbc.sql("""
                        UPDATE dalevida.importacion
                        SET fin = now(), estado = :estado, insertados = :insertados,
                            actualizados = :actualizados, descartados = :descartados
                        WHERE id = :id
                        """)
                .param("id", id)
                .param("estado", estado)
                .param("insertados", insertados)
                .param("actualizados", actualizados)
                .param("descartados", descartados)
                .update();
    }
}
