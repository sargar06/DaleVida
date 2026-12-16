package es.dalevida.api.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * El «reloj» de la aplicación. Se inyecta en vez de llamar a {@code Instant.now()} directamente
 * para que en los tests se pueda fijar la hora (por ejemplo, «un lunes a las 10:00»).
 */
@Configuration
public class RelojConfig {

    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }
}
