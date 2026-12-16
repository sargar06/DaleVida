package es.dalevida.api.o4repository;

import static org.assertj.core.api.Assertions.assertThat;

import es.dalevida.api.o0dto.lugares.CategoriaLugar;
import es.dalevida.api.soporte.PruebaIntegracion;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** El enum {@link CategoriaLugar} y la tabla dalevida.categoria deben tener los mismos códigos. */
class CategoriasSincronizadasTest extends PruebaIntegracion {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void enum_y_tabla_coinciden() {
        var enBaseDeDatos = jdbc.sql("SELECT codigo FROM dalevida.categoria").query(String.class).set();
        var enJava = Arrays.stream(CategoriaLugar.values()).map(Enum::name).toList();
        assertThat(enBaseDeDatos).containsExactlyInAnyOrderElementsOf(enJava);
    }
}
