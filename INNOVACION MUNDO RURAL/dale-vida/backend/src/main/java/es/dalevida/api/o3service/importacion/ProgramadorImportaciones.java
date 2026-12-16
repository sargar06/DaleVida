package es.dalevida.api.o3service.importacion;

import es.dalevida.api.config.DaleVidaProperties;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cuándo se importan los carburantes:
 * <ul>
 *   <li>Todos los días a la hora de {@code dalevida.importacion.carburantes.cron}
 *       (por defecto, 05:30 hora de Madrid).</li>
 *   <li>Nada más arrancar, si {@code IMPORTAR_CARBURANTES_AL_ARRANCAR=true} (para probar en local).
 *       Va en segundo plano: la API responde mientras tanto.</li>
 * </ul>
 */
@Component
public class ProgramadorImportaciones {

    private final ImportacionCarburantesService carburantes;
    private final DaleVidaProperties.Carburantes config;

    public ProgramadorImportaciones(ImportacionCarburantesService carburantes, DaleVidaProperties props) {
        this.carburantes = carburantes;
        this.config = props.importacion().carburantes();
    }

    @Scheduled(cron = "${dalevida.importacion.carburantes.cron}", zone = "Europe/Madrid")
    public void importarCarburantes() {
        carburantes.importar(config.provincias());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        if (config.alArrancar()) {
            Thread.ofVirtual().name("importacion-carburantes").start(this::importarCarburantes);
        }
    }
}
