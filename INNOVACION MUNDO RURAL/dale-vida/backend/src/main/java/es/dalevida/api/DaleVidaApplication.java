package es.dalevida.api;

import es.dalevida.api.config.ComprobadorConfiguracion;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Punto de arranque de la API (equivale al Launcher de los proyectos de Acceso a Datos).
 *
 * <p>Capas, de arriba abajo (una capa solo llama a la de número mayor):
 * <ul>
 *   <li>{@code o0dto}: lo que entra y sale por HTTP (records).</li>
 *   <li>{@code o1controller}: los endpoints REST. Sin lógica.</li>
 *   <li>{@code o3service}: reglas de negocio y transacciones.</li>
 *   <li>{@code o4repository}: acceso a la base de datos (JPA y JDBC).</li>
 * </ul>
 * No hay {@code o2viewmodel} porque una API no tiene pantallas.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DaleVidaApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DaleVidaApplication.class);
        app.addListeners(new ComprobadorConfiguracion());   // si falta configuración, no arranca
        app.run(args);
    }
}
