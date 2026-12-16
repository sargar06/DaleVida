-- =====================================================================
-- V1: tablas de Dale Vida.
-- Se ejecuta con el usuario de migraciones (postgres), nunca con dalevida_app.
-- REGLA: una migración ya aplicada NO se edita. Para cambiar algo, crea V<n+1>.
-- =====================================================================

-- En Supabase el esquema "extensions" ya existe; en local y en los tests lo creamos.
CREATE SCHEMA IF NOT EXISTS extensions;
CREATE EXTENSION IF NOT EXISTS postgis WITH SCHEMA extensions;

CREATE SCHEMA IF NOT EXISTS dalevida;

-- ---------- Catálogos ----------
CREATE TABLE dalevida.categoria (
    codigo    varchar(40) PRIMARY KEY CHECK (codigo ~ '^[A-Z_]{3,40}$'),
    tipo      varchar(20) NOT NULL CHECK (tipo IN ('SERVICIO', 'TURISMO')),
    nombre    varchar(60) NOT NULL,
    esencial  boolean     NOT NULL DEFAULT false   -- sale en «¿Qué tengo más cerca?»
);

CREATE TABLE dalevida.municipio (
    codigo_ine varchar(5)   PRIMARY KEY CHECK (codigo_ine ~ '^[0-9]{5}$'),
    nombre     varchar(120) NOT NULL,
    provincia  varchar(60)  NOT NULL,
    lat        double precision NOT NULL CHECK (lat BETWEEN -90 AND 90),
    lon        double precision NOT NULL CHECK (lon BETWEEN -180 AND 180),
    -- La calcula PostgreSQL a partir de lat/lon: Java no la toca.
    ubicacion  extensions.geography(Point, 4326) GENERATED ALWAYS AS (
                   extensions.st_setsrid(extensions.st_makepoint(lon, lat), 4326)::extensions.geography
               ) STORED
);

-- ---------- Lugares (apartados 2 y 6; reutilizable por 3 y 5) ----------
CREATE TABLE dalevida.lugar (
    id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    categoria_codigo varchar(40)  NOT NULL REFERENCES dalevida.categoria (codigo),
    municipio_ine    varchar(5)   NOT NULL REFERENCES dalevida.municipio (codigo_ine),
    nombre           varchar(120) NOT NULL CHECK (length(trim(nombre)) > 0),
    lat              double precision NOT NULL CHECK (lat BETWEEN -90 AND 90),
    lon              double precision NOT NULL CHECK (lon BETWEEN -180 AND 180),
    ubicacion        extensions.geography(Point, 4326) GENERATED ALWAYS AS (
                         extensions.st_setsrid(extensions.st_makepoint(lon, lat), 4326)::extensions.geography
                     ) STORED,
    direccion        varchar(200),
    telefono         varchar(20)  CHECK (telefono ~ '^\+?[0-9 ]{6,20}$'),
    web              varchar(300) CHECK (web ~* '^https?://[^\s]+$'),   -- nunca javascript:, file:…
    horario          varchar(255),                                      -- formato opening_hours de OSM
    fuente           varchar(20)  NOT NULL CHECK (fuente IN ('OSM', 'MINETUR', 'MANUAL')),
    id_en_fuente     varchar(60),
    verificado       boolean      NOT NULL DEFAULT false,   -- corregido por un ayuntamiento
    oculto           boolean      NOT NULL DEFAULT false,   -- «borrado» lógico
    version          bigint       NOT NULL DEFAULT 0,       -- bloqueo optimista (@Version)
    creado_en        timestamptz  NOT NULL DEFAULT now(),
    actualizado_en   timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT lugar_fuente_uk UNIQUE (fuente, id_en_fuente)
);
CREATE INDEX lugar_ubicacion_gix ON dalevida.lugar USING gist (ubicacion);
CREATE INDEX lugar_municipio_idx ON dalevida.lugar (municipio_ine);
CREATE INDEX lugar_categoria_idx ON dalevida.lugar (categoria_codigo);

CREATE TABLE dalevida.precio_carburante (
    lugar_id    uuid         NOT NULL REFERENCES dalevida.lugar (id) ON DELETE CASCADE,
    combustible varchar(30)  NOT NULL CHECK (combustible IN ('GASOLINA_95', 'GASOLINA_98', 'GASOLEO_A', 'GASOLEO_B', 'GLP')),
    precio      numeric(5,3) NOT NULL CHECK (precio > 0 AND precio < 10),
    fecha       date         NOT NULL,
    PRIMARY KEY (lugar_id, combustible)
);

-- ---------- Rutas (apartado 6) ----------
CREATE TABLE dalevida.ruta (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre         varchar(150) NOT NULL,
    codigo         varchar(20),                               -- p. ej. "PR-CR 12"
    red            varchar(10)  NOT NULL CHECK (red IN ('GR', 'PR', 'SL', 'OTRA')),
    distancia_km   numeric(6,2) CHECK (distancia_km > 0),
    desnivel_m     integer      CHECK (desnivel_m >= 0),
    dificultad     varchar(10)  CHECK (dificultad IN ('FACIL', 'MODERADA', 'DIFICIL')),
    circular       boolean,
    -- OSM entrega muchas rutas en varios tramos: por eso MultiLineString.
    trazado        extensions.geography(MultiLineString, 4326) NOT NULL,
    fuente         varchar(20)  NOT NULL CHECK (fuente IN ('OSM', 'MANUAL')),
    id_en_fuente   varchar(60),
    creado_en      timestamptz  NOT NULL DEFAULT now(),
    actualizado_en timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ruta_fuente_uk UNIQUE (fuente, id_en_fuente)
);
CREATE INDEX ruta_trazado_gix ON dalevida.ruta USING gist (trazado);

CREATE TABLE dalevida.ruta_municipio (
    ruta_id       uuid       NOT NULL REFERENCES dalevida.ruta (id) ON DELETE CASCADE,
    municipio_ine varchar(5) NOT NULL REFERENCES dalevida.municipio (codigo_ine),
    PRIMARY KEY (ruta_id, municipio_ine)
);

-- ---------- Gestores del panel ----------
-- usuario_id es el "sub" del token de Supabase Auth. Sin clave ajena a auth.users a propósito:
-- así estas migraciones funcionan igual en Supabase, en local y en los tests.
CREATE TABLE dalevida.gestor (
    usuario_id uuid        PRIMARY KEY,
    rol        varchar(20) NOT NULL CHECK (rol IN ('GESTOR_MUNICIPAL', 'ADMIN')),
    activo     boolean     NOT NULL DEFAULT true,
    creado_en  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE dalevida.gestor_municipio (
    usuario_id    uuid       NOT NULL REFERENCES dalevida.gestor (usuario_id) ON DELETE CASCADE,
    municipio_ine varchar(5) NOT NULL REFERENCES dalevida.municipio (codigo_ine),
    PRIMARY KEY (usuario_id, municipio_ine)
);

-- ---------- Trazabilidad ----------
CREATE TABLE dalevida.auditoria (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id uuid        NOT NULL,
    accion     varchar(20) NOT NULL CHECK (accion IN ('CREAR', 'EDITAR', 'OCULTAR', 'ASIGNAR_MUNICIPIO')),
    entidad    varchar(30) NOT NULL,
    entidad_id uuid        NOT NULL,
    antes      jsonb,
    despues    jsonb,
    fecha      timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX auditoria_entidad_idx ON dalevida.auditoria (entidad, entidad_id);

CREATE TABLE dalevida.importacion (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fuente       varchar(20) NOT NULL,
    inicio       timestamptz NOT NULL DEFAULT now(),
    fin          timestamptz,
    estado       varchar(10) NOT NULL CHECK (estado IN ('EN_CURSO', 'OK', 'ERROR', 'ABORTADA')),
    insertados   integer NOT NULL DEFAULT 0,
    actualizados integer NOT NULL DEFAULT 0,
    descartados  integer NOT NULL DEFAULT 0
);

-- ---------- actualizado_en automático ----------
CREATE FUNCTION dalevida.tocar_actualizado_en() RETURNS trigger
    LANGUAGE plpgsql
    SET search_path = ''          -- buena práctica que pide el Security Advisor de Supabase
AS $$
BEGIN
    NEW.actualizado_en := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER lugar_actualizado BEFORE UPDATE ON dalevida.lugar
    FOR EACH ROW EXECUTE FUNCTION dalevida.tocar_actualizado_en();
CREATE TRIGGER ruta_actualizada BEFORE UPDATE ON dalevida.ruta
    FOR EACH ROW EXECUTE FUNCTION dalevida.tocar_actualizado_en();
