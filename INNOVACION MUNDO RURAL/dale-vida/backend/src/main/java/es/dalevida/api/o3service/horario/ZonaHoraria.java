package es.dalevida.api.o3service.horario;

import java.time.ZoneId;

/**
 * Zona horaria de un municipio español a partir de su código INE.
 *
 * <p>Los dos primeros dígitos del código INE son la provincia. Las Palmas (35) y
 * Santa Cruz de Tenerife (38) van una hora por detrás de la península.
 */
public final class ZonaHoraria {

    public static final ZoneId PENINSULA = ZoneId.of("Europe/Madrid");
    public static final ZoneId CANARIAS = ZoneId.of("Atlantic/Canary");

    private ZonaHoraria() {
    }

    public static ZoneId deMunicipio(String codigoIne) {
        return codigoIne.startsWith("35") || codigoIne.startsWith("38") ? CANARIAS : PENINSULA;
    }
}
