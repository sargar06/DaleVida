package es.dalevida.base.o3service;

import es.dalevida.base.o4repository.bbdd.ConexionBD;
import java.sql.SQLException;

/**
 * Comprueba que hay conexión con la base de datos.
 * Lo usa la pantalla de carga (SplashViewModel) antes de abrir la ventana principal.
 */
public class ConexionService {

    /**
     * @throws SQLException si falta bd.properties, la contraseña está mal,
     *                      no hay Internet, el servidor está apagado...
     */
    public void comprobarConexion() throws SQLException {
        ConexionBD.comprobar();
    }
}
