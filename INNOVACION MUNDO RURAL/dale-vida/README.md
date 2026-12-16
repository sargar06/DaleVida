# Dale Vida · código

Código del proyecto «Innovación Mundo Rural – Dale Vida» (apartados 2 *Servicios cercanos* y 6 *Turismo*).
Índice de toda la documentación: [[00 Inicio]].

```
dale-vida/
├── backend/      API REST en Java 25 + Spring Boot 4 (por capas, como en Acceso a Datos)
├── contracts/    openapi.yaml: el contrato que siguen la API, el panel C# y la app móvil
├── infra/        Base de datos local con Docker (PostGIS, igual que Supabase)
└── docs/         Notas de Obsidian: mapa del código, decisiones, pasos manuales, pendientes
```

Qué hace cada archivo: [[Mapa del codigo]].

---

## Arrancar la API en tu ordenador (primera vez)

### 1. Instala
- **JDK 25** (Temurin, de adoptium.net). Comprueba con `java -version`.
- **Docker Desktop**, abierto.
- Nada más: Maven viene incluido (`mvnw`).

### 2. Base de datos local
En la carpeta `infra`:
1. Copia `.env.example` como `.env`.
2. Inventa dos contraseñas y escríbelas en `.env` (`LOCAL_DB_PASSWORD` y `LOCAL_APP_PASSWORD`).
3. Arranca la base de datos:

```bash
docker compose -f compose.local.yaml up -d
```

Solo escucha en tu propio ordenador (`127.0.0.1:5432`).

### 3. Configura la API
En la carpeta `backend`:
1. Copia `.env.example` como `.env`.
2. Rellénalo así, con las contraseñas del paso 2:

```properties
DB_URL=jdbc:postgresql://localhost:5432/dalevida?currentSchema=dalevida,extensions
DB_USER=dalevida_app
DB_PASSWORD=<tu LOCAL_APP_PASSWORD>
DB_MIGRATION_USER=postgres
DB_MIGRATION_PASSWORD=<tu LOCAL_DB_PASSWORD>
SUPABASE_AUTH_ISSUER=https://<ref>.supabase.co/auth/v1
SUPABASE_JWKS_URI=https://<ref>.supabase.co/auth/v1/.well-known/jwks.json
```

Si aún no hay proyecto de Supabase, pon en las dos últimas cualquier URL (por ejemplo `https://pendiente.invalid/auth/v1`). La parte pública funciona igual; solo fallará el login de gestores, que todavía no existe.

> Los dos `.env` **no se suben nunca a Git** (están en `.gitignore`). Las contraseñas reales de Supabase van en el gestor de contraseñas del equipo.

### 4. Arranca
Desde la carpeta `backend`. En Windows:

```bash
mvnw.cmd spring-boot:run
```

En Mac o Linux:

```bash
./mvnw spring-boot:run
```

Al arrancar, Flyway crea las tablas solo (migraciones V1–V3). Prueba en el navegador:
- http://localhost:8080/health → `{"status":"UP"}`
- http://localhost:8080/api/v1/municipios?q=alcazar → municipios reales (están los 8.140 de España)
- http://localhost:8080/api/v1/lugares?lat=40.4&lon=-3.7 → `[]` hasta que importes gasolineras (ver abajo)
- http://localhost:8080/api/v1/lugares?lat=999&lon=0 → error 400 en formato estándar

Para ver **gasolineras reales con sus precios**, sigue [[Importador de carburantes#Cómo probarlo en tu ordenador con datos reales]].

Si falta alguna variable en el `.env`, la API **no arranca** y te dice exactamente cuál falta. Es a propósito: ver [[Decisiones]] (D-07).

### 5. Pasa los tests
Con Docker abierto, desde `backend`:

```bash
./mvnw verify
```

En Windows, `mvnw.cmd verify`. Levanta una base de datos temporal, pasa los **129 tests** y la borra. Tarda 1–2 minutos. Qué comprueba cada test: [[Mapa del codigo#Tests]].

---

## Abrirlo en NetBeans
Es un proyecto Maven normal, como los de Acceso a Datos. Antes, haz los pasos 1–3 de arriba: JDK, Docker y los dos `.env`.

1. **NetBeans 27 o posterior.** Las versiones anteriores no entienden Java 25.
2. **Registra el JDK 25:** *Tools → Java Platforms → Add Platform…* y elige la carpeta del JDK 25.
3. **Abre el proyecto:** *File → Open Project…* y elige la carpeta **`dale-vida/backend`**, la que tiene el `pom.xml` (sale con el icono de Maven). No abras `dale-vida` ni la raíz del repo.
4. **Usa el JDK 25 en el proyecto:** clic derecho en el proyecto → *Properties → Build → Compile → Java Platform* → JDK 25.
5. **La primera vez:** clic derecho → *Build with Dependencies*. Descarga las librerías y tarda unos minutos.
6. **Arrancar:** botón **Run** (F6). Ya está configurado (archivo `nbactions.xml`) para lanzar `spring-boot:run` desde `backend`, así que lee el `.env` solo. Cuando en la consola salga `Started DaleVidaApplication`, abre http://localhost:8080/health.
7. **Depurar con puntos de ruptura:** botón **Debug** (Ctrl+F5). Pon el punto de ruptura, por ejemplo en `LugaresService.cercanos`, y llama a la URL desde el navegador.
8. **Tests:** clic derecho → *Test* (Alt+F6), con Docker Desktop abierto. Un test suelto: clic derecho en el archivo → *Test File*.
9. **Parar la API:** el cuadrado rojo de la consola (*Output*).

Si algo falla:
- **«La API NO arranca: faltan variables…»:** falta el `.env` en `backend` o le falta algún valor. En la pestaña *Files* (no en *Projects*) se ve si el archivo está.
- **«Rule 0 … RequireJavaVersion failed»:** NetBeans está usando un JDK anterior al 25. Repite los pasos 2 y 4. Si sigue fallando, mira en *Tools → Options → Java → Maven* qué JDK usa Maven.
- **Muchos tests con `Errors` (por ejemplo `Tests run: 129, Errors: 45`) y el mensaje «Los tests de integracion necesitan Docker y NO lo encuentran»:** los 45 tests de integración no encuentran Docker. Los demás no lo necesitan, y por eso pasan. Para arreglarlo:
  1. Abre Docker Desktop y espera a que ponga *Engine running*.
  2. Comprueba que está en modo *Linux containers*: en el icono de la ballena no debe salir «Switch to Linux containers».
  3. En una terminal, `docker info` debe responder sin error.
  4. Vuelve a lanzar los tests.
  
  La primera vez tardan más, porque Docker descarga la imagen `postgis/postgis` (unos 400 MB).
- **`Port 8080 was already in use`:** la API ya estaba arrancada (en otra consola o en otra ventana de NetBeans). Párala primero.

---

## Apagar o reiniciar la base de datos local
Desde `infra`. Apagar (se conservan los datos):

```bash
docker compose -f compose.local.yaml down
```

Borrarlo todo y empezar de cero (también hace falta si cambias las contraseñas de `infra/.env`):

```bash
docker compose -f compose.local.yaml down -v
```

---

## Reglas rápidas para tocar el código
1. Cada capa solo habla con la de debajo: `o1controller` → `o3service` → `o4repository`. Un test (`ArquitecturaTest`) falla si alguien se lo salta.
2. **Nunca** se devuelve una entidad JPA: siempre un DTO de `o0dto`.
3. Para cambiar la base de datos, **nueva** migración `V4__...sql`. Nunca se edita una ya aplicada.
4. Endpoint nuevo: primero en `contracts/openapi.yaml`, luego el código, luego su test.
5. Ningún secreto en el código ni en Git.
6. Al terminar una tarea: nota en la bitácora ([[00 Inicio#Bitácora]]).
