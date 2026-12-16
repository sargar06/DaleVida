#!/bin/bash
# Se ejecuta UNA vez, al crear la base de datos local por primera vez.
# 1) Deja PostGIS como en Supabase (en el esquema "extensions"; la migración V1 lo instala).
# 2) Crea el usuario de la aplicación con la contraseña local de infra/.env.
#    (En Supabase este paso se hace a mano: GUIA_INICIO §3.6.)
set -euo pipefail
psql -v ON_ERROR_STOP=1 -v app_pass="$LOCAL_APP_PASSWORD" --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'EOSQL'
DROP EXTENSION IF EXISTS postgis_tiger_geocoder CASCADE;
DROP EXTENSION IF EXISTS postgis_topology CASCADE;
DROP EXTENSION IF EXISTS postgis CASCADE;
CREATE ROLE dalevida_app LOGIN PASSWORD :'app_pass';
EOSQL
