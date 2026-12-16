-- =====================================================================
--  01 · TABLAS del proyecto base de Dale Vida
--
--  Dónde se ejecuta: Supabase > SQL Editor (o lo ejecuta Docker solo).
--  Se puede ejecutar varias veces: "IF NOT EXISTS" no rompe nada.
--
--  Esquema propio "dalevida_base" (no "public"):
--    - Supabase solo publica en su API web el esquema "public".
--      Nuestro esquema NO sale en esa API: solo se entra con JDBC
--      y con el usuario de la aplicación (ver 02_seguridad.sql).
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS dalevida_base;

-- ---------------------------------------------------------------------
--  MUNICIPIOS  (equivale a "departamentos" del ejemplo de clase)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dalevida_base.municipios (
    -- Código del INE: 5 cifras (2 de provincia + 3 de municipio). Ej: 24089 = León
    codigo_ine  CHAR(5)      NOT NULL,
    nombre      VARCHAR(100) NOT NULL,
    provincia   VARCHAR(50)  NOT NULL,

    CONSTRAINT pk_municipios PRIMARY KEY (codigo_ine),
    CONSTRAINT ck_municipios_codigo    CHECK (codigo_ine ~ '^[0-9]{5}$'),
    CONSTRAINT ck_municipios_nombre    CHECK (length(trim(nombre)) > 0),
    CONSTRAINT ck_municipios_provincia CHECK (length(trim(provincia)) > 0)
);

-- ---------------------------------------------------------------------
--  LUGARES  (equivale a "empleados": cada lugar pertenece a un municipio)
--
--  Un "lugar" es cualquier cosa que se pueda encontrar en el pueblo:
--    - Apartado 2, Servicios cercanos: farmacia, centro de salud, cajero...
--    - Apartado 6, Turismo: alojamiento, restaurante, monumento, ruta...
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dalevida_base.lugares (
    -- La base de datos pone el número sola (1, 2, 3...). No lo escribe nadie a mano.
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    nombre      VARCHAR(120) NOT NULL,
    categoria   VARCHAR(20)  NOT NULL,
    codigo_ine  CHAR(5)      NOT NULL,
    direccion   VARCHAR(200),
    telefono    VARCHAR(20),
    horario     VARCHAR(200),
    latitud     NUMERIC(8, 6),
    longitud    NUMERIC(9, 6),
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_lugares PRIMARY KEY (id),

    -- Clave foránea: no se puede guardar un lugar de un municipio que no existe,
    -- ni borrar un municipio que todavía tiene lugares.
    CONSTRAINT fk_lugares_municipio
        FOREIGN KEY (codigo_ine) REFERENCES dalevida_base.municipios (codigo_ine),

    -- Las mismas reglas que comprueba LugaresService en Java.
    -- Están también aquí por si alguien entra por otro camino (defensa en profundidad).
    CONSTRAINT ck_lugares_nombre    CHECK (length(trim(nombre)) > 0),
    CONSTRAINT ck_lugares_categoria CHECK (categoria IN (
        'FARMACIA', 'CENTRO_SALUD', 'CAJERO', 'GASOLINERA', 'TIENDA', 'CORREOS',
        'ALOJAMIENTO', 'RESTAURANTE', 'MONUMENTO', 'MUSEO', 'RUTA', 'MIRADOR')),
    CONSTRAINT ck_lugares_telefono  CHECK (telefono ~ '^[0-9 +]{9,20}$'),
    -- España, con Canarias incluida
    CONSTRAINT ck_lugares_latitud   CHECK (latitud  BETWEEN 27 AND 44),
    CONSTRAINT ck_lugares_longitud  CHECK (longitud BETWEEN -19 AND 5),
    -- O las dos coordenadas o ninguna
    CONSTRAINT ck_lugares_coordenadas CHECK ((latitud IS NULL) = (longitud IS NULL))
);

-- Índice para que buscar los lugares de un municipio sea rápido.
CREATE INDEX IF NOT EXISTS ix_lugares_codigo_ine ON dalevida_base.lugares (codigo_ine);
