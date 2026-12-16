package es.dalevida.api.o3service;

import es.dalevida.api.o0dto.municipios.MunicipioDTO;
import es.dalevida.api.o4repository.MunicipioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buscador de municipios para el selector de la app. */
@Service
@Transactional(readOnly = true)
public class MunicipiosService {

    private final MunicipioRepository repo;

    public MunicipiosService(MunicipioRepository repo) {
        this.repo = repo;
    }

    /** Hasta 20 municipios cuyo nombre contiene el texto (sin distinguir mayúsculas ni tildes). */
    public List<MunicipioDTO> buscar(String texto) {
        return repo.buscarPorNombre(escaparComodines(texto.trim()))
                .stream()
                .map(MunicipioDTO::new)
                .toList();
    }

    /** Lo que escribe el usuario se busca tal cual: {@code %} y {@code _} no son comodines. */
    static String escaparComodines(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
