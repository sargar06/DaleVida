package es.dalevida.api.config;

import java.util.List;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

/**
 * Fail-fast: antes de arrancar nada, comprueba que están todas las variables de configuración.
 *
 * <p>Sin esto, si falta {@code DB_URL} Spring falla con un error confuso
 * («'url' must start with jdbc»). Con esto el mensaje dice exactamente qué falta.
 * Se registra en {@code DaleVidaApplication.main}.
 */
public class ComprobadorConfiguracion implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    /** Variables obligatorias. Si añades una a application.yml, añádela aquí y en .env.example. */
    static final List<String> OBLIGATORIAS = List.of(
            "DB_URL", "DB_USER", "DB_PASSWORD",
            "DB_MIGRATION_USER", "DB_MIGRATION_PASSWORD",
            "SUPABASE_AUTH_ISSUER", "SUPABASE_JWKS_URI");

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent evento) {
        List<String> faltan = faltan(evento.getEnvironment());
        if (!faltan.isEmpty()) {
            throw new IllegalStateException("""

                    ==========================================================
                    La API NO arranca: faltan variables de configuración:
                      %s
                    En local: copia backend/.env.example como backend/.env y rellénalo.
                    En un servidor: defínelas como variables de entorno.
                    ==========================================================""".formatted(faltan));
        }
    }

    static List<String> faltan(Environment entorno) {
        return OBLIGATORIAS.stream()
                .filter(nombre -> {
                    String valor = entorno.getProperty(nombre);
                    return valor == null || valor.isBlank();
                })
                .toList();
    }
}
