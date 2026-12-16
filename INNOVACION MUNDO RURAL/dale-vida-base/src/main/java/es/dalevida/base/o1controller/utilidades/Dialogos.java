package es.dalevida.base.o1controller.utilidades;

import java.sql.SQLException;
import java.util.Optional;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;

/**
 * Ventanas de mensaje (error, información, confirmación).
 * Clase de utilidades: todo estático, no se crean objetos.
 */
public final class Dialogos {

    private static final System.Logger LOG = System.getLogger(Dialogos.class.getName());

    private Dialogos() {
    }

    public static void error(String titulo, String cabecera, String mensaje) {
        mostrar(AlertType.ERROR, titulo, cabecera, mensaje);
    }

    /**
     * Enseña un error a partir de una excepción.
     *
     * Al usuario se le enseña un mensaje entendible (mensajeParaUsuario);
     * el detalle técnico se escribe en la consola (log) para quien programa.
     */
    public static void error(String titulo, String cabecera, Throwable ex) {
        LOG.log(System.Logger.Level.WARNING, titulo + ": " + cabecera, ex);
        mostrar(AlertType.ERROR, titulo, cabecera, mensajeParaUsuario(ex));
    }

    public static void informacion(String titulo, String cabecera, String mensaje) {
        mostrar(AlertType.INFORMATION, titulo, cabecera, mensaje);
    }

    /**
     * Pregunta Sí/No (por ejemplo, antes de borrar).
     *
     * @return true si el usuario pulsa Aceptar
     */
    public static boolean confirmar(String titulo, String pregunta) {
        Alert alert = new Alert(AlertType.CONFIRMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(pregunta);
        Optional<ButtonType> respuesta = alert.showAndWait();
        return respuesta.isPresent() && respuesta.get() == ButtonType.OK;
    }

    /**
     * Convierte una excepción en un texto para el usuario.
     *
     * Los errores de la base de datos (SQLException) traen mensajes técnicos
     * (en inglés, con nombres de tablas...). No se enseñan tal cual: se explica
     * qué pasa según su código (SQLState).
     */
    public static String mensajeParaUsuario(Throwable ex) {
        if (ex instanceof SQLException sql) {
            String estado = sql.getSQLState();
            if (estado == null) {
                // Errores que lanzamos nosotros en ConexionBD (falta bd.properties, etc.): ya son claros
                return sql.getMessage();
            }
            if (estado.startsWith("08")) {
                return "No hay conexión con la base de datos. Comprueba tu conexión a Internet "
                        + "y la URL de bd.properties.";
            }
            if (estado.startsWith("28")) {
                return "Usuario o contraseña de la base de datos incorrectos (revisa bd.properties).";
            }
            if (estado.equals("57014")) {
                return "La base de datos ha tardado demasiado en responder. Inténtalo otra vez.";
            }
            return "La base de datos ha devuelto un error (código " + estado + "). "
                    + "Mira la consola para ver el detalle.";
        }
        return ex.getMessage() != null ? ex.getMessage() : "Error inesperado: " + ex.getClass().getSimpleName();
    }

    private static void mostrar(AlertType tipo, String titulo, String cabecera, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(cabecera);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
