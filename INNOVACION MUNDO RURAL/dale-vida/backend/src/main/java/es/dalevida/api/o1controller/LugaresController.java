package es.dalevida.api.o1controller;

import es.dalevida.api.o0dto.lugares.CategoriaLugar;
import es.dalevida.api.o0dto.lugares.LugarDetalleDTO;
import es.dalevida.api.o0dto.lugares.LugarResumenDTO;
import es.dalevida.api.o3service.LugaresService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos de lugares. Controlador «fino»: valida la entrada y llama al servicio.
 *
 * <p>Las anotaciones ({@code @Min}, {@code @DecimalMax}…) son la validación en el borde:
 * si algo no cuadra, Spring responde 400 antes de llegar al servicio. No se pone
 * {@code @Validated} en la clase a propósito: así Spring usa su validación integrada y
 * el error sale como 400 en formato estándar.
 */
@RestController
@RequestMapping("/api/v1/lugares")
public class LugaresController {

    private final LugaresService service;

    public LugaresController(LugaresService service) {
        this.service = service;
    }

    /** GET /api/v1/lugares?lat=..&lon=..&radioKm=10&categoria=FARMACIA */
    @GetMapping
    public List<LugarResumenDTO> cercanos(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int radioKm,
            @RequestParam(required = false) @Nullable CategoriaLugar categoria) {
        return service.cercanos(lat, lon, radioKm, categoria);
    }

    /** GET /api/v1/lugares/{id} · si el id no es un UUID, 400. */
    @GetMapping("/{id}")
    public LugarDetalleDTO detalle(@PathVariable UUID id) {
        return service.detalle(id);
    }
}
