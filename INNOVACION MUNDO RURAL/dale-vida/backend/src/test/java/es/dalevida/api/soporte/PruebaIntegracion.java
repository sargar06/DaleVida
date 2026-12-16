package es.dalevida.api.soporte;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base de las pruebas de integración: levanta la API completa contra un PostgreSQL + PostGIS
 * real en Docker (no contra Supabase), aplica las migraciones y carga datos de prueba.
 *
 * <p>Detalles importantes:
 * <ul>
 *   <li>Flyway migra con el superusuario del contenedor (como {@code postgres} en Supabase).</li>
 *   <li>La API se conecta como {@code dalevida_app}, igual que en producción. Así, si a una
 *       migración le falta un GRANT, las pruebas fallan.</li>
 *   <li>Además de {@code db/migration}, se aplican las migraciones de {@code db/pruebas}
 *       (solo existen en los tests): contraseña de prueba para dalevida_app y datos inventados.</li>
 *   <li>PostGIS se instala en el esquema {@code extensions}, como en Supabase.</li>
 *   <li>El contenedor se arranca una sola vez y lo comparten todas las clases de prueba.</li>
 * </ul>
 * Requisito: Docker abierto en el ordenador.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class PruebaIntegracion {

    /** Contraseña de dalevida_app SOLO en el contenedor de pruebas (ver V900). No es un secreto. */
    public static final String PASSWORD_APP_PRUEBAS = "solo-para-pruebas";

    protected static final PostgreSQLContainer BD = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"))
            .withInitScript("db/contenedor/postgis_como_supabase.sql");

    static {
        // Sin Docker, Testcontainers da un error largo y poco claro: mejor avisar en castellano.
        if (!DockerClientFactory.instance().isDockerAvailable()) {
            throw new IllegalStateException("""

                    Los tests de integracion necesitan Docker y NO lo encuentran.
                      1) Abre Docker Desktop y espera a que ponga "Engine running".
                      2) Debe estar en modo "Linux containers" (no "Windows containers").
                      3) Comprueba en una terminal que "docker info" responde sin error.
                      4) Vuelve a lanzar los tests.
                    Ayuda: dale-vida/README.md, apartado "Abrirlo en NetBeans".""");
        }
        BD.start();
    }

    /** URL JDBC del contenedor, con el mismo search_path que en producción. */
    protected static String urlJdbc() {
        return "jdbc:postgresql://" + BD.getHost() + ":" + BD.getMappedPort(5432) + "/"
                + BD.getDatabaseName() + "?currentSchema=dalevida,extensions";
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("DB_URL", PruebaIntegracion::urlJdbc);
        registro.add("DB_USER", () -> "dalevida_app");
        registro.add("DB_PASSWORD", () -> PASSWORD_APP_PRUEBAS);
        registro.add("DB_MIGRATION_USER", BD::getUsername);
        registro.add("DB_MIGRATION_PASSWORD", BD::getPassword);
        // Dominios .invalid: nunca existen. Las pruebas no llegan a pedir las claves públicas.
        registro.add("SUPABASE_AUTH_ISSUER", () -> "https://pruebas.invalid/auth/v1");
        registro.add("SUPABASE_JWKS_URI", () -> "https://pruebas.invalid/auth/v1/.well-known/jwks.json");
        registro.add("spring.flyway.locations", () -> "classpath:db/migration,classpath:db/pruebas");
        // En los tests nunca se lanza la importación programada ni se llama al Ministerio.
        registro.add("dalevida.importacion.carburantes.cron", () -> "-");
        registro.add("dalevida.importacion.carburantes.al-arrancar", () -> "false");
    }
}
