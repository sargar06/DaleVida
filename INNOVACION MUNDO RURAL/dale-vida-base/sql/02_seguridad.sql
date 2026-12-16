-- =====================================================================
--  02 · SEGURIDAD: el usuario de la aplicación y sus permisos
--
--  Idea: la aplicación NO entra con el usuario "postgres" (el que lo puede
--  todo). Entra con "dalevida_base_app", que solo puede leer y escribir
--  las dos tablas de este proyecto. Si alguien le roba la contraseña a la
--  aplicación, no puede borrar el esquema, ni crear tablas, ni ver nada más.
--
--  OJO: este script NO pone contraseña. La contraseña se pone a mano
--  (ver "Supabase paso a paso"), para que nunca acabe en GitHub.
--  Se puede ejecutar varias veces.
-- =====================================================================

-- 1. Crear el usuario (rol) si no existe. NOLOGIN hasta que se le ponga contraseña.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'dalevida_base_app') THEN
        CREATE ROLE dalevida_base_app NOLOGIN NOINHERIT;
    END IF;
END
$$;

-- Límites de seguridad del usuario de la aplicación:
--   - como mucho 10 conexiones a la vez
--   - ninguna consulta puede tardar más de 15 segundos
ALTER ROLE dalevida_base_app CONNECTION LIMIT 10;
ALTER ROLE dalevida_base_app SET statement_timeout = '15s';

-- 2. Nadie entra al esquema salvo quien se diga aquí.
REVOKE ALL ON SCHEMA dalevida_base FROM PUBLIC;
REVOKE ALL ON ALL TABLES IN SCHEMA dalevida_base FROM PUBLIC;

-- En Supabase existen los roles "anon" y "authenticated" (los de su API web).
-- Por si acaso, se les quita todo. (En el PostgreSQL de Docker no existen y se salta.)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        EXECUTE 'REVOKE ALL ON SCHEMA dalevida_base FROM anon, authenticated';
        EXECUTE 'REVOKE ALL ON ALL TABLES IN SCHEMA dalevida_base FROM anon, authenticated';
    END IF;
END
$$;

-- 3. Permisos justos para la aplicación: usar el esquema y leer/escribir las 2 tablas.
GRANT USAGE ON SCHEMA dalevida_base TO dalevida_base_app;
GRANT SELECT, INSERT, UPDATE, DELETE
    ON dalevida_base.municipios, dalevida_base.lugares
    TO dalevida_base_app;

-- 4. RLS (Row Level Security, seguridad por filas).
--    Con RLS activado, un usuario solo ve las filas que una "política" le deja ver.
--    Sin política, no ve NADA. Aquí la aplicación puede con todas las filas;
--    más adelante se podrá limitar (por ejemplo, cada ayuntamiento solo lo suyo).
ALTER TABLE dalevida_base.municipios ENABLE ROW LEVEL SECURITY;
ALTER TABLE dalevida_base.lugares    ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS app_gestiona_municipios ON dalevida_base.municipios;
CREATE POLICY app_gestiona_municipios ON dalevida_base.municipios
    FOR ALL TO dalevida_base_app USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS app_gestiona_lugares ON dalevida_base.lugares;
CREATE POLICY app_gestiona_lugares ON dalevida_base.lugares
    FOR ALL TO dalevida_base_app USING (true) WITH CHECK (true);
