package es.dalevida.base.o3service;

import java.sql.SQLException;

/**
 * Códigos de error de PostgreSQL que nos interesan (SQLState).
 *
 * JDBC lanza SQLException para todo. Con getSQLState() se sabe QUÉ ha pasado,
 * y el Service lo traduce a un error que entiende el usuario.
 * Lista completa: https://www.postgresql.org/docs/current/errcodes-appendix.html
 */
final class ErroresBD {

    /** Clave repetida (unique_violation). */
    static final String CLAVE_REPETIDA = "23505";
    /** Clave foránea: el padre no existe, o el padre todavía tiene hijos (foreign_key_violation). */
    static final String CLAVE_FORANEA = "23503";
    /** No cumple un CHECK de la tabla (check_violation). */
    static final String CHECK = "23514";

    private ErroresBD() {
    }

    static boolean es(SQLException ex, String codigo) {
        return codigo.equals(ex.getSQLState());
    }
}
