-- =====================================================================
-- V2: mínimo privilegio y RLS.
-- La API usa el rol dalevida_app, que solo puede hacer lo imprescindible.
-- =====================================================================

-- 1) Rol de la aplicación. Se crea SIN login ni contraseña: la contraseña se pone
--    a mano en cada entorno (GUIA_INICIO §3.6), NUNCA en Git.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'dalevida_app') THEN
        CREATE ROLE dalevida_app NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
    END IF;
END $$;

ALTER ROLE dalevida_app SET search_path = dalevida, extensions;

-- 2) Nadie más ve el esquema. "anon" y "authenticated" solo existen en Supabase.
REVOKE ALL ON SCHEMA dalevida FROM PUBLIC;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        REVOKE ALL ON SCHEMA dalevida FROM anon, authenticated;
        REVOKE ALL ON ALL TABLES IN SCHEMA dalevida FROM anon, authenticated;
    END IF;
END $$;

-- 3) Permisos exactos de la aplicación (sin DELETE salvo donde hace falta).
GRANT USAGE ON SCHEMA dalevida, extensions TO dalevida_app;
GRANT SELECT                         ON dalevida.categoria, dalevida.municipio              TO dalevida_app;
GRANT SELECT, INSERT, UPDATE         ON dalevida.lugar, dalevida.ruta, dalevida.importacion TO dalevida_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON dalevida.precio_carburante, dalevida.ruta_municipio TO dalevida_app;
GRANT SELECT                         ON dalevida.gestor, dalevida.gestor_municipio          TO dalevida_app;
GRANT SELECT, INSERT                 ON dalevida.auditoria                                  TO dalevida_app;  -- inmutable
GRANT USAGE ON ALL SEQUENCES IN SCHEMA dalevida TO dalevida_app;

-- 4) RLS en TODAS las tablas, con políticas solo para la aplicación.
--    Si algún día alguien diera permisos de más a otro rol, sin política no vería ninguna fila.
DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['categoria', 'municipio', 'lugar', 'precio_carburante', 'ruta',
                             'ruta_municipio', 'gestor', 'gestor_municipio', 'importacion']
    LOOP
        EXECUTE format('ALTER TABLE dalevida.%I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('CREATE POLICY app_acceso ON dalevida.%I FOR ALL TO dalevida_app USING (true) WITH CHECK (true)', t);
    END LOOP;
END $$;

ALTER TABLE dalevida.auditoria ENABLE ROW LEVEL SECURITY;
CREATE POLICY app_leer     ON dalevida.auditoria FOR SELECT TO dalevida_app USING (true);
CREATE POLICY app_insertar ON dalevida.auditoria FOR INSERT TO dalevida_app WITH CHECK (true);
