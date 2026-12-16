-- =====================================================================
-- V5: búsqueda de municipios sin distinguir tildes.
-- Escribir "alcazar" debe encontrar "Alcázar de San Juan", y "pena" a "Peñacerrada".
-- unaccent es una extensión estándar de PostgreSQL; en Supabase ya está disponible.
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS unaccent WITH SCHEMA extensions;

-- Función propia que «normaliza» un texto: sin tildes y en minúsculas.
-- Se indica el diccionario con su esquema (extensions.unaccent) para que funcione
-- sea cual sea el search_path de quien la llame.
CREATE FUNCTION dalevida.sin_tildes(texto text) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT
    SET search_path = ''
AS $$
    SELECT lower(extensions.unaccent('extensions.unaccent'::regdictionary, texto))
$$;

REVOKE ALL ON FUNCTION dalevida.sin_tildes(text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION dalevida.sin_tildes(text) TO dalevida_app;
