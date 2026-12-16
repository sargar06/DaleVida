package es.dalevida.api.o4externo.carburantes;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Respuesta del servicio de carburantes del Ministerio (solo los campos que usamos).
 *
 * <p>Los nombres de las claves llevan tildes y espacios: por eso cada campo indica
 * con {@code @JsonProperty} cómo se llama exactamente en el JSON.
 *
 * @param fecha      fecha y hora de los precios, formato {@code dd/MM/yyyy HH:mm:ss}
 * @param resultado  {@code OK} si la consulta ha ido bien
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RespuestaCarburantes(
        @JsonProperty("Fecha") @Nullable String fecha,
        @JsonProperty("ListaEESSPrecio") @Nullable List<EstacionCarburantes> estaciones,
        @JsonProperty("ResultadoConsulta") @Nullable String resultado) {
}
