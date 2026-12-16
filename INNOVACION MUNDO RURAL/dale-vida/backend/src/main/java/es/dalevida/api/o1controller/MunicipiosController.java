package es.dalevida.api.o1controller;

import es.dalevida.api.o0dto.municipios.MunicipioDTO;
import es.dalevida.api.o3service.MunicipiosService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Buscador público de municipios: GET /api/v1/municipios?q=villa */
@RestController
@RequestMapping("/api/v1/municipios")
public class MunicipiosController {

    private final MunicipiosService service;

    public MunicipiosController(MunicipiosService service) {
        this.service = service;
    }

    @GetMapping
    public List<MunicipioDTO> buscar(@RequestParam @NotBlank @Size(min = 2, max = 60) String q) {
        return service.buscar(q);
    }
}
