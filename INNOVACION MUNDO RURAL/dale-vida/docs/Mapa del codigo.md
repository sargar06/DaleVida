---
tags: [dalevida, codigo]
actualizado: 2026-12-12 (importador de carburantes)
---
# Mapa del código

Qué es cada archivo y para qué sirve, explicado sin rodeos. Si añades o cambias un archivo, actualiza esta nota.
Volver a [[00 Inicio]].

## Cómo viaja una petición

```
Cliente (móvil / panel)
   │  GET /api/v1/lugares?lat=..&lon=..
   ▼
SeguridadConfig ─── ¿ruta permitida? si no → 401
   ▼
o1controller  ── valida los parámetros (si están mal → 400)
   ▼
o3service     ── reglas de negocio (máximo 50, calcular si está abierto…)
   ▼
o4repository  ── habla con la base de datos (JPA o SQL espacial)
   ▼
Supabase / PostGIS (esquema dalevida)
   ▲
o0dto         ── lo que se devuelve: nunca la entidad, siempre un DTO
```

Si algo falla en cualquier punto, `ManejadorGlobalErrores` lo convierte en un error estándar (RFC 9457) sin detalles internos.

---

## backend/ · raíz

| Archivo | Qué es |
| :--- | :--- |
| `pom.xml` | Dependencias (Spring Boot 4.2, PostgreSQL, Flyway, Testcontainers, ArchUnit). Obliga a Java 25, trata los *warnings* como errores y carga Mockito como agente en los tests. |
| `mvnw`, `mvnw.cmd` | Maven incluido: no hay que instalarlo. |
| `nbactions.xml` | Botones Run y Debug de NetBeans: arrancan la API con `spring-boot:run` desde `backend`, para que lea el `.env`. Ver [[dale-vida/README#Abrirlo en NetBeans]]. |
| `.env.example` | Lista de variables que necesita la API, **sin valores**. Se copia como `.env`. |
| `.gitignore` | Impide subir `.env`, certificados y `target/`. |

## config/ · arranque y seguridad

| Archivo | Qué hace |
| :--- | :--- |
| `DaleVidaApplication` | El `main`. Antes de arrancar, registra el comprobador de configuración. |
| `ComprobadorConfiguracion` | Si falta alguna de las 7 variables, la API **no arranca** y dice cuál falta (en vez de un error raro). |
| `DaleVidaProperties` | Nuestra configuración propia (URLs de Supabase Auth y de los importadores), validada al arrancar. |
| `ProgramacionConfig` | Activa las tareas programadas (la importación diaria). |
| `SeguridadConfig` | Quién puede entrar a qué. `GET /api/v1/**` es público. `/api/v1/gestion/**` necesita token de Supabase con MFA. **Todo lo demás, denegado.** Comprueba firma, caducidad, emisor, audiencia y `aal2` del token. |
| `RelojConfig` | Un reloj (`Clock`) inyectable: en los tests se usa una hora fija. |

## o0dto/ · lo que entra y sale

| Archivo | Qué es |
| :--- | :--- |
| `lugares/CategoriaLugar` | Las 15 categorías (FARMACIA, MIRADOR…). Si llega otra, 400. |
| `lugares/EstadoApertura` | ABIERTO, CERRADO o DESCONOCIDO. |
| `lugares/LugarResumenDTO` | Un lugar en la lista «cerca de mí»: nombre, categoría, posición, distancia y estado. |
| `lugares/LugarDetalleDTO` | La ficha completa, con `precios` si es una gasolinera. No incluye campos internos (`version`, `fuente`). |
| `lugares/Combustible` | GASOLINA_95, GASOLINA_98, GASOLEO_A, GASOLEO_B y GLP. |
| `lugares/PrecioCarburanteDTO` | Un precio: combustible, €/litro y fecha. |
| `municipios/MunicipioDTO` | Un municipio del buscador. |

Los DTO tienen un *constructor de conversión* (entidad → DTO), como `EmpleadoDTO` en clase.

## o1controller/ · la puerta

| Archivo | Qué hace |
| :--- | :--- |
| `LugaresController` | `GET /api/v1/lugares` (cercanos) y `GET /api/v1/lugares/{id}` (ficha). Solo valida y llama al servicio. |
| `MunicipiosController` | `GET /api/v1/municipios?q=` (entre 2 y 60 letras). |
| `error/ManejadorGlobalErrores` | Convierte excepciones en respuestas estándar: 400, 404 (`RECURSO_NO_ENCONTRADO`) o 500 (`ERROR_INTERNO`). La traza va al log, nunca al cliente. |

## o3service/ · las reglas

| Archivo | Qué hace |
| :--- | :--- |
| `LugaresService` | Limita a 50 resultados, calcula si cada lugar está abierto y lanza «no encontrado» si el lugar no existe **o está oculto** (misma respuesta en los dos casos). |
| `MunicipiosService` | Busca municipios por nombre (máximo 20), sin distinguir tildes. Escapa `%` y `_` para que no hagan de comodín. |
| `horario/CalculadoraHorario` | Lee horarios de OpenStreetMap (`Mo-Fr 09:00-14:00`, `24/7`…) y dice si está abierto **ahora**. Si no entiende el horario, dice DESCONOCIDO (nunca se inventa un «abierto»). |
| `horario/ZonaHoraria` | Canarias (provincias 35 y 38) usa su hora. El resto, la de Madrid. |
| `importacion/ImportacionCarburantesService` | **El importador.** Descarga las gasolineras de cada provincia, valida cada una, le asigna municipio, comprueba los umbrales de seguridad y lo guarda todo en una transacción. Explicado en [[Importador de carburantes]]. |
| `importacion/ProgramadorImportaciones` | Cuándo se importa: cada día a las 05:30 y, si se pide, al arrancar. |
| `importacion/TraductorHorarioMinetur` | `L-V: 06:00-22:00` → `Mo-Fr 06:00-22:00` (el formato que entiende `CalculadoraHorario`). |
| `importacion/LectorDatosMinetur` | Convierte los textos del Ministerio (`"1,559"`, `"38,98"`, fechas) en datos válidos o los descarta. |
| `importacion/NormalizadorNombres` | `"Bañeza (La)"` → `"la baneza"`: para encontrar el municipio por su nombre. |
| `importacion/ResultadoImportacion` | Cómo ha ido una provincia: OK, ERROR o ABORTADA, y cuántas gasolineras nuevas, actualizadas y descartadas. |

## o4repository/ · la base de datos

| Archivo | Qué hace |
| :--- | :--- |
| `entidades/Lugar`, `Categoria`, `Municipio` | Entidades JPA: una clase por tabla. Solo tienen *getters* (de momento la API solo lee). |
| `entidades/Fuente` | De dónde viene un dato: OSM, MINETUR o MANUAL. |
| `LugarRepository` | Busca un lugar por id **que no esté oculto**, trayendo su categoría y municipio en la misma consulta. |
| `MunicipioRepository` | Busca municipios por nombre, sin tildes, primero los que empiezan por el texto. |
| `consultas/LugaresCercanosConsulta` | La consulta espacial (PostGIS): «lugares a menos de X km, del más cercano al más lejano». SQL con parámetros, nunca texto concatenado. |
| `consultas/PreciosConsulta` | Lee los precios de una gasolinera. |
| `consultas/CarburantesEscritura` | El SQL del importador: buscar municipio (por nombre o el más cercano) y guardar gasolineras y precios **sin pisar lo verificado** por un ayuntamiento. |
| `consultas/ImportacionesRegistro` | Apunta cada importación en la tabla `importacion` (cuándo, cómo acabó, cuántas). |
| `exceptions/NonexistentEntityException` | «No existe». Igual que en Acceso a Datos. |

## o4externo/ · APIs de fuera

Otra fuente de datos, como `o4file` en clase. Solo la puede usar la capa de servicio.

| Archivo | Qué hace |
| :--- | :--- |
| `carburantes/CarburantesCliente` | Llama al servicio del Ministerio. **Solo** a la URL de `application.yml`, con tiempo máximo (10 s conectar, 60 s leer) y tamaño máximo (20 MB). |
| `carburantes/RespuestaCarburantes`, `EstacionCarburantes` | La respuesta del Ministerio tal cual (todo texto; las claves llevan tildes y espacios). |
| `ErrorFuenteExterna` | «El servicio de fuera ha fallado». La importación acaba en ERROR sin tocar nada. |

## resources/ · configuración y base de datos

| Archivo | Qué es |
| :--- | :--- |
| `application.yml` | Configuración. Lee los valores de `.env`. Sin secretos. Errores sin traza; solo `/health` expuesto. |
| `db/migration/V1__esquema.sql` | Crea el esquema `dalevida` y las 10 tablas. PostGIS en el esquema `extensions`, como en Supabase. |
| `db/migration/V2__permisos.sql` | Crea el usuario `dalevida_app` con los permisos **mínimos** y activa RLS en todas las tablas. Quita permisos a `anon` y `authenticated` de Supabase. |
| `db/migration/V3__datos_base.sql` | Las 15 categorías. |
| `db/migration/V4__municipios.sql` | Los 8.140 municipios de España con su código INE y coordenadas. Ver [[Municipios]]. |
| `db/migration/V5__busqueda_sin_tildes.sql` | Función `sin_tildes()` para que «alcazar» encuentre «Alcázar». |

Tablas: [[GUIA_INICIO#3.2 Diagrama]].

## Tests

Se pasan con `./mvnw verify` (129 tests). Los de integración usan una base de datos real temporal (Testcontainers).

| Test | Qué comprueba |
| :--- | :--- |
| `soporte/PruebaIntegracion` | Base común: arranca PostGIS en Docker, aplica las migraciones y unos datos de prueba. |
| `o1controller/LugaresApiTest` | Orden por distancia, radio, filtro por categoría, estado de apertura, 8 casos de entrada mala → 400 sin detalles, oculto = inexistente = mismo 404. |
| `o1controller/MunicipiosApiTest` | Búsqueda sin tildes, municipios reales cargados, que `%`, `_`, `\` y comillas no hacen nada raro, y `q` demasiado corto → 400. |
| `o3service/importacion/ImportacionCarburantesTest` | El importador contra la base de datos real con un Ministerio **falso**: valida y descarta, asigna municipios, guarda precios, no duplica, no pisa lo verificado, se para si desaparecen o se mueven más del 20 %, y registra los errores. |
| `o3service/importacion/TraductorHorarioMineturTest` | 22 casos de horarios del Ministerio, y que la calculadora entiende lo traducido. |
| `o3service/importacion/LectorDatosMineturTest` | Números con coma, precios imposibles, fechas, coordenadas fuera de España y nombres de municipio. |
| `o4externo/carburantes/CarburantesClienteTest` | El cliente contra un servidor falso: lee las claves con tildes, rechaza provincias raras sin llamar a nadie, y trata como error un 500, un HTML o una respuesta enorme. |
| `config/SeguridadTest` | Sin token o con token falso → 401. POST/DELETE en rutas públicas → 401. `/health` no da detalles. Cabeceras de seguridad. |
| `config/ComprobadorConfiguracionTest` | Detecta las variables que faltan. |
| `o4repository/PermisosBaseDatosTest` | Conectado como `dalevida_app`: puede leer, pero **no** puede borrar lugares, tocar la auditoría, crear tablas ni desactivar RLS. |
| `o4repository/CategoriasSincronizadasTest` | El enum `CategoriaLugar` y la tabla `categoria` tienen lo mismo. |
| `o3service/horario/CalculadoraHorarioTest` | 25 casos de horarios. |
| `o3service/horario/ZonaHorariaTest` | Canarias vs. península. |
| `ArquitecturaTest` | Nadie se salta capas (por ejemplo, un controlador no puede usar JPA). |

Datos de prueba (`src/test/resources/db/pruebas/`): municipios ficticios `99001`–`99003` y 5 lugares, uno de ellos oculto. Solo existen en los tests.
`src/test/resources/externo/carburantes-leon.json`: respuesta de ejemplo del Ministerio con 8 gasolineras (5 buenas y 3 con errores a propósito). Está hecha a mano con el formato del servicio: ver [[Importador de carburantes#Limitaciones conocidas]].

## contracts/openapi.yaml

El contrato de la API: rutas, parámetros, respuestas y errores. De aquí se generarán los clientes de C# (Kiota) y Kotlin. **Si cambias un endpoint, cambia primero el contrato.**

## infra/ · base de datos local

| Archivo | Qué es |
| :--- | :--- |
| `compose.local.yaml` | Un PostGIS en Docker, solo accesible desde tu ordenador. |
| `local/20_como_supabase.sh` | Se ejecuta la primera vez: deja PostGIS como en Supabase y crea el usuario `dalevida_app`. |
| `.env.example` | Las dos contraseñas locales que hay que inventar. |

## herramientas/

| Archivo | Qué es |
| :--- | :--- |
| `generar_municipios.py` | Genera `V4__municipios.sql` desde Wikidata. Solo hace falta para actualizar la lista. Ver [[Municipios]]. |

## Fuera de dale-vida/

| Archivo | Qué es |
| :--- | :--- |
| `.github/workflows/dalevida-backend.yml` (raíz del repo) | Pasa los tests en GitHub en cada push. Ver [[Integracion continua]]. |
