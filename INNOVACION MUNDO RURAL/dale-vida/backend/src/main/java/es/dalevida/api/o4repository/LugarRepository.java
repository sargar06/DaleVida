package es.dalevida.api.o4repository;

import es.dalevida.api.o4repository.entidades.Lugar;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA de lugares. Sustituye al {@code JpaController} que generaba NetBeans:
 * Spring Data escribe el SQL a partir del nombre del método.
 */
public interface LugarRepository extends JpaRepository<Lugar, UUID> {

    /**
     * Ficha pública: un lugar oculto se trata como si no existiera.
     * El {@code @EntityGraph} trae categoría y municipio en la misma consulta (evita N+1).
     */
    @EntityGraph(attributePaths = {"categoria", "municipio"})
    Optional<Lugar> findByIdAndOcultoFalse(UUID id);
}
