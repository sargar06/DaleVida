package es.dalevida.api.o4repository;

import es.dalevida.api.o4repository.entidades.Municipio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Repositorio JPA de municipios. */
public interface MunicipioRepository extends JpaRepository<Municipio, String> {

    /**
     * Buscador del selector de municipio: hasta 20 cuyo nombre contiene el texto, sin
     * distinguir mayúsculas ni tildes ({@code dalevida.sin_tildes}, migración V5).
     * Primero los que <b>empiezan</b> por el texto y luego el resto, por orden alfabético.
     *
     * <p>El texto llega con los comodines {@code %} y {@code _} ya escapados (lo hace el
     * servicio), así que el usuario no puede usarlos. Va como parámetro: sin inyección SQL.
     */
    @Query(value = """
            SELECT * FROM dalevida.municipio
            WHERE dalevida.sin_tildes(nombre) LIKE '%' || dalevida.sin_tildes(:texto) || '%' ESCAPE '\\'
            ORDER BY (dalevida.sin_tildes(nombre) LIKE dalevida.sin_tildes(:texto) || '%' ESCAPE '\\') DESC,
                     nombre
            LIMIT 20
            """, nativeQuery = true)
    List<Municipio> buscarPorNombre(@Param("texto") String texto);
}
