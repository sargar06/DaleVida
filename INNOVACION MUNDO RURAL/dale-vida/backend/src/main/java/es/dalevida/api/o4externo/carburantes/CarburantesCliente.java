package es.dalevida.api.o4externo.carburantes;

import es.dalevida.api.config.DaleVidaProperties;
import es.dalevida.api.o4externo.ErrorFuenteExterna;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cliente del servicio público de precios de carburantes del Ministerio
 * (sin clave, datos abiertos).
 *
 * <p>Medidas de seguridad (SEGURIDAD §5: «los datos externos también son entrada hostil»):
 * <ul>
 *   <li><b>Lista blanca:</b> solo llama a la URL de application.yml. El único dato variable
 *       es la provincia, y se valida (2 cifras) antes de usarla.</li>
 *   <li><b>Tiempos máximos:</b> 10 s para conectar y 60 s para leer. Un servidor lento no
 *       deja colgada la API.</li>
 *   <li><b>Tamaño máximo:</b> 20 MB. Si la respuesta es más grande, se corta y se rechaza.</li>
 *   <li>No sigue redirecciones: no puede acabar llamando a otro servidor.</li>
 * </ul>
 */
@Component
public class CarburantesCliente {

    static final int MAXIMO_BYTES = 20 * 1024 * 1024;
    private static final Pattern PROVINCIA = Pattern.compile("\\d{2}");

    private final RestClient http;
    private final JsonMapper json;

    @Autowired
    public CarburantesCliente(DaleVidaProperties props, JsonMapper json) {
        this(RestClient.builder().requestFactory(fabricaConTiempos()), props, json);
    }

    /** Para los tests: permite poner un servidor falso en lugar del Ministerio. */
    CarburantesCliente(RestClient.Builder builder, DaleVidaProperties props, JsonMapper json) {
        this.http = builder
                .baseUrl(props.importacion().carburantes().url().toString())
                .defaultHeader(HttpHeaders.USER_AGENT, "DaleVida/1.0 (proyecto educativo)")
                .build();
        this.json = json;
    }

    private static JdkClientHttpRequestFactory fabricaConTiempos() {
        HttpClient cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofSeconds(60));
        return fabrica;
    }

    /**
     * Gasolineras de una provincia con sus precios.
     *
     * @param idProvincia código INE de la provincia, 2 cifras (por ejemplo {@code "13"})
     * @throws IllegalArgumentException si la provincia no tiene el formato correcto
     * @throws ErrorFuenteExterna       si el Ministerio falla o responde algo inesperado
     */
    public RespuestaCarburantes porProvincia(String idProvincia) {
        if (!PROVINCIA.matcher(idProvincia).matches()) {
            throw new IllegalArgumentException("Provincia no válida");
        }
        byte[] cuerpo = http.get()
                .uri("/EstacionesTerrestres/FiltroProvincia/{id}", idProvincia)
                .accept(MediaType.APPLICATION_JSON)
                .exchange((peticion, respuesta) -> {
                    if (!respuesta.getStatusCode().is2xxSuccessful()) {
                        throw new ErrorFuenteExterna(
                                "El Ministerio ha respondido " + respuesta.getStatusCode().value());
                    }
                    try (InputStream entrada = respuesta.getBody()) {
                        byte[] datos = entrada.readNBytes(MAXIMO_BYTES + 1);
                        if (datos.length > MAXIMO_BYTES) {
                            throw new ErrorFuenteExterna("Respuesta del Ministerio demasiado grande");
                        }
                        return datos;
                    }
                });
        if (cuerpo == null || cuerpo.length == 0) {
            throw new ErrorFuenteExterna("Respuesta del Ministerio vacía");
        }
        try {
            return json.readValue(cuerpo, RespuestaCarburantes.class);
        } catch (JacksonException e) {
            throw new ErrorFuenteExterna("Respuesta del Ministerio con un formato inesperado", e);
        }
    }
}
