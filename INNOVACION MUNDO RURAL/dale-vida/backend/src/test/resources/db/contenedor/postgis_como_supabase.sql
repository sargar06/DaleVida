-- SOLO PRUEBAS: deja el contenedor igual que Supabase.
-- La imagen postgis/postgis instala PostGIS en el esquema "public"; Supabase lo instala en
-- "extensions". Lo quitamos para que la migración V1 lo instale donde lo hace Supabase.
DROP EXTENSION IF EXISTS postgis_tiger_geocoder CASCADE;
DROP EXTENSION IF EXISTS postgis_topology CASCADE;
DROP EXTENSION IF EXISTS postgis CASCADE;
