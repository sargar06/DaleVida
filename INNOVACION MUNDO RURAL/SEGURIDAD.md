# SEGURIDAD · Innovación Mundo Rural «Dale Vida»

Índice de la documentación: [[00 Inicio]]

> Requisitos de seguridad obligatorios. Complementa a [`SPEC.md`](SPEC.md) y [`ARQUITECTURA.md`](ARQUITECTURA.md).
> Ningún bloque de código se aprueba si incumple este documento.

---

## 0. Qué significa «seguridad de hierro» aquí

No existe software invulnerable. «De hierro» se traduce en tres compromisos medibles:

1. **Nivel objetivo:** cumplir **OWASP ASVS 5.0 nivel 2** en la API y el panel de gestión, y **OWASP MASVS** (perfil L1) en la app móvil. Revisión contra el **OWASP Top 10** antes de cada entrega.
2. **Superficie mínima:** lo que no existe no se puede atacar. Por eso la app ciudadana no tiene cuentas, no hay subida de archivos y la API pública es de solo lectura (SPEC §2).
3. **Defensa en profundidad:** cada control importante tiene al menos dos capas (por ejemplo, autorización en el endpoint **y** en la consulta SQL).

---

## 1. Modelo de amenazas (resumen STRIDE)

| Activo | Amenaza | Ejemplo concreto | Control principal |
| :--- | :--- | :--- | :--- |
| Cuentas de gestores | Suplantación | Robo de contraseña de un trabajador municipal | Supabase Auth con MFA obligatorio comprobado en la API (§2) |
| Base de datos | Divulgación / manipulación | Alguien usa la clave pública de Supabase para leer o escribir tablas | Esquema privado no publicado, permisos revocados y RLS (§9) |
| Datos de lugares | Manipulación | Un gestor de un pueblo edita la farmacia de otro (IDOR) | Filtro por municipio en cada consulta + `404` (§3) |
| Datos de lugares | Manipulación | Vandalismo en OSM que llega por la importación | Lo verificado no se sobrescribe; validación de lo importado (§5) |
| Datos de lugares | Repudio | «Yo no cambié ese horario» | Auditoría inmutable de toda escritura (§8) |
| Ubicación del usuario | Divulgación | Coordenadas exactas en logs | Redondeo en el móvil y prohibición de registrarlas (§7) |
| API pública | Denegación de servicio | Bot que descarga toda la base de datos | Límite de tasa por IP real, radios y páginas acotados (§4) |
| Infraestructura | Elevación de privilegios | RCE en una dependencia | Contenedor sin root y solo lectura, dependencias vigiladas (§9, §10) |
| Código y secretos | Divulgación | Contraseña de BD subida a Git | `.env` ignorado, gitleaks en CI y en *pre-commit* (§6) |

---

## 2. Identidad y autenticación

**Nadie del equipo programa un login.** Se usa **Supabase Auth**. La API Java no gestiona contraseñas: solo **verifica** el JWT que emite Supabase.

**Configuración de Supabase Auth (panel de Supabase → Authentication):**
| Control | Configuración |
| :--- | :--- |
| Registro público | **Desactivado** (*Allow new users to sign up* = off). Los gestores los **invita** un ADMIN desde el panel de Supabase |
| Proveedores | Solo correo + contraseña. Sin inicio de sesión anónimo ni proveedores sociales |
| Contraseñas | Longitud mínima 12, con mayúsculas, minúsculas, dígitos y símbolos. Protección contra contraseñas filtradas si el plan lo permite |
| Segundo factor | **TOTP obligatorio** para todos los gestores; la API lo exige (ver abajo) |
| Firma del JWT | **Claves asimétricas** (ES256 o RS256) en *JWT Keys*. El secreto compartido HS256 heredado no se usa |
| Duración del token de acceso | 5–15 minutos |
| Tokens de refresco | Rotación activada (es el valor por defecto); se revocan al cerrar sesión |
| Límites de tasa y CAPTCHA | Los de Supabase activos; CAPTCHA (Turnstile/hCaptcha) en el login si hay abuso |
| Confirmación de correo | Activada |

**Panel WPF:**
- Login contra Supabase Auth (`/auth/v1/token`) con la **clave publicable**. Es pública por diseño y no da acceso a datos porque nuestras tablas no están publicadas (§9).
- Después del login, desafío TOTP (`/auth/v1/factors/{id}/challenge` y `/verify`) para obtener una sesión de nivel **`aal2`**.
- Tokens guardados cifrados con **DPAPI** (`ProtectedData`, ámbito usuario actual). Nunca en texto plano ni en `App.config`.
- Al cerrar sesión: `logout` en Supabase (revoca el refresco) y borrado del almacén local.
- La **clave secreta** de Supabase (`sb_secret_…` / `service_role`) **no aparece nunca** en el panel, en el móvil ni en la API.

**Validación del JWT en la API (Spring Security Resource Server):**
- Claves públicas desde el **JWKS** de Supabase (`https://<proyecto>.supabase.co/auth/v1/.well-known/jwks.json`), cacheadas y con rotación.
- Algoritmo **fijado** a los asimétricos; se rechazan `none` y HS256.
- Se comprueban `iss` (`https://<proyecto>.supabase.co/auth/v1`), `aud` (`authenticated`), `exp` y `nbf`, con 30 s de tolerancia de reloj como máximo.
- En `/api/v1/gestion/**` se exige además **`aal` = `aal2`**: sin MFA completado, `401`.
- **Rol y municipios salen de nuestras tablas** (`gestor`, `gestor_municipio`), buscadas por el `sub` del token. Nunca de `user_metadata`: la propia persona usuaria puede editarlo.

---

## 3. Autorización

- **Denegar por defecto:** la cadena de filtros termina en `anyRequest().denyAll()`. Cada ruta se abre explícitamente:
  - `GET /api/v1/**` público, excepto `/api/v1/gestion/**`;
  - `/api/v1/gestion/**` exige JWT válido y rol `GESTOR_MUNICIPAL` o `ADMIN`;
  - cualquier otro método o ruta: denegado.
- **Aislamiento por municipio (anti-IDOR), en dos capas:**
  1. El caso de uso recibe el usuario autenticado y comprueba la asignación.
  2. La consulta SQL incluye siempre el filtro: `WHERE id = :id AND municipio_id IN (:municipiosDelGestor)`.
- **Un recurso ajeno devuelve `404`**, idéntico al de un recurso inexistente (mismo cuerpo, mismo tiempo de respuesta aproximado). Nunca `403` revelando que existe.
- `ADMIN` (equipo del proyecto) es el único rol que asigna municipios a gestores, y esa operación también queda auditada.
- Principio de mínimo privilegio también en la BD (§9).

---

## 4. Frontera de entrada (zero-trust)

| Entrada | Regla |
| :--- | :--- |
| `lat` / `lon` | Numéricos, `[-90, 90]` y `[-180, 180]` |
| `radioKm` | Entero `1..50` |
| `categoria`, `dificultad`, `combustible`, `orden` | Lista cerrada (`enum`); cualquier otro valor ⇒ `400` |
| Identificadores | UUID bien formado ⇒ si no, `400` **antes** de tocar la BD |
| `limite` (paginación) | `1..100`; el servidor fija el máximo |
| Texto libre (`q`, nombre, dirección) | Longitud máxima (p. ej. 120), normalización Unicode NFC, sin caracteres de control |
| `telefono` | Formato E.164 o nacional válido |
| `web` | URL absoluta con esquema **solo `https` o `http`**. Se rechazan `javascript:`, `intent:`, `file:`, `data:` (los clientes la abren al pulsar) |
| `horario` | Debe pasar el analizador `opening_hours`; si no, `400` |
| Cuerpo JSON | Tamaño máximo 64 KB; campos desconocidos ⇒ `400` (`FAIL_ON_UNKNOWN_PROPERTIES`) |

Además:
- **Todas** las consultas parametrizadas (JPA o `:param`). Prohibido concatenar SQL: lo vigila CodeQL y la revisión de PR.
- Sin subida de archivos en el alcance actual. Si algún día se añade: tamaño máximo en el proxy, comprobación de *magic bytes*, nombre UUID generado en servidor, almacenamiento fuera del contenedor (guía, fase 3).
- **Manejador global de errores** (`@RestControllerAdvice`): toda excepción no prevista ⇒ `500` con Problem Details genérico y un `traceId`; la traza solo va al log interno.
- `server.error.include-stacktrace=never`, `include-message=never`.

---

## 5. Datos externos (importador)

Los datos de OSM, Wikidata o el Ministerio **también son entrada hostil**.
- **Lista blanca de destinos**: el importador solo conecta con URLs fijas en configuración. Ningún parámetro externo decide a qué host se llama (evita SSRF).
- *Timeouts* de conexión y lectura, tamaño máximo de respuesta y número máximo de elementos por importación.
- Cada registro importado pasa **las mismas validaciones** que una escritura del panel (§4). Lo que no las pasa se descarta y se registra.
- Lo marcado como `verificado` por un ayuntamiento nunca se sobrescribe.
- Si una importación cambia más de un umbral (p. ej. 20 % de los lugares de un municipio), se detiene y avisa: puede ser vandalismo o un fallo de la fuente.

---

## 6. Secretos y configuración

- `.env` en `.gitignore`; `.env.example` versionado **sin valores**.
- **Fail-fast:** `@ConfigurationProperties` + `@Validated`. Si falta `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_MIGRATION_USER`, `DB_MIGRATION_PASSWORD`, `SUPABASE_AUTH_ISSUER` o `SUPABASE_JWKS_URI`, o tienen formato inválido, la aplicación **no arranca** y dice qué falta.
- Ningún valor por defecto para secretos. Ninguna credencial en código, en `application.yml`, en `persistence.xml` ni en los *workflows*. (En los proyectos de clase, `OperacionesBBDD` tenía usuario y contraseña escritos en el código: aquí está prohibido.)
- La contraseña de `postgres` de Supabase solo la conoce quien administra el proyecto, guardada en un gestor de contraseñas. La API usa su propio rol con permisos mínimos (§9).
- En producción, secretos inyectados por la plataforma o como *Docker secrets*; distintos en cada entorno.
- **gitleaks** en CI y como *pre-commit hook* local.
- Ni la app móvil ni el panel WPF contienen secretos: el móvil no necesita ninguno y el panel solo lleva la clave publicable de Supabase, que es pública por diseño.
- Si un secreto llega a Git: se considera comprometido, **se rota** y luego se limpia. Borrar el commit no basta.

---

## 7. Privacidad (RGPD / LOPDGDD)

- **Minimización:** la app móvil **redondea las coordenadas a 3 decimales (~100 m)** antes de enviarlas. Para buscar la farmacia más cercana no hace falta más precisión.
- Permiso de ubicación **aproximada** por defecto y solo «mientras se usa la app». Alternativa sin permiso: elegir el municipio de una lista.
- La API **no registra coordenadas** en logs ni métricas.
- Sin analítica de terceros ni SDK publicitarios en la app.
- Datos personales que sí se tratan: los de los gestores (correo, en Supabase Auth) y la auditoría. Retención de la auditoría definida (p. ej. 2 años) y documentada.
- Política de privacidad accesible desde la app y el panel.

---

## 8. Registro, auditoría y monitorización

- Logs **estructurados en JSON** con `traceId` para seguir una petición de punta a punta.
- **Nunca** en logs: tokens, cabeceras `Authorization`, contraseñas, coordenadas, cuerpos completos de petición.
- **Auditoría de negocio** (tabla `Auditoria`): quién, qué, cuándo, valor anterior y nuevo, en toda escritura del panel. La aplicación solo puede insertar en esa tabla, nunca actualizar ni borrar (permisos de BD).
- Eventos de seguridad registrados y alertables: picos de `401`/`403`/`404` en gestión, `429` repetidos, errores de validación de JWT, cambios de asignación de municipios.

---

## 9. Plataforma y despliegue

**Contenedores (guía, fase 5):**
- Build **multietapa**: la imagen final solo lleva el JRE y el `.jar`.
- `.dockerignore` excluye `.git`, `.env`, `target/`, `node_modules/`, IDE.
- Usuario **sin privilegios**, sistema de archivos **de solo lectura**, `no-new-privileges`, todas las *capabilities* eliminadas, límites de CPU y memoria.
- La JVM es el **proceso principal (PID 1)** y recibe `SIGTERM`; `server.shutdown=graceful`.
- Imágenes escaneadas con **Trivy**; fallo de CI con vulnerabilidades críticas corregibles.

**Red y transporte:**
- Solo el proxy expone puertos (443, y 80 solo para redirigir). La API solo es accesible a través del proxy; la BD es Supabase, con conexión TLS y restricción de IP.
- **TLS 1.3** (1.2 como mínimo) con certificados automáticos.
- Cabeceras: `Strict-Transport-Security` (con `includeSubDomains`), `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store` en `/gestion`.
- **Proxy de confianza:** `server.forward-headers-strategy` activado y lista explícita de proxies internos de confianza. Así el límite de tasa ve la IP real del cliente y no la del proxy (guía, fase 6).
- **CORS cerrado**: ningún navegador consume la API (los clientes son nativos), así que no se permite ningún origen.
- **CSRF desactivado de forma justificada**: la API no usa cookies, solo `Authorization: Bearer`. Documentado para no «arreglarlo» por error (guía, fase 4).

**Base de datos (Supabase):**
- Proyecto en **región de la UE** (RGPD).
- Tablas en el esquema **`dalevida`**, que **no** se añade a *Exposed schemas* (Settings → Data API). La API automática de Supabase no lo ve.
- Defensa en profundidad: `REVOKE ALL` sobre el esquema a los roles `anon` y `authenticated`, y **RLS activado en todas las tablas**, con políticas solo para el rol de la aplicación.
- La API usa el rol **`dalevida_app`**: sin DDL, sin `BYPASSRLS`, solo los permisos que necesita en cada tabla. Flyway usa el usuario `postgres` **solo** durante la migración.
- `auditoria`: el rol de la aplicación solo tiene `INSERT` y `SELECT`. Ni `UPDATE` ni `DELETE`.
- Conexión siempre cifrada: `sslmode=verify-full` con el certificado de Supabase. Activar *Enforce SSL* en el proyecto.
- Restricciones de red de Supabase: solo la IP del servidor de la API puede conectar con la BD (cuando haya despliegue fijo).
- **Security Advisor** de Supabase sin avisos antes de cada entrega.
- Copias de seguridad: las de Supabase más un `pg_dump` cifrado periódico. **Restaurarlo al menos una vez** antes de la entrega para comprobar que funciona.

**Salud:**
- `/health` profundo: comprueba BD y antigüedad de la última importación. Devuelve solo `UP`/`DOWN`, sin detalles.
- El resto de Actuator en un puerto de gestión interno, nunca expuesto.

---

## 10. Cadena de suministro

- **Dependabot** (Maven, NuGet, Gradle, Docker, GitHub Actions) con actualizaciones semanales.
- Versiones fijadas: Maven *enforcer*, `packages.lock.json` en .NET, *version catalog* + verificación de dependencias en Gradle.
- **CodeQL** para Java/Kotlin y C#; *dependency review* en cada PR.
- **SBOM CycloneDX** generado en cada build de la API.
- GitHub Actions **fijadas por SHA** y con `permissions: contents: read` por defecto.
- Antes de añadir una dependencia nueva: ¿está mantenida?, ¿licencia compatible?, ¿la necesitamos de verdad?

---

## 11. Clientes

### 11.1 App móvil (OWASP MASVS)
- Tráfico en claro prohibido (`usesCleartextTraffic=false` / ATS en iOS).
- Componentes Android no exportados salvo el *launcher*; enlaces profundos validados.
- «Cómo llegar» y «llamar» abren *intents* construidos por la app (`geo:` / `tel:`), nunca una URL recibida sin validar.
- Ofuscación y reducción con R8 en *release*; logs de depuración eliminados en *release*.
- La caché local solo contiene **datos públicos**, por eso no necesita cifrado. Los favoritos no salen del dispositivo.
- *Certificate pinning*: **no** por defecto (riesgo de dejar la app inservible al rotar certificados). Se confía en la PKI del sistema. Decisión documentada en ADR.

### 11.2 Panel de gestión WPF
- Login con Supabase Auth + TOTP (§2); tokens con DPAPI.
- Todo dato que viene de la API se trata como texto: enlaces abiertos solo tras validar esquema `https`/`http`.
- Confirmación explícita antes de ocultar un lugar. Los conflictos de edición (`412`) se muestran al usuario, nunca se sobrescriben en silencio.
- Binario firmado si se distribuye fuera del aula.

---

## 12. Pruebas de seguridad (obligatorias antes de entregar)

Matriz de la guía, ampliada a este proyecto. Cada punto es un test automático o una prueba manual registrada.

| # | Prueba | Resultado esperado |
| :--- | :--- | :--- |
| S-1 | Arrancar la API sin `DB_URL` | No arranca y lo indica |
| S-2 | Gestor del municipio A pide `GET/PUT` sobre un lugar del municipio B | `404`, idéntico a un id inexistente |
| S-3 | Llamar a `/api/v1/gestion/**` sin token, con token caducado, con `alg: none`, firmado con HS256 o con firma alterada | `401` en todos los casos |
| S-3b | Token válido pero sin MFA (`aal1`) | `401` |
| S-3c | Con la clave publicable de Supabase, pedir `GET https://<proyecto>.supabase.co/rest/v1/lugar` (y con `Accept-Profile: dalevida`) | Ningún dato |
| S-4 | Gestor intenta asignarse un municipio | `403` y entrada en auditoría |
| S-5 | `id` con texto no UUID, `radioKm=10000`, `categoria=<script>` | `400` con Problem Details, sin traza |
| S-6 | Guardar `web = javascript:alert(1)` desde el panel | `400` |
| S-7 | Inyección SQL en `q` (`' OR 1=1 --`) | Sin efecto; resultado vacío o `400` |
| S-8 | Dos gestores editan el mismo lugar a la vez | El segundo recibe `412` |
| S-9 | 100 clientes distintos tras el proxy | Cada IP tiene su propio límite; nadie bloquea a los demás |
| S-10 | Destruir el contenedor de la API y levantar otro | Datos intactos |
| S-11 | Inspeccionar la imagen Docker | Sin `.env`, sin `.git`, usuario no root |
| S-12 | Buscar secretos en todo el historial con gitleaks | Cero hallazgos |
| S-13 | Revisar logs tras una sesión completa | Sin tokens ni coordenadas |
| S-14 | Escaneo dinámico con **OWASP ZAP** contra el entorno de pruebas | Sin hallazgos altos |

---

## 13. Auditoría adversarial con IA (guía, fase 4)

1. Al cerrar cada bloque funcional, se pide al agente una auditoría **en solo lectura** contra OWASP Top 10, ASVS y este documento: archivo, línea, severidad y prueba de explotación propuesta.
2. El equipo descarta falsos positivos propios de la arquitectura (por ejemplo, «falta CSRF» en una API sin cookies).
3. Solo se corrigen fallos verificados, **uno por PR**, con un test que falla antes y pasa después.

---

## 14. Definición de «terminado» (seguridad)

Un PR no se fusiona si no cumple todo esto:
- [ ] CI en verde, incluidos CodeQL, gitleaks y revisión de dependencias.
- [ ] Endpoints nuevos con su test de autorización (acceso permitido, sin token, rol incorrecto, municipio ajeno).
- [ ] Entradas nuevas validadas en el borde y documentadas en el contrato OpenAPI.
- [ ] Ningún secreto, token ni dato personal en código, logs o fixtures.
- [ ] Revisado por otra persona del equipo.
