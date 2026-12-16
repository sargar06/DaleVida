package es.dalevida.api.o4repository.consultas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Lee los precios de carburante de un lugar. */
@Repository
public class PreciosConsulta {

    private final JdbcClient jdbc;

    public PreciosConsulta(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<PrecioFila> deLugar(UUID lugarId) {
        return jdbc.sql("""
                        SELECT combustible, precio, fecha
                        FROM dalevida.precio_carburante
                        WHERE lugar_id = :lugar
                        """)
                .param("lugar", lugarId)
                .query(PrecioFila.class)
                .list();
    }

    /** Una fila de {@code precio_carburante}. */
    public record PrecioFila(String combustible, BigDecimal precio, LocalDate fecha) {
    }
}
