# GUÍA DE INICIO · Innovación Mundo Rural «Dale Vida»

Índice de la documentación: [[00 Inicio]]

> Cómo montar las bases: proyecto de Supabase, tablas, entidades, la API Java por capas (como en Acceso a Datos) y cómo meter APIs externas.
> Va con [`SPEC.md`](SPEC.md), [`ARQUITECTURA.md`](ARQUITECTURA.md) y [`SEGURIDAD.md`](SEGURIDAD.md). Si algo de aquí contradice a SEGURIDAD.md, manda SEGURIDAD.md.

**Orden recomendado (sprint 0):**
1. Herramientas instaladas (§1).
2. Proyecto de Supabase configurado (§2).
3. Migraciones con las tablas (§3).
4. Esqueleto de la API con sus capas y un primer endpoint funcionando (§4 y §5).
5. Primera API externa importando datos reales (§6).
6. Clientes C# y Kotlin generados desde el contrato (§7).

> Los menús del panel de Supabase cambian de nombre con frecuencia. Si una opción no está donde dice esta guía, buscadla en la documentación actual de Supabase por su nombre.

---

## 1. Herramientas

| Herramienta | Para qué |
| :--- | :--- |
| JDK 25 (Temurin) | Backend |
| IntelliJ IDEA o NetBeans | Backend (Maven Wrapper incluido en el proyecto) |
| Docker Desktop | Testcontainers y base de datos local |
| Supabase CLI (opcional) | Supabase completo en local (`supabase start`) |
| .NET 10 SDK + Visual Studio | Panel WPF |
| Android Studio (+ Xcode en Mac para iOS) | App móvil |
| Gestor de contraseñas compartido (Bitwarden, 1Password…) | Contraseñas de Supabase. **Nunca** por WhatsApp ni en el repositorio |
| gitleaks | *Pre-commit hook* que bloquea commits con secretos |

---

## 2. Proyecto de Supabase

### 2.1 Crear los proyectos
- `dalevida-dev`: desarrollo compartido por el equipo.
- `dalevida-prod`: lo que se enseña en la entrega. Puede esperar.
- **Región de la UE** (por ejemplo, Frankfurt) por RGPD.
- Contraseña de la base de datos **generada** por Supabase y guardada directamente en el gestor de contraseñas.

### 2.2 Cerrar la API automática de Supabase
Supabase publica por defecto las tablas del esquema `public` en su *Data API* (PostgREST). Cualquiera con la clave publicable podría consultarlas. Nosotros no la usamos: solo nuestra API Java toca los datos.
1. **Settings → Data API**: comprobad que `dalevida` **no** está en *Exposed schemas*. Si el panel permite desactivar la Data API por completo, desactivadla.
2. No creéis **ninguna** tabla en `public`.
3. Las migraciones (§3) revocan además los permisos a `anon` y `authenticated` y activan RLS. Es una segunda capa por si alguien publica el esquema por error.

### 2.3 Autenticación (solo para gestores del panel)
En **Authentication**:
- *Allow new users to sign up*: **desactivado**. Los gestores se **invitan** desde *Users → Invite*.
- Solo el proveedor **Email**, con confirmación de correo activada.
- Política de contraseñas: mínimo 12 caracteres con todos los tipos de carácter.
- **MFA → TOTP** activado.
- **JWT Keys**: usar claves **asimétricas** (ES256 o RS256). Anotad las dos URLs, que irán al `.env`:
  - *issuer*: `https://<ref>.supabase.co/auth/v1`
  - JWKS: `https://<ref>.supabase.co/auth/v1/.well-known/jwks.json`

### 2.4 Conexión segura a la base de datos
- **Database → Settings**: activar *Enforce SSL* y descargar el **certificado CA**. Se guarda fuera del repositorio.
- Botón **Connect**: copiar la cadena del **Session pooler** (puerto 5432, funciona con IPv4). Desde Java se usa así:
  ```
  jdbc:postgresql://<host-del-pooler>:5432/postgres?sslmode=verify-full&sslrootcert=<ruta-al-ca>&currentSchema=dalevida,extensions
  ```
  Con el pooler, el usuario lleva el ref del proyecto: `postgres.<ref>` o `dalevida_app.<ref>`.
- Si algún día usáis el *Transaction pooler* (puerto 6543), añadid `&prepareThreshold=0`: ese modo no admite sentencias preparadas del lado del servidor.

### 2.5 Local
- **Opción A**: `supabase init` + `supabase start`. Arranca Supabase completo en Docker; la BD queda en `localhost:54322`.
- **Opción B** (la que usamos): un contenedor `postgis/postgis`, solo base de datos. Es suficiente para la API y es la misma imagen que usan los tests. Ya está preparado en `dale-vida/infra/compose.local.yaml` (pasos en `dale-vida/README.md`).
  - Ojo: esa imagen trae PostGIS instalado en el esquema `public`, y Supabase lo tiene en `extensions`. Un script de arranque (`infra/local/20_como_supabase.sh`) lo quita para que nuestra migración V1 lo instale en `extensions`, igual que en Supabase. Así el mismo SQL vale en los dos sitios.

El login de gestores se prueba contra `dalevida-dev`.

---

## 3. Base de datos: tablas y migraciones

### 3.1 Reglas
- **Flyway es el único que cambia el esquema.** Nada de crear tablas a mano en el panel de Supabase: lo que no está en una migración no existe en los demás entornos.
- Las migraciones están en `backend/src/main/resources/db/migration/` y se llaman `V<número>__<descripcion>.sql`.
- **Una migración aplicada no se edita nunca.** Para cambiar algo se crea la siguiente.
- Las migraciones se ejecutan con el usuario `postgres` (`DB_MIGRATION_USER`). La API funciona con `dalevida_app`, que no puede cambiar el esquema.
- **Nunca** una contraseña dentro de una migración.
- Nombres en `snake_case`, en singular y en castellano. Todo cualificado con el esquema (`dalevida.lugar`, `extensions.geography`).
- Se usa `varchar(n)` con límite real, no `text`: es una validación más y encaja con la validación de esquema de Hibernate.

### 3.2 Diagrama
```
categoria 1───N lugar N───1 municipio 1───N gestor_municipio N───1 gestor
                  │                    │
                  1                    N
                  │                    │
                  N              ruta_municipio N───1 ruta
         precio_carburante

auditoria   (registro inmutable de cambios del panel)
importacion (registro de cada ejecución del importador)
```

### 3.3 `V1__esquema.sql`
```sql
-- En Supabase el esquema "extensions" ya existe; en local/tests lo creamos.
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
    -- La calcula PostgreSQL: Java solo maneja lat/lon.
    ubicacion  extensions.geography(Point, 4326) GENERATED ALWAYS AS (
                   extensions.st_setsrid(extensions.st_makepoint(lon, lat), 4326)::extensions.geography
               ) STORED
);

-- ---------- Lugares (apartados 2 y 6, reutilizable por 3 y 5) ----------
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
-- usuario_id es el "sub" del JWT de Supabase Auth. Sin FK a auth.users a propósito:
-- así las migraciones funcionan igual en Supabase, en local y en los tests.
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
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fuente      varchar(20) NOT NULL,
    inicio      timestamptz NOT NULL DEFAULT now(),
    fin         timestamptz,
    estado      varchar(10) NOT NULL CHECK (estado IN ('EN_CURSO', 'OK', 'ERROR', 'ABORTADA')),
    insertados  integer NOT NULL DEFAULT 0,
    actualizados integer NOT NULL DEFAULT 0,
    descartados integer NOT NULL DEFAULT 0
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
```

### 3.4 `V2__permisos.sql`: mínimo privilegio y RLS
```sql
-- 1) Rol de la aplicación. Se crea SIN login ni contraseña: la contraseña se pone
--    a mano en cada entorno (ver 3.6), nunca en Git.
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
GRANT SELECT                 ON dalevida.categoria, dalevida.municipio           TO dalevida_app;
GRANT SELECT, INSERT, UPDATE ON dalevida.lugar, dalevida.ruta, dalevida.importacion TO dalevida_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON dalevida.precio_carburante, dalevida.ruta_municipio TO dalevida_app;
GRANT SELECT                 ON dalevida.gestor, dalevida.gestor_municipio       TO dalevida_app;
GRANT SELECT, INSERT         ON dalevida.auditoria                               TO dalevida_app;  -- inmutable
GRANT USAGE ON ALL SEQUENCES IN SCHEMA dalevida TO dalevida_app;

-- 4) RLS en TODAS las tablas, con políticas solo para la aplicación.
DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['categoria','municipio','lugar','precio_carburante','ruta',
                             'ruta_municipio','gestor','gestor_municipio','importacion']
    LOOP
        EXECUTE format('ALTER TABLE dalevida.%I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('CREATE POLICY app_acceso ON dalevida.%I FOR ALL TO dalevida_app USING (true) WITH CHECK (true)', t);
    END LOOP;
END $$;

ALTER TABLE dalevida.auditoria ENABLE ROW LEVEL SECURITY;
CREATE POLICY app_leer     ON dalevida.auditoria FOR SELECT TO dalevida_app USING (true);
CREATE POLICY app_insertar ON dalevida.auditoria FOR INSERT TO dalevida_app WITH CHECK (true);
```
Los permisos `GRANT` mandan. RLS es la segunda red: aunque alguien diera permisos de más a `anon`, sin política no vería ninguna fila.

### 3.5 `V3__datos_base.sql`
```sql
INSERT INTO dalevida.categoria (codigo, tipo, nombre, esencial) VALUES
    ('CENTRO_SALUD',      'SERVICIO', 'Centro de salud / consultorio', true),
    ('FARMACIA',          'SERVICIO', 'Farmacia',                      true),
    ('SUPERMERCADO',      'SERVICIO', 'Supermercado / tienda',         true),
    ('GASOLINERA',        'SERVICIO', 'Gasolinera',                    true),
    ('CAJERO',            'SERVICIO', 'Cajero automático',             true),
    ('BANCO',             'SERVICIO', 'Oficina bancaria',              false),
    ('CORREOS',           'SERVICIO', 'Oficina de Correos',            false),
    ('AYUNTAMIENTO',      'SERVICIO', 'Ayuntamiento',                  false),
    ('OFICINA_ADMIN',     'SERVICIO', 'Oficina administrativa',        false),
    ('ALOJAMIENTO_RURAL', 'TURISMO',  'Alojamiento rural',             false),
    ('RESTAURANTE',       'TURISMO',  'Restaurante / bar',             false),
    ('PATRIMONIO',        'TURISMO',  'Patrimonio histórico',          false),
    ('ESPACIO_NATURAL',   'TURISMO',  'Espacio natural',               false),
    ('MIRADOR',           'TURISMO',  'Mirador',                       false),
    ('AREA_RECREATIVA',   'TURISMO',  'Área recreativa',               false);
```
Los apartados 3 y 5 añadirán sus categorías (fontaneros, puntos de recarga, aparcamientos…) con su propia migración. Si necesitan un `tipo` nuevo, la migración amplía también el `CHECK`.

**Municipios:** la lista con código INE sale del INE. Las coordenadas salen del **Nomenclátor Geográfico de Municipios y Entidades de Población del IGN**, que se descarga en CSV. Se cargan con una migración `V4__municipios_piloto.sql` (solo la zona piloto) o con el importador.

### 3.6 Pasos manuales en cada entorno (una sola vez)
En el **SQL Editor** de Supabase, como `postgres`, después de que Flyway haya aplicado V1–V3:
```sql
-- Contraseña generada por el gestor de contraseñas. Borrad después el fragmento del historial del editor.
ALTER ROLE dalevida_app WITH LOGIN PASSWORD '<contraseña-generada>';

-- Primer ADMIN: antes, invitadlo en Authentication → Users y copiad su UUID.
INSERT INTO dalevida.gestor (usuario_id, rol) VALUES ('<uuid-del-usuario>', 'ADMIN');
```
Comprobación final: **Advisors → Security Advisor** sin avisos, y la prueba S-3c de SEGURIDAD.md (la clave publicable no devuelve ningún dato).

---

## 4. Esqueleto de la API (Java)

### 4.1 Crear el proyecto
En [start.spring.io](https://start.spring.io):
- **Proyecto:** Maven · Java 25 · Spring Boot 4.x estable · grupo `es.dalevida` · artefacto `api`.
- **Dependencias:** *Spring Web*, *Spring Data JPA*, *JDBC API*, *PostgreSQL Driver*, *Flyway Migration*, *Validation*, *OAuth2 Resource Server*, *Spring Boot Actuator*, *Testcontainers*.
- **Añadir a mano:**
  - `flyway-database-postgresql`, necesario desde Flyway 10;
  - `archunit-junit5` para las pruebas;
  - Spotless y Error Prone/NullAway como plugins.

Después se crean los paquetes de ARQUITECTURA.md §4.2: `config`, `o0dto`, `o1controller`, `o3service`, `o4repository`, `o4externo`.

### 4.2 Configuración sin secretos y que falla al arrancar si falta algo
`src/main/resources/application.yml`:
```yaml
spring:
  application.name: dalevida-api
  config.import: optional:file:.env[.properties]   # en local lee el .env; en producción no existe
  threads.virtual.enabled: true
  datasource:
    url: ${DB_URL}                 # sin valor por defecto: si falta, NO arranca
    username: ${DB_USER}
    password: ${DB_PASSWORD}
    hikari.maximum-pool-size: 5    # el plan gratuito de Supabase admite pocas conexiones
  flyway:
    user: ${DB_MIGRATION_USER}     # postgres: solo para migrar
    password: ${DB_MIGRATION_PASSWORD}
    schemas: dalevida
  jpa:
    open-in-view: false
    hibernate.ddl-auto: validate   # Hibernate COMPRUEBA las tablas; nunca las crea
  mvc.problemdetails.enabled: true

server:
  shutdown: graceful
  forward-headers-strategy: native
  error:
    include-stacktrace: never
    include-message: never

management:
  endpoints.web:
    base-path: /
    exposure.include: health
  endpoint.health.show-details: never

dalevida:
  supabase-auth-issuer: ${SUPABASE_AUTH_ISSUER}
  supabase-jwks-uri: ${SUPABASE_JWKS_URI}
  importacion:
    overpass-url: https://overpass-api.de/api/interpreter
    carburantes-url: https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes
```

`.env.example`, que se versiona: solo nombres y ejemplos de formato, **ningún valor real**.
```properties
DB_URL=jdbc:postgresql://<host-pooler>:5432/postgres?sslmode=verify-full&sslrootcert=<ruta-ca>&currentSchema=dalevida,extensions
DB_USER=dalevida_app.<ref>
DB_PASSWORD=
DB_MIGRATION_USER=postgres.<ref>
DB_MIGRATION_PASSWORD=
SUPABASE_AUTH_ISSUER=https://<ref>.supabase.co/auth/v1
SUPABASE_JWKS_URI=https://<ref>.supabase.co/auth/v1/.well-known/jwks.json
```

`config/DaleVidaProperties.java`: configuración propia, validada al arrancar.
```java
@Validated
@ConfigurationProperties(prefix = "dalevida")
public record DaleVidaProperties(
        @NotNull URI supabaseAuthIssuer,
        @NotNull URI supabaseJwksUri,
        @Valid @NotNull Importacion importacion) {

    public record Importacion(@NotNull URI overpassUrl, @NotNull URI carburantesUrl) { }
}
```
Se activa con `@ConfigurationPropertiesScan` en `DaleVidaApplication`.

### 4.3 Seguridad: denegar por defecto
`config/SeguridadConfig.java`:
```java
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http
            // API sin cookies (solo "Authorization: Bearer"): CSRF no aplica. Ver SEGURIDAD §9.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/health").permitAll()
                .requestMatchers("/api/v1/gestion/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/v1/**").permitAll()
                .anyRequest().denyAll())                       // todo lo demás: cerrado
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** Verifica los JWT de Supabase Auth: firma asimétrica, emisor, audiencia, caducidad y MFA. */
    @Bean
    JwtDecoder jwtDecoder(DaleVidaProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri(props.supabaseJwksUri().toString())
                .jwsAlgorithms(algs -> {                       // nunca "none" ni HS256
                    algs.add(SignatureAlgorithm.ES256);
                    algs.add(SignatureAlgorithm.RS256);
                })
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ofSeconds(30)),
                new JwtIssuerValidator(props.supabaseAuthIssuer().toString()),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        aud -> aud != null && aud.contains("authenticated")),
                new JwtClaimValidator<String>("aal", "aal2"::equals)));   // MFA obligatorio
        return decoder;
    }
}
```
El **rol y los municipios** del gestor no salen del token: `o3service/GestorActualService` los busca en `gestor` y `gestor_municipio` por el `sub`. Si el gestor no existe o está inactivo, `403`.

---

## 5. Primer flujo completo por capas: «lugares cercanos» y «ficha»

Se construye de abajo arriba, igual que en Acceso a Datos: **o4 → o0 → o3 → o1**.

### 5.1 `o4repository/entidades`: entidades JPA
```java
@Entity
@Table(name = "lugar", schema = "dalevida")
public class Lugar {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_codigo", referencedColumnName = "codigo")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "municipio_ine", referencedColumnName = "codigo_ine")
    private Municipio municipio;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false) private double lat;
    @Column(nullable = false) private double lon;
    // "ubicacion" NO se mapea: la calcula PostgreSQL (columna generada).

    @Column(length = 200) private String direccion;
    @Column(length = 20)  private String telefono;
    @Column(length = 300) private String web;
    @Column(length = 255) private String horario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Fuente fuente;

    @Column(name = "id_en_fuente", length = 60)
    private String idEnFuente;

    private boolean verificado;
    private boolean oculto;

    @Version
    private long version;                          // JPA la sube en cada UPDATE

    @Column(name = "creado_en", insertable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", insertable = false, updatable = false)
    private OffsetDateTime actualizadoEn;

    protected Lugar() { }                          // lo exige JPA

    // Constructor con los campos obligatorios, getters,
    // y métodos de negocio en lugar de setters sueltos:
    // editar(...), ocultar(), marcarVerificado().
}
```
Las demás entidades (`Categoria`, `Municipio`, `Gestor`…) siguen el mismo patrón. Diferencias con lo de clase:
- `@Table` lleva `schema = "dalevida"`.
- No hay `persistence.xml`: Spring encuentra las entidades solo.
- Hay `@Version` para el bloqueo optimista.

### 5.2 `o4repository`: repositorio JPA y consulta espacial con JDBC
```java
public interface LugarRepository extends JpaRepository<Lugar, UUID> {

    Optional<Lugar> findByIdAndOcultoFalse(UUID id);

    /** Para el panel: solo lugares de MIS municipios (anti-IDOR en la propia consulta). */
    Optional<Lugar> findByIdAndMunicipioCodigoIneIn(UUID id, Collection<String> municipios);
}
```

Las búsquedas por distancia usan PostGIS. Van con `JdbcClient`, como `EmpleadosJdbcRepository` en clase: SQL a la vista y **siempre parametrizado**.
```java
@Repository
public class LugaresCercanosConsulta {

    private static final String SQL = """
            SELECT l.id, l.nombre, l.categoria_codigo, l.lat, l.lon, l.horario, l.telefono,
                   extensions.st_distance(l.ubicacion, p.punto) AS distancia_m
            FROM dalevida.lugar l,
                 (SELECT extensions.st_setsrid(extensions.st_makepoint(:lon, :lat), 4326)
                         ::extensions.geography AS punto) p
            WHERE l.oculto = false
              AND (CAST(:categoria AS varchar) IS NULL OR l.categoria_codigo = :categoria)
              AND extensions.st_dwithin(l.ubicacion, p.punto, :radioM)
            ORDER BY distancia_m
            LIMIT :limite
            """;

    private final JdbcClient jdbc;

    public LugaresCercanosConsulta(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<LugarCercanoFila> buscar(double lat, double lon, int radioM,
                                         @Nullable String categoria, int limite) {
        return jdbc.sql(SQL)
                .param("lat", lat).param("lon", lon).param("radioM", radioM)
                .param("categoria", categoria).param("limite", limite)
                .query(LugarCercanoFila.class)     // snake_case → camelCase automático
                .list();
    }

    public record LugarCercanoFila(UUID id, String nombre, String categoriaCodigo, double lat,
                                   double lon, String horario, String telefono, double distanciaM) { }
}
```
`st_dwithin` usa el índice espacial GiST. Así PostgreSQL no calcula la distancia a todos los lugares de España.

`o4repository/exceptions`: las de clase (`NonexistentEntityException`, `PreexistingEntityException`) se reutilizan, pero heredando de **`RuntimeException`** para no arrastrar `throws` por todas las capas. Se añade `ConflictoVersionException` para el `412`.

### 5.3 `o0dto`: lo que entra y lo que sale
```java
/** Respuesta pública. Constructor de conversión desde la fila, como EmpleadoDTO. */
public record LugarResumenDTO(UUID id, String nombre, String categoria,
                              double lat, double lon, int distanciaM, EstadoApertura estado) {

    public LugarResumenDTO(LugarCercanoFila f, EstadoApertura estado) {
        this(f.id(), f.nombre(), f.categoriaCodigo(), f.lat(), f.lon(),
             (int) Math.round(f.distanciaM()), estado);
    }
}

/** Petición del panel: SOLO los campos que un gestor puede tocar. */
public record LugarEditarRequest(
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 200) String direccion,
        @Pattern(regexp = "^\\+?[0-9 ]{6,20}$") String telefono,
        @Size(max = 300) @Pattern(regexp = "^https?://\\S+$") String web,
        @Size(max = 255) String horario) { }      // además, CalculadoraHorario lo valida
```
`verificado`, `version`, `municipio` u `oculto` **no están** en la petición. Por eso no se pueden colar: esto evita la asignación masiva de campos.

### 5.4 `o3service`: reglas de negocio
```java
@Service
@Transactional(readOnly = true)
public class LugaresService {

    private static final int MAXIMO_RESULTADOS = 50;

    private final LugaresCercanosConsulta consulta;
    private final LugarRepository repo;
    private final CalculadoraHorario horario;
    private final Clock reloj;                     // inyectado: se puede fijar en los tests

    // constructor con los cuatro parámetros…

    public List<LugarResumenDTO> cercanos(double lat, double lon, int radioKm, @Nullable Categoria categoria) {
        Instant ahora = reloj.instant();
        return consulta.buscar(lat, lon, radioKm * 1000,
                               categoria == null ? null : categoria.name(), MAXIMO_RESULTADOS)
                .stream()
                .map(f -> new LugarResumenDTO(f, horario.estado(f.horario(), ahora)))
                .toList();
    }

    public LugarDetalleDTO detalle(UUID id) {
        return repo.findByIdAndOcultoFalse(id)
                .map(LugarDetalleDTO::new)
                .orElseThrow(() -> new NonexistentEntityException("lugar"));
    }
}
```
En el servicio de gestión, cada operación:
1. obtiene el gestor actual y sus municipios;
2. busca con `findByIdAndMunicipioCodigoIneIn` (un lugar ajeno da `404`);
3. compara la `version` con la del `If-Match` (si no coincide, `412`);
4. aplica el cambio;
5. llama a `AuditoriaService.registrar(...)` con el antes y el después.

Todo dentro de la **misma transacción**.

### 5.5 `o1controller`: fino, sin lógica
```java
@RestController
@RequestMapping("/api/v1/lugares")
public class LugaresController {   // sin @Validated: Spring 7 valida los parámetros anotados y responde 400 (con @Validated saldría 500)

    private final LugaresService service;

    public LugaresController(LugaresService service) {
        this.service = service;
    }

    @GetMapping
    public List<LugarResumenDTO> cercanos(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int radioKm,
            @RequestParam(required = false) CategoriaLugar categoria) {    // enum: valor raro → 400
        return service.cercanos(lat, lon, radioKm, categoria);
    }

    @GetMapping("/{id}")
    public LugarDetalleDTO detalle(@PathVariable UUID id) {           // no es UUID → 400
        return service.detalle(id);
    }
}
```

`o1controller/error/ManejadorGlobalErrores.java`: todas las respuestas de error con el formato RFC 9457.
```java
@RestControllerAdvice
public class ManejadorGlobalErrores extends ResponseEntityExceptionHandler {   // 400, 405… estándar

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    @ExceptionHandler(NonexistentEntityException.class)
    ProblemDetail noEncontrado() {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "El recurso solicitado no existe.");
        p.setProperty("codigo", "RECURSO_NO_ENCONTRADO");   // mismo cuerpo para ajeno e inexistente
        return p;
    }

    @ExceptionHandler(ConflictoVersionException.class)
    ProblemDetail conflicto() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_FAILED,
                "Otra persona ha modificado este lugar. Recarga antes de guardar.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception ex) {
        log.error("Error no controlado", ex);               // la traza va al log, nunca al cliente
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno.");
    }
}
```

### 5.6 Pruebas mínimas de cada flujo
- **Unitarias** de `CalculadoraHorario`, con `Clock` fijo: abierto, cerrado y sin horario (que debe dar «desconocido»).
- **Integración** con Testcontainers. Imagen `postgis/postgis`, declarada compatible con `postgres`; Flyway aplica V1–V3 solo. A la URL del contenedor se le añade `&currentSchema=dalevida,extensions`.
  - `GET /api/v1/lugares?lat=…&lon=…`: `200`, ordenado por distancia.
  - `lat=200` o `categoria=XXX`: `400` con `application/problem+json`, sin traza.
  - `GET /api/v1/lugares/{uuid-inexistente}`: `404`.
  - `/api/v1/gestion/**` sin token: `401`.
- **Permisos de BD**: un test que conecta como `dalevida_app` e intenta `DELETE FROM dalevida.auditoria`. Debe fallar.
- **`ArquitecturaTest`** (ArchUnit):
  ```java
  @AnalyzeClasses(packages = "es.dalevida.api")
  class ArquitecturaTest {
      @ArchTest
      static final ArchRule capas = layeredArchitecture().consideringOnlyDependenciesInLayers()
              .layer("DTO").definedBy("..o0dto..")
              .layer("Controller").definedBy("..o1controller..")
              .layer("Service").definedBy("..o3service..")
              .layer("Repository").definedBy("..o4repository..")
              .layer("Externo").definedBy("..o4externo..")
              .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
              .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
              .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service", "DTO")
              .whereLayer("Externo").mayOnlyBeAccessedByLayers("Service");
  }
  ```

### 5.7 Receta: añadir un endpoint nuevo
Es la versión API de vuestro «PASOS PARA AÑADIR FUNCIONALIDADES».
1. **Contrato:** añadir la ruta, los parámetros (con sus límites) y las respuestas en `contracts/openapi.yaml`. Se abre un PR.
2. **Base de datos** (si hace falta): nueva migración `V<n>__descripcion.sql`, incluidos los `GRANT` para `dalevida_app` y la política RLS de cada tabla nueva.
3. **`o4repository`:** entidad o columna nueva, método del repositorio o consulta `JdbcClient` parametrizada.
4. **`o0dto`:** `record` de petición con validaciones y `record` de respuesta con su constructor de conversión.
5. **`o3service`:** regla de negocio, transacción, comprobación de municipio si es de gestión y auditoría si escribe.
6. **`o1controller`:** método fino que valida y llama al servicio.
7. **Seguridad:** abrir la ruta en `SeguridadConfig` (sin eso queda `denyAll`).
8. **Pruebas:**
   - caso bueno, `400`, `404`;
   - si es de gestión, además `401`, gestor de otro municipio (`404`) y conflicto de versión (`412`).
9. **Clientes:** regenerar C# y Kotlin (§7).
10. **Revisión:** repasar la *Definición de terminado* de SEGURIDAD.md §14.

---

## 6. Cómo meter una API externa

Las APIs externas viven en **`o4externo/<nombre>`**, al mismo nivel que `o4repository`. Es como `o4file` en clase: otra fuente de datos que solo usa la capa de servicio.

### 6.1 Antes de escribir código
1. **Licencia y condiciones:** ¿se puede reutilizar? ¿hay que citar la fuente? ¿qué límite de peticiones tiene?
2. **Guardar una respuesta real** de ejemplo en `src/test/resources/externo/<nombre>-ejemplo.json`. Sirve para los tests y para ver los nombres exactos de los campos.
3. Añadir la URL base en `application.yml`, en `dalevida.importacion.*`. **Solo** se llama a URLs de esa lista blanca, nunca a una URL que venga de fuera.

### 6.2 Ejemplo: precios de carburantes (Ministerio)
Servicio REST público y sin clave. Endpoint por provincia: `…/PreciosCarburantes/EstacionesTerrestres/FiltroProvincia/{idProvincia}`.

**Records de la respuesta**, en `o4externo/carburantes`. Solo los campos que usamos; el resto se ignora:
```java
@JsonIgnoreProperties(ignoreUnknown = true)
public record RespuestaCarburantes(
        @JsonProperty("Fecha") String fecha,
        @JsonProperty("ListaEESSPrecio") List<EstacionCarburantes> estaciones) { }

@JsonIgnoreProperties(ignoreUnknown = true)
public record EstacionCarburantes(
        @JsonProperty("IDEESS") String id,
        @JsonProperty("Rótulo") String rotulo,
        @JsonProperty("Dirección") String direccion,
        @JsonProperty("Horario") String horario,
        @JsonProperty("Latitud") String latitud,             // viene como "38,985…" (coma decimal)
        @JsonProperty("Longitud (WGS84)") String longitud,
        @JsonProperty("Precio Gasolina 95 E5") String precioGasolina95,
        @JsonProperty("Precio Gasoleo A") String precioGasoleoA) { }
```
Comprobad los nombres exactos con la respuesta guardada: este servicio usa tildes y espacios en las claves.

**Timeouts para todas las llamadas salientes** (`config/HttpClientesConfig.java`). Sin ellos, un servidor externo lento deja colgada nuestra API:
```java
@Configuration
public class HttpClientesConfig {

    @Bean
    RestClientCustomizer timeouts() {
        return builder -> {
            SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
            fabrica.setConnectTimeout(Duration.ofSeconds(5));
            fabrica.setReadTimeout(Duration.ofSeconds(60));
            builder.requestFactory(fabrica);
        };
    }
}
```

**Cliente** (`o4externo/carburantes/CarburantesCliente.java`):
```java
@Component
public class CarburantesCliente {

    private final RestClient http;

    public CarburantesCliente(RestClient.Builder builder, DaleVidaProperties props) {
        this.http = builder
                .baseUrl(props.importacion().carburantesUrl().toString())   // de la lista blanca
                .defaultHeader(HttpHeaders.USER_AGENT, "DaleVida/1.0 (proyecto educativo)")
                .build();
    }

    public RespuestaCarburantes porProvincia(String idProvincia) {
        if (!idProvincia.matches("\\d{2}")) {                // nunca concatenar sin validar
            throw new IllegalArgumentException("Provincia no válida");
        }
        return http.get()
                .uri("/EstacionesTerrestres/FiltroProvincia/{id}", idProvincia)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(RespuestaCarburantes.class);
    }
}
```

**Servicio de importación** (`o3service/importacion/ImportacionCarburantesService.java`):
1. Abre un registro en `importacion` con estado `EN_CURSO`.
2. Llama al cliente y valida **cada** estación con las mismas reglas que una edición del panel:
   - coordenadas dentro de rango;
   - nombre no vacío;
   - precio entre 0 y 10. El texto `"1,559"` se convierte con `new BigDecimal(s.replace(',', '.'))`.

   Lo que no pasa se cuenta como `descartados`.
3. Asigna el municipio por cercanía (consulta PostGIS al municipio más próximo).
4. Traduce el horario del Ministerio (por ejemplo `L-D: 24H`) al formato `opening_hours`. Si no se puede, lo deja vacío y la app muestra «Horario desconocido».
5. Guarda con un *upsert* que **respeta lo verificado**:
   ```sql
   INSERT INTO dalevida.lugar (categoria_codigo, municipio_ine, nombre, lat, lon, direccion, horario, fuente, id_en_fuente)
   VALUES ('GASOLINERA', :municipio, :nombre, :lat, :lon, :direccion, :horario, 'MINETUR', :idFuente)
   ON CONFLICT (fuente, id_en_fuente) DO UPDATE
      SET nombre = EXCLUDED.nombre, lat = EXCLUDED.lat, lon = EXCLUDED.lon,
          direccion = EXCLUDED.direccion, horario = EXCLUDED.horario,
          version = dalevida.lugar.version + 1
    WHERE dalevida.lugar.verificado = false          -- lo corregido por un ayuntamiento no se pisa
   RETURNING id;
   ```
6. Guarda los precios en `precio_carburante` con la fecha de la respuesta.
7. Si cambia más del 20 % de los lugares de un municipio, **aborta** y lo registra como `ABORTADA` (SEGURIDAD §5).
8. Cierra el registro de `importacion` con `OK` o `ERROR`.

Se programa una vez al día con `@Scheduled(cron = "0 30 5 * * *", zone = "Europe/Madrid")` (activando `@EnableScheduling`). Si un día hay varias instancias de la API, se añade ShedLock para que solo importe una.

### 6.3 Ejemplo: OpenStreetMap con Overpass
Se hace igual, pero con un `POST` que envía una consulta en lenguaje Overpass QL (campo de formulario `data`):
```
[out:json][timeout:90];
area["ISO3166-2"="ES-XX"]->.zona;          // código ISO de la provincia piloto
(
  nwr["amenity"="pharmacy"](area.zona);
  nwr["amenity"~"^(clinic|doctors)$"](area.zona);
  nwr["shop"~"^(supermarket|convenience)$"](area.zona);
  nwr["amenity"~"^(bank|atm|post_office|townhall)$"](area.zona);
  nwr["tourism"~"^(guest_house|chalet|hostel|camp_site)$"](area.zona);
  nwr["historic"](area.zona);
);
out center tags;
```
- La consulta es **una plantilla fija** en el código. Solo cambia el código de provincia, validado con una expresión regular.
- `id_en_fuente` = `tipo/id` de OSM (por ejemplo `node/123456`), para que el *upsert* reconozca el mismo elemento al día siguiente.
- Cada etiqueta de OSM (`amenity=pharmacy`…) se traduce a nuestra categoría (`FARMACIA`…) con una tabla en el servicio.
- Overpass es un servicio comunitario: **una** importación diaria por zona, con `User-Agent` identificable. Nada de llamarlo desde la app.
- Las rutas (`relation[route=hiking]`) se piden con `out geom;` y se guardan con `ST_Multi(ST_GeomFromGeoJSON(:geojson))`.
- Atribución obligatoria: «© OpenStreetMap contributors» (licencia ODbL).

### 6.4 Pruebas de una API externa (sin llamar a Internet)
```java
class CarburantesClienteTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final CarburantesCliente cliente = new CarburantesCliente(builder, new DaleVidaProperties(
            URI.create("https://auth.test/auth/v1"), URI.create("https://auth.test/jwks"),
            new DaleVidaProperties.Importacion(URI.create("https://overpass.test"),
                                               URI.create("https://carburantes.test"))));

    @Test
    void lee_estaciones_de_la_respuesta_guardada() {
        servidor.expect(requestTo("https://carburantes.test/EstacionesTerrestres/FiltroProvincia/13"))
                .andRespond(withSuccess(new ClassPathResource("externo/carburantes-ejemplo.json"),
                                        MediaType.APPLICATION_JSON));
        assertThat(cliente.porProvincia("13").estaciones()).isNotEmpty();
    }

    @Test
    void rechaza_provincia_no_valida() {
        assertThatThrownBy(() -> cliente.porProvincia("13/../../x"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
```
Probad también con respuesta vacía, con un error `500` del servicio externo y con datos malformados. La importación debe terminar en `ERROR` sin tocar los datos buenos.

---

## 7. Clientes: cómo consumen nuestra API

**Regla:** ni el panel ni la app escriben a mano los modelos. Se **generan** desde `contracts/openapi.yaml` cada vez que cambia el contrato.

### 7.1 Panel WPF (C#)
- Generar el cliente con Kiota, por ejemplo:
  ```bash
  kiota generate -l CSharp -d ../contracts/openapi.yaml -c DaleVidaApiCliente -n DaleVida.Gestion.o4repository.api -o src/DaleVida.Gestion/o4repository/api
  ```
- `o4repository/auth/SupabaseAuthCliente`:
  - login con correo y contraseña contra `/auth/v1/token?grant_type=password`, enviando la **clave publicable** en la cabecera `apikey`;
  - después, el reto TOTP (`/auth/v1/factors/{id}/challenge` y `/verify`) para obtener el token `aal2`.
- `o4repository/almacen/AlmacenTokens`: guarda los tokens cifrados con DPAPI y renueva el de acceso con `grant_type=refresh_token` antes de que caduque.
- Un `DelegatingHandler` añade `Authorization: Bearer …` a las llamadas a `/api/v1/gestion/**`.
- `o3service` traduce los `ProblemDetail` de la API a mensajes para el usuario:
  - `412`: «Otra persona ha cambiado este lugar»;
  - `404`: «No existe o no tienes acceso».
- La URL de la API y la clave publicable van en `appsettings.json`. **Ninguna** otra clave de Supabase va en el panel.

### 7.2 App móvil (Kotlin Multiplatform)
- Cliente generado con el plugin Gradle de **OpenAPI Generator** (`generatorName = "kotlin"`, `library = "multiplatform"`, basado en Ktor). Alternativa: Ktor escrito a mano usando solo los modelos generados.
- `o4repository/remoto`: llamadas a la API. `o4repository/local`: Room.
- `o3service`: decide **caché primero**. Muestra lo guardado, pide a la red con `If-None-Match` y, si hay cambios, actualiza Room.
- Antes de enviar coordenadas las **redondea a 3 decimales** (SEGURIDAD §7).
- La app **no lleva claves**: solo la URL de la API, que es pública.

---

## 8. Lista de comprobación del sprint 0

Estado al día y tareas manuales: [[Pendientes]] y [[Pasos para el equipo]].

- [ ] Repositorio `dale-vida` creado con la estructura de ARQUITECTURA §2, `.gitignore` y `.env.example`.
- [ ] gitleaks como *pre-commit* en los ordenadores de los tres.
- [ ] `main` protegida y CI básica (build y tests de backend).
- [ ] Proyecto `dalevida-dev` en Supabase con la configuración de §2 (Data API cerrada, Auth sin registro público, MFA, claves asimétricas, SSL obligatorio).
- [ ] Migraciones V1–V3 aplicadas por Flyway; pasos manuales de §3.6 hechos; Security Advisor limpio.
- [x] La API arranca solo con el `.env` completo y **no arranca** si falta una variable (prueba S-1).
- [x] `GET /api/v1/lugares` y `GET /api/v1/lugares/{id}` funcionando con tests y `ArquitecturaTest` en verde.
- [ ] Importación de carburantes de la provincia piloto funcionando, con su test.
- [ ] Contrato `openapi.yaml` v1 aprobado; clientes C# y Kotlin generados y llamando a `/api/v1/lugares`.
- [ ] Prueba S-3c superada: la clave publicable de Supabase no devuelve ningún dato.
