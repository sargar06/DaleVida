package es.dalevida.base.o4repository.bbdd;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Abre conexiones JDBC con la base de datos (Supabase o el PostgreSQL de Docker).
 *
 * ¿De dónde saca la URL, el usuario y la contraseña?
 *   Del archivo "bd.properties" de la carpeta del proyecto. Ese archivo NO se
 *   sube a GitHub (está en .gitignore). Así ninguna contraseña está en el código.
 *   Plantilla: bd.properties.example
 *
 * Diferencia con OperacionesBBDD de clase:
 *   Allí había UNA conexión abierta todo el rato y compartida. Aquí cada
 *   operación abre su conexión y la cierra al terminar (try-with-resources),
 *   como se hace con un fichero. Ventajas:
 *     - Si se corta Internet, la siguiente operación vuelve a conectar sola.
 *     - Dos hilos (Task) a la vez no se pisan: cada uno tiene la suya.
 *
 * Uso típico (en un Repository):
 * <pre>
 *   try (Connection con = ConexionBD.abrir();
 *        PreparedStatement ps = con.prepareStatement(sql)) { ... }
 * </pre>
 */
public final class ConexionBD {

    /** Archivo con los datos de conexión, en la carpeta desde la que se arranca (la del proyecto). */
    public static final Path ARCHIVO_CONFIGURACION = Path.of("bd.properties");

    /** Datos ya leídos del archivo (se leen una sola vez). */
    private static Properties configuracion;

    private ConexionBD() {
    }

    /**
     * Abre una conexión nueva. Quien la pide debe cerrarla (try-with-resources).
     *
     * @throws SQLException si no se puede conectar o falta la configuración
     */
    public static Connection abrir() throws SQLException {
        Properties config = configuracion();
        String url = config.getProperty("bd.url");

        // Propiedades que se le pasan al driver de PostgreSQL
        Properties props = new Properties();
        props.setProperty("user", config.getProperty("bd.usuario"));
        props.setProperty("password", config.getProperty("bd.password"));
        props.setProperty("connectTimeout", "10");   // segundos esperando a conectar
        props.setProperty("socketTimeout", "30");    // segundos esperando una respuesta
        props.setProperty("ApplicationName", "DaleVida-Base");

        // Seguridad: si la base de datos NO está en tu ordenador, la conexión va cifrada
        // aunque se te olvide poner sslmode en la URL.
        if (!url.contains("sslmode=") && !esLocal(url)) {
            props.setProperty("sslmode", "require");
        }
        return DriverManager.getConnection(url, props);
    }

    /**
     * Comprueba que se puede conectar (lo usa la pantalla de carga).
     */
    public static void comprobar() throws SQLException {
        try (Connection con = abrir()) {
            if (!con.isValid(5)) {
                throw new SQLException("La base de datos no responde.");
            }
        }
    }

    /**
     * Pone los valores en las interrogaciones (?) de la sentencia, en orden
     * (igual que ponerParametros de OperacionesBBDD de clase).
     *
     * setObject elige solo el tipo (String, Long, BigDecimal...). Un null se
     * envía como NULL de SQL.
     *
     * Los valores NUNCA se pegan dentro del texto SQL: así es imposible la
     * inyección SQL (escribir "' OR '1'='1" en un campo no hace nada raro).
     */
    public static void ponerParametros(PreparedStatement ps, Object... valores) throws SQLException {
        for (int i = 0; i < valores.length; i++) {
            ps.setObject(i + 1, valores[i]);
        }
    }

    /** ¿La URL apunta a tu propio ordenador? */
    static boolean esLocal(String url) {
        return url.contains("//localhost") || url.contains("//127.0.0.1");
    }

    /**
     * Lee bd.properties la primera vez y comprueba que están los tres datos.
     * synchronized: por si dos hilos lo piden a la vez la primera vez.
     */
    private static synchronized Properties configuracion() throws SQLException {
        if (configuracion != null) {
            return configuracion;
        }
        if (!Files.exists(ARCHIVO_CONFIGURACION)) {
            throw new SQLException("No encuentro el archivo bd.properties en "
                    + ARCHIVO_CONFIGURACION.toAbsolutePath().getParent()
                    + ". Copia bd.properties.example como bd.properties y rellénalo.");
        }
        Properties leidas = new Properties();
        try (InputStream in = Files.newInputStream(ARCHIVO_CONFIGURACION)) {
            leidas.load(in);
        } catch (IOException ex) {
            throw new SQLException("No se puede leer bd.properties: " + ex.getMessage(), ex);
        }
        for (String clave : new String[]{"bd.url", "bd.usuario", "bd.password"}) {
            String valor = leidas.getProperty(clave);
            if (valor == null || valor.isBlank()) {
                throw new SQLException("Falta \"" + clave + "\" en bd.properties.");
            }
            leidas.setProperty(clave, valor.trim());
        }
        if (!leidas.getProperty("bd.url").startsWith("jdbc:postgresql://")) {
            throw new SQLException("bd.url debe empezar por jdbc:postgresql://");
        }
        configuracion = leidas;
        return configuracion;
    }
}
