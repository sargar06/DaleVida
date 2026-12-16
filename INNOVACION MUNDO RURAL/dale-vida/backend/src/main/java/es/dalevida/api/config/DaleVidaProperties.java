package es.dalevida.api.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración propia de Dale Vida (bloque {@code dalevida:} de application.yml).
 *
 * <p>Está validada: si al arrancar falta un valor o no es una URL, la aplicación se para
 * con un mensaje claro en lugar de fallar horas después (principio fail-fast).
 *
 * @param supabaseAuthIssuer emisor de los tokens: {@code https://<ref>.supabase.co/auth/v1}
 * @param supabaseJwksUri    claves públicas para verificar la firma de los tokens
 * @param importacion        importadores de datos externos
 */
@Validated
@ConfigurationProperties(prefix = "dalevida")
public record DaleVidaProperties(
        @NotNull URI supabaseAuthIssuer,
        @NotNull URI supabaseJwksUri,
        @Valid @NotNull Importacion importacion) {

    /** Importadores. Cada fuente tiene su URL fija: la «lista blanca» de SEGURIDAD §5. */
    public record Importacion(@Valid @NotNull Carburantes carburantes) {
    }

    /**
     * Precios de carburantes del Ministerio.
     *
     * @param url        dirección base del servicio. Es la ÚNICA a la que llama el importador
     * @param provincias códigos INE de las provincias a importar (dos cifras, por ejemplo 13)
     * @param alArrancar si es true, importa nada más arrancar la API (útil en local)
     */
    public record Carburantes(
            @NotNull URI url,
            @NotEmpty List<@Pattern(regexp = "\\d{2}") String> provincias,
            boolean alArrancar) {
    }
}
