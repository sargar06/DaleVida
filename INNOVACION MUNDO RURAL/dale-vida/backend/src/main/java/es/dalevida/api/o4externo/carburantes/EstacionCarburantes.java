package es.dalevida.api.o4externo.carburantes;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

/**
 * Una gasolinera tal como la manda el Ministerio. <b>Todo llega como texto</b>, y los
 * números con coma decimal ({@code "38,985"}, {@code "1,559"}): los convierte y valida
 * la capa de servicio. Cualquier campo puede faltar, por eso todos son {@code @Nullable}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EstacionCarburantes(
        @JsonProperty("IDEESS") @Nullable String id,
        @JsonProperty("IDProvincia") @Nullable String idProvincia,
        @JsonProperty("Municipio") @Nullable String municipio,
        @JsonProperty("Rótulo") @Nullable String rotulo,
        @JsonProperty("Dirección") @Nullable String direccion,
        @JsonProperty("Horario") @Nullable String horario,
        @JsonProperty("Latitud") @Nullable String latitud,
        @JsonProperty("Longitud (WGS84)") @Nullable String longitud,
        @JsonProperty("Precio Gasolina 95 E5") @Nullable String precioGasolina95,
        @JsonProperty("Precio Gasolina 98 E5") @Nullable String precioGasolina98,
        @JsonProperty("Precio Gasoleo A") @Nullable String precioGasoleoA,
        @JsonProperty("Precio Gasoleo B") @Nullable String precioGasoleoB,
        @JsonProperty("Precio Gases licuados del petróleo") @Nullable String precioGlp) {
}
