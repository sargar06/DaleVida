package es.dalevida.api.o4repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import es.dalevida.api.soporte.PruebaIntegracion;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/**
 * Comprueba el mínimo privilegio de V2__permisos.sql conectando como {@code dalevida_app},
 * el mismo usuario que usa la API. Aunque alguien encontrara un fallo en la API,
 * la base de datos no le dejaría hacer estas cosas.
 */
class PermisosBaseDatosTest extends PruebaIntegracion {

    private static Connection comoApp() throws SQLException {
        return DriverManager.getConnection(urlJdbc(), "dalevida_app", PASSWORD_APP_PRUEBAS);
    }

    @Test
    void la_app_puede_leer_lugares() throws SQLException {
        try (Connection c = comoApp(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT count(*) FROM dalevida.lugar")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getInt(1)).isPositive();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "DELETE FROM dalevida.auditoria",                                    // la auditoría es inmutable
        "UPDATE dalevida.auditoria SET accion = 'CREAR'",
        "DELETE FROM dalevida.lugar",                                        // se oculta, no se borra
        "INSERT INTO dalevida.categoria VALUES ('NUEVA', 'SERVICIO', 'x', false)",
        "INSERT INTO dalevida.gestor (usuario_id, rol) VALUES (gen_random_uuid(), 'ADMIN')",
        "DROP TABLE dalevida.lugar",
        "CREATE TABLE dalevida.intrusa (id int)",
        "ALTER TABLE dalevida.lugar DISABLE ROW LEVEL SECURITY"
    })
    void la_app_no_puede_hacer_lo_que_no_le_toca(String sql) throws SQLException {
        try (Connection c = comoApp(); Statement s = c.createStatement()) {
            assertThatThrownBy(() -> s.execute(sql)).isInstanceOf(SQLException.class);
        }
    }
}
