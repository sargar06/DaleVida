package es.dalevida.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Activa las tareas programadas ({@code @Scheduled}), como la importación diaria de carburantes.
 * La hora se configura en application.yml ({@code dalevida.importacion.carburantes.cron}).
 */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
