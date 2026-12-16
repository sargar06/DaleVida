# ARQUITECTURA · Innovación Mundo Rural «Dale Vida»

Índice de la documentación: [[00 Inicio]]

> Fase 2 de la guía: arquitectura por capas, pila tecnológica y estándares.
> Va con [`SPEC.md`](SPEC.md) (qué hace y qué no), [`SEGURIDAD.md`](SEGURIDAD.md) (cómo se protege) y [`GUIA_INICIO.md`](GUIA_INICIO.md) (cómo empezar paso a paso).

**Decisiones del equipo:**
- Backend en **Java**.
- Cliente de escritorio en **C#**.
- App móvil en **Kotlin / Compose Multiplatform**.
- Base de datos en **Supabase**.
- Estructura **por capas numeradas, la misma de los proyectos de Acceso a Datos** (`o0dto`, `o1controller`, `o2viewmodel`, `o3service`, `o4repository`).

El resto (frameworks y librerías) es una **propuesta** justificada en §8.

---

## 1. Vista general

```
        Ciudadanía (sin cuenta)                      Ayuntamientos (con cuenta)
  ┌──────────────────────────────┐            ┌──────────────────────────────┐
  │ App móvil · Kotlin + CMP     │            │ Panel de gestión · C# WPF    │
  │ Android + iOS · solo lectura │            │ Windows · lectura/escritura  │
  └──────────────┬───────────────┘            └───────┬──────────────┬───────┘
                 │ HTTPS                              │ HTTPS        │ login + MFA
                 ▼                                    ▼              ▼
          ┌──────────────────────────────────────────────┐   ┌─────────────────┐
          │ Proxy inverso (TLS, HSTS, límite de tasa)    │   │ Supabase Auth   │
          └──────────────────────┬───────────────────────┘   │ (emite el JWT)  │
                                 ▼                           └────────┬────────┘
          ┌──────────────────────────────────────────────┐            │ JWKS
          │ API · Java 25 + Spring Boot                  │◀───────────┘
          │ /api/v1 (público)   /api/v1/gestion (JWT)    │
          └──────────┬─────────────────────────┬─────────┘
                     │ JDBC + TLS              │ HTTPS (lista blanca)
                     ▼                         ▼
          ┌─────────────────────────┐  ┌───────────────────────────────┐
          │ Supabase PostgreSQL     │  │ APIs externas                 │
          │ + PostGIS               │  │ Overpass (OSM) · Carburantes  │
          │ esquema privado         │  │ · Wikidata                    │
          │ «dalevida»              │  └───────────────────────────────┘
          └─────────────────────────┘
```

**Reglas de oro:**
1. **Solo la API Java habla con la base de datos.** Ni el móvil ni el panel WPF tocan Supabase directamente (salvo el login del panel). Así toda regla de negocio y de seguridad está en un único sitio.
2. **Nuestras tablas viven en un esquema privado (`dalevida`) que Supabase no publica** en su API automática (Data API / PostgREST). La clave pública de Supabase no da acceso a ningún dato (detalle en SEGURIDAD §9).
3. **La ciudadanía no necesita cuenta.** La autenticación solo existe en el panel de gestión, que usan pocas personas.
4. **La autenticación no se programa a mano**: la hace **Supabase Auth**, con MFA. La API solo **verifica** el token.

---

## 2. Repositorio único (monorepo)

```
dale-vida/
├── contracts/
│   ├── openapi.yaml          Contrato de la API (OpenAPI 3.1): FUENTE DE VERDAD
│   └── .spectral.yaml        Reglas de estilo del contrato
├── backend/                  Java 25 · Spring Boot · Maven
├── desktop/                  C# · .NET 10 · WPF
├── mobile/                   Kotlin Multiplatform · Compose Multiplatform
├── infra/
│   ├── compose.yaml          Proxy + API (la BD la pone Supabase)
│   └── proxy/                Configuración TLS y cabeceras
├── docs/adr/                 Decisiones de arquitectura
├── .github/                  workflows, dependabot.yml, CODEOWNERS, plantilla de PR
├── .editorconfig
├── .gitignore                .env, *.jks, *.keystore, local.properties, bin/, obj/, target/
└── .env.example              Variables necesarias, SIN valores
```

### 2.1 Contract-first: un contrato, tres lenguajes
Con Java, C# y Kotlin a la vez, el mayor riesgo es que cada uno entienda la API de una forma distinta.
1. Cada endpoint se define primero en `contracts/openapi.yaml` y se revisa en un PR.
2. Los clientes C# y Kotlin **generan** sus modelos y llamadas desde el contrato; nadie copia DTOs a mano.
3. En CI, **Spectral** revisa el estilo del contrato y **oasdiff** bloquea los cambios incompatibles que no suban de versión (`/v2`).
4. Un test del backend compara el OpenAPI que expone Spring con el contrato y falla si no coinciden.

---

## 3. La misma estructura por capas en los tres proyectos

Es la de Acceso a Datos. El número indica la **dirección permitida**: una capa solo llama a la de número mayor, nunca al revés ni saltándose una.

| Capa | Acceso a Datos (JavaFX) | API · Java | Panel · C# WPF | Móvil · Kotlin |
| :--- | :--- | :--- | :--- | :--- |
| `o0dto` | `record` que viajan entre capas | `record` de petición/respuesta HTTP | Modelos generados desde el contrato | Modelos generados desde el contrato |
| `o1controller` | Controlador de la FXML | `@RestController` | Vistas XAML (+ *code-behind* mínimo) | `o1ui`: pantallas `@Composable` |
| `o2viewmodel` | ViewModel | *(no existe: una API no tiene pantallas)* | ViewModels (CommunityToolkit.Mvvm) | ViewModels (`StateFlow`) |
| `o3service` | Reglas de negocio, traduce excepciones | Reglas de negocio, transacciones, autorización | Casos de uso; llama a `o4` | Casos de uso; offline-first |
| `o4repository` | JPA (`JpaController`) o JDBC (`JdbcRepository`) | JPA (Spring Data) + JDBC (`JdbcClient`) para PostGIS | Cliente HTTP de **nuestra** API | Ktor (red) + Room (caché local) |
| `o4externo` | *(equivale a `o4file`: otra fuente de datos)* | Clientes de Overpass, Carburantes, Wikidata | — | — |

**Lo que cambia respecto a los proyectos de clase** (y por qué):

| En Acceso a Datos | En Dale Vida | Motivo |
| :--- | :--- | :--- |
| `JPAUtil` singleton con `EntityManagerFactory` | Spring crea y gestiona el `EntityManager` | Una transacción por petición, sin fugas |
| `persistence.xml` con usuario y contraseña | `application.yml` que lee **variables de entorno** | Las credenciales nunca se suben a Git |
| `OperacionesBBDD` con una `Connection` compartida y `synchronized` | *Pool* de conexiones HikariCP | Muchas peticiones a la vez sin bloquearse |
| `JpaController` generado por NetBeans | Interfaces `JpaRepository` de Spring Data | Sin código repetido de CRUD |
| `NonexistentEntityException`, `PreexistingEntityException` | **Se mantienen** en `o4repository/exceptions` | El manejador global las convierte en `404` / `409` |
| EclipseLink | Hibernate (el de Spring Boot) | Viene integrado; las anotaciones `jakarta.persistence` son las mismas |
| DTO con constructor de conversión desde la entidad | **Igual** | Ya era una buena práctica |

---

## 4. Backend · Java

### 4.1 Pila
| Pieza | Elección |
| :--- | :--- |
| Lenguaje | **Java 25 (LTS)** |
| Framework | **Spring Boot 4.x**, Spring MVC, hilos virtuales activados |
| Construcción | **Maven** con Maven Wrapper (`./mvnw`) y plugin *enforcer* |
| Persistencia | **Spring Data JPA** (Hibernate) para CRUD · **`JdbcClient`** para consultas espaciales PostGIS |
| Base de datos | **Supabase PostgreSQL + PostGIS**, esquema `dalevida` |
| Migraciones | **Flyway** (`src/main/resources/db/migration`), con un usuario de BD distinto del de la aplicación |
| Validación | Jakarta Bean Validation en `o0dto` |
| Seguridad | Spring Security **OAuth2 Resource Server**: valida los JWT de Supabase Auth con su JWKS |
| Llamadas a APIs externas | `RestClient` de Spring con *timeouts* |
| Límite de tasa | Bucket4j |
| Calidad | Spotless, Error Prone + NullAway (JSpecify), **ArchUnit** para vigilar las capas |
| Pruebas | JUnit + AssertJ, Testcontainers (imagen `postgis/postgis`), MockRestServiceServer |

### 4.2 Estructura
```
backend/
├── pom.xml
├── .env.example
└── src/
    ├── main/java/es/dalevida/api/
    │   ├── DaleVidaApplication.java       Arranque (equivale al Launcher)
    │   ├── config/                        Seguridad, configuración validada, límite de tasa
    │   ├── o0dto/
    │   │   ├── lugares/                   LugarResumenDTO, LugarDetalleDTO…
    │   │   ├── servicios/                 GasolineraDTO, MasCercanoDTO…
    │   │   ├── turismo/                   RutaResumenDTO, RutaDetalleDTO…
    │   │   └── gestion/                   LugarCrearRequest, LugarEditarRequest…
    │   ├── o1controller/
    │   │   ├── LugaresController.java
    │   │   ├── ServiciosController.java
    │   │   ├── TurismoController.java
    │   │   ├── GestionLugaresController.java
    │   │   └── error/ManejadorGlobalErrores.java
    │   ├── o3service/
    │   │   ├── LugaresService.java
    │   │   ├── ServiciosService.java
    │   │   ├── TurismoService.java
    │   │   ├── GestionLugaresService.java
    │   │   ├── AuditoriaService.java
    │   │   ├── importacion/               ImportacionOsmService, ImportacionCarburantesService
    │   │   └── horario/CalculadoraHorario.java   «abierto ahora»
    │   ├── o4repository/
    │   │   ├── entidades/                 @Entity: Lugar, Municipio, Categoria, Gestor…
    │   │   ├── consultas/                 JdbcClient: LugaresCercanosConsulta, RutasConsulta
    │   │   ├── exceptions/                NonexistentEntityException, PreexistingEntityException
    │   │   ├── LugarRepository.java       interface extends JpaRepository
    │   │   └── …Repository.java
    │   └── o4externo/
    │       ├── overpass/                  OverpassCliente + records de la respuesta
    │       ├── carburantes/               CarburantesCliente + records
    │       └── wikidata/
    ├── main/resources/
    │   ├── application.yml
    │   └── db/migration/                  V1__esquema.sql, V2__permisos.sql, V3__datos_base.sql
    └── test/java/es/dalevida/api/
        ├── ArquitecturaTest.java          Reglas de capas (ArchUnit)
        └── …
```

**Reglas que comprueba `ArquitecturaTest` (si se rompen, CI falla):**
- `o1controller` solo usa `o3service` y `o0dto`. **Nunca** `o4repository`.
- `o3service` solo se usa desde `o1controller`.
- `o4repository` y `o4externo` solo se usan desde `o3service` (y `o0dto` para los constructores de conversión).
- Una entidad `@Entity` **nunca** sale ni entra por un controlador: siempre un `record` de `o0dto`. Así nadie puede colar campos como `verificado` o `version` en una petición.

### 4.3 Estándares de código Java
- `record` para DTOs; constructor de conversión desde la entidad, como en clase.
- Inyección por constructor (atributos `private final`), nunca `@Autowired` en atributos.
- `@Transactional` en `o3service`, nunca en controladores. Lecturas con `readOnly = true`.
- Nulabilidad declarada con JSpecify (`@NullMarked`) y comprobada al compilar con NullAway.
- `Optional` solo como tipo de retorno.
- Fechas `Instant` / `OffsetDateTime`, en UTC en BD y API.
- Formato automático con Spotless: el estilo no se discute en los PR.
- Javadoc en clases públicas, explicando el **porqué**, como en los proyectos de clase.

---

## 5. Panel de gestión · C#

### 5.1 Pila
| Pieza | Elección |
| :--- | :--- |
| Plataforma | **.NET 10 (LTS)** |
| UI | **WPF** + MVVM con **CommunityToolkit.Mvvm** |
| Arranque, DI, configuración, logs | `Microsoft.Extensions.Hosting` (Generic Host) |
| Cliente de nuestra API | Generado desde `openapi.yaml` (Kiota o NSwag) + `IHttpClientFactory` |
| Login | Supabase Auth (correo + contraseña + **TOTP obligatorio**); tokens cifrados con DPAPI |
| Mapa | Mapsui (OpenStreetMap) |
| Pruebas | xUnit v3 + Shouldly · FlaUI para pruebas de interfaz |

> Si se exige multiplataforma: **Avalonia UI** (XAML y MVVM casi idénticos). Si se prefiere web: **Blazor** con renderizado en servidor.

### 5.2 Estructura
```
desktop/
├── DaleVida.Gestion.slnx
├── Directory.Build.props        Nullable, warnings como errores, analizadores
├── Directory.Packages.props     Versiones centralizadas de NuGet
├── src/DaleVida.Gestion/
│   ├── App.xaml(.cs)            Arranque con Generic Host
│   ├── o0dto/                   Modelos generados desde el contrato
│   ├── o1controller/            Vistas XAML: LoginView, LugaresView, EditarLugarView…
│   ├── o2viewmodel/             LoginViewModel, LugaresViewModel…
│   ├── o3service/               LugaresService, SesionService
│   └── o4repository/
│       ├── api/                 Cliente HTTP de la API Dale Vida
│       ├── auth/                Cliente de Supabase Auth
│       └── almacen/             Tokens cifrados con DPAPI
└── tests/DaleVida.Gestion.Tests/
```

### 5.3 Estándares de código C#
- `<Nullable>enable</Nullable>`, `<TreatWarningsAsErrors>true</TreatWarningsAsErrors>`, `<AnalysisLevel>latest-recommended</AnalysisLevel>`.
- `async`/`await` en todas las llamadas de red, con `CancellationToken`. Nunca `.Result` ni `.Wait()`, porque congelan la ventana.
- Las vistas no tienen lógica: todo va en el ViewModel (`[ObservableProperty]`, `[RelayCommand]`).
- `packages.lock.json` + NuGet Audit activado. Formato con `dotnet format`.

---

## 6. App móvil · Kotlin / Compose Multiplatform

### 6.1 Pila
| Pieza | Elección |
| :--- | :--- |
| Lenguaje y UI | Kotlin 2.x · **Compose Multiplatform** (Android + iOS) · Material 3 |
| Arquitectura | MVVM con estado inmutable en `StateFlow` |
| Red | **Ktor Client** + `kotlinx.serialization` |
| Caché offline | **Room** (multiplataforma) |
| Inyección de dependencias | **Koin** |
| Mapa | **MapLibre** (*maplibre-compose*) con teselas de un proveedor que permita uso en apps |
| Calidad y pruebas | detekt, ktlint, `kotlin.test`, Turbine |

> **Riesgo a validar la primera semana:** el mapa en Compose Multiplatform es la pieza menos madura. Si falla, plan B: `expect/actual` con MapLibre nativo en cada plataforma, o solo Android con Jetpack Compose.

### 6.2 Estructura
```
mobile/
├── shared/src/commonMain/kotlin/es/dalevida/
│   ├── o0dto/              Modelos generados desde el contrato
│   ├── o3service/          Casos de uso: abierto ahora, ordenar, offline-first
│   └── o4repository/
│       ├── remoto/         Ktor: API Dale Vida
│       └── local/          Room: lugares, rutas, favoritos
├── composeApp/src/commonMain/kotlin/es/dalevida/
│   ├── o1ui/               mapa/, servicios/, turismo/, comun/
│   └── o2viewmodel/
├── composeApp/src/androidMain/   Permisos, «Cómo llegar» (geo:), «Llamar» (tel:)
├── composeApp/src/iosMain/
└── iosApp/
```
El móvil **no lleva ninguna clave de Supabase**: solo conoce la URL de nuestra API.

---

## 7. API: estándares y endpoints

| Aspecto | Estándar |
| :--- | :--- |
| Contrato | OpenAPI 3.1 |
| Errores | **RFC 9457 Problem Details** (`application/problem+json`) |
| Geometrías | **GeoJSON** (RFC 7946) para trazados de rutas |
| Fechas | ISO 8601 con zona (`2026-12-11T09:00:00Z`) |
| JSON | `camelCase`; recursos en plural y en castellano |
| Versionado | `/api/v1`; un cambio incompatible pasa a `/api/v2` |
| Paginación | Por cursor, con máximo en servidor |
| Caché | `ETag` + `If-None-Match` (ahorra datos móviles en zonas rurales) |
| Escrituras | `ETag` + `If-Match` obligatorio en `PUT`; `412` si otra persona editó antes |
| Límite de tasa | `429` + `Retry-After` |

**Públicos (solo `GET`, sin autenticación):** `/municipios?q=` · `/lugares?lat=&lon=&radioKm=&categoria=&abiertoAhora=` · `/lugares/{id}` · `/servicios/mas-cercanos` · `/gasolineras` · `/rutas` · `/rutas/{id}` · `/rutas/{id}/gpx`

**Gestión (JWT con MFA, rol y municipio comprobados):** `GET /gestion/lugares` · `POST /gestion/lugares` · `PUT /gestion/lugares/{id}` · `POST /gestion/lugares/{id}/ocultar` · `GET /gestion/auditoria?lugarId=`

**Operación:** `/health`

El modelo de datos y el SQL completo están en [`GUIA_INICIO.md`](GUIA_INICIO.md) §3.

---

## 8. Registro de decisiones

| ADR | Decisión | Alternativas | Motivo |
| :--- | :--- | :--- | :--- |
| 001 | Monorepo + contrato OpenAPI como fuente de verdad | Un repo por cliente | Tres lenguajes sin desincronizarse |
| 002 | Spring Boot, monolito por capas | Quarkus, Micronaut, microservicios | Ecosistema y documentación; equipo pequeño |
| 003 | Capas numeradas de Acceso a Datos | Hexagonal, por módulos | El equipo ya la domina; se vigila con ArchUnit |
| 004 | Supabase como PostgreSQL gestionado + PostGIS | BD propia en Docker | Sin mantener servidor; copias incluidas; PostGIS disponible |
| 005 | Esquema privado; solo la API accede a los datos | Clientes contra la Data API de Supabase | Una sola puerta: reglas y auditoría en un sitio |
| 006 | Supabase Auth para gestores | Keycloak, login propio | Viene con Supabase; MFA y JWT con claves asimétricas |
| 007 | WPF para el cliente C# | Avalonia, MAUI, Blazor | Es lo que se imparte; usuario de oficina en Windows |
| 008 | Compose Multiplatform | Solo Android | Android + iOS con un código; revisable si el mapa falla |
| 009 | App ciudadana sin cuentas | Login para favoritos | Menos datos personales y menos superficie de ataque |
| 010 | Datos abiertos importados en el servidor | Llamadas desde la app | Rendimiento, disponibilidad, límites de uso, correcciones manuales |
| 011 | Errores RFC 9457 | Formato propio | Estándar; Spring lo trae de serie |

---

## 9. Integración continua y despliegue

**En cada PR (GitHub Actions):**
1. Contrato: Spectral + oasdiff.
2. Backend: compilar, NullAway, Spotless, tests con Testcontainers, ArchUnit, JaCoCo.
3. Escritorio: `dotnet build` (warnings = error), `dotnet test`, `dotnet format --verify-no-changes`.
4. Móvil: detekt, ktlint, tests de `shared`, build Android.
5. Seguridad: CodeQL (Java/Kotlin y C#), revisión de dependencias, gitleaks, Trivy, SBOM (SEGURIDAD §10).

**Reglas del repositorio:** `main` protegida, PR con una revisión como mínimo, CI en verde, *Conventional Commits*.

**Entornos de Supabase:**
- **Local:** Supabase CLI (`supabase start`) o contenedor `postgis/postgis`.
- **Desarrollo compartido:** proyecto `dalevida-dev`.
- **Producción:** proyecto `dalevida-prod`, en región de la UE.

Las mismas migraciones Flyway se aplican en los tres entornos.
