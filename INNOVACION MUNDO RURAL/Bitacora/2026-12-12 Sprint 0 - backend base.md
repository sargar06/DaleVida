---
tags: [dalevida, bitacora]
fecha: 2026-12-12
---
# 2026-12-12 · Sprint 0: base del backend

Volver a [[00 Inicio]].

## En una frase
La API Java ya arranca, crea sus tablas sola, responde a «qué hay cerca de mí» y a la ficha de un lugar, y tiene 62 tests que comprueban que funciona y que es segura.

## Qué se ha hecho

1. **Proyecto Spring Boot** en `dale-vida/backend`, con las capas de Acceso a Datos (`o0dto`, `o1controller`, `o3service` y `o4repository`). Por qué: [[Decisiones#D-01 · Estructura por capas de Acceso a Datos]].
2. **Base de datos con migraciones (Flyway).**
   - V1 crea las 10 tablas.
   - V2 crea el usuario `dalevida_app` con permisos mínimos y activa RLS.
   - V3 mete las 15 categorías.
   - Las tablas se crean solas al arrancar la API.
3. **Primeros endpoints** (públicos, solo lectura):
   - `GET /api/v1/lugares?lat=&lon=&radioKm=&categoria=`: lugares cercanos ordenados por distancia, con estado ABIERTO, CERRADO o DESCONOCIDO.
   - `GET /api/v1/lugares/{id}`: ficha completa.
   - `GET /api/v1/municipios?q=`: buscador.
   - `GET /health`: para Docker y el proxy.
4. **Seguridad.**
   - Todo denegado salvo lo público.
   - Login de gestores preparado: token de Supabase con MFA obligatorio.
   - Errores estándar sin detalles internos.
   - Oculto = inexistente (mismo 404).
   - Si falta configuración, la API no arranca.
5. **Calculadora de horarios.** Entiende el formato de OpenStreetMap y la hora de Canarias.
6. **62 tests**, con base de datos real temporal (Testcontainers): endpoints, seguridad, permisos de la base de datos, horarios y arquitectura.
7. **Base de datos local con Docker** (`infra/`), igual que Supabase.
8. **Contrato OpenAPI** (`contracts/openapi.yaml`). Validado con Redocly: sin errores.
9. **CI en GitHub.** Pasa los tests en cada push. Ver [[Integracion continua]].
10. **Documentación:**
    - [[dale-vida/README|README]]: cómo arrancarlo.
    - [[Mapa del codigo]].
    - [[Decisiones]].
    - [[Pasos para el equipo]].
    - [[Pendientes]].
11. **Corrección en [[GUIA_INICIO]]:** el ejemplo de controlador ya no lleva `@Validated` ([[Decisiones#D-11 · Sin @Validated en los controladores|D-11]]). También se explica la base de datos local.

## Problemas encontrados y cómo se resolvieron
| Problema | Solución |
| :--- | :--- |
| La imagen `postgis/postgis` trae PostGIS en `public`, pero Supabase lo tiene en `extensions`. Daba el error `type extensions.geography does not exist`. | Un script de arranque quita PostGIS para que V1 lo instale en `extensions`, como en Supabase ([[Decisiones#D-05 · PostGIS en el esquema extensions|D-05]]). |
| Sin `.env`, el error era incomprensible (`'url' must start with jdbc`). | `ComprobadorConfiguracion`: ahora dice qué variable falta ([[Decisiones#D-07 · Si falta configuración, no arranca|D-07]]). |
| `ArquitecturaTest` se quejaba de que el manejador de errores usaba una excepción del repositorio. | Las excepciones son una capa aparte que todos pueden usar. |

## Cómo comprobarlo
1. Sigue el [[dale-vida/README|README]] (pasos 1–4).
2. Abre http://localhost:8080/health. Debe decir `UP`.
3. Ejecuta `./mvnw verify`. Debe dar 62 tests en verde.

Resultado el 2026-12-12:
- **62 tests, 0 fallos.**
- Arranque real contra PostGIS local:
  - `/health` UP.
  - `/api/v1/lugares` devuelve un lugar de ejemplo a 111 m.
  - `lat=999` → 400 `problem+json`.
  - `/api/v1/gestion/...` sin token → 401.

## Actualización (mismo día): dónde abrir la bóveda
- La bóveda de Obsidian es la carpeta `INNOVACION MUNDO RURAL` (ver [[00 Inicio]]). Abrir la raíz del repo mete miles de notas de librerías en el grafo.
- [[SPEC]], [[ARQUITECTURA]], [[SEGURIDAD]] y [[GUIA_INICIO]] enlazan ahora al índice, así salen conectados en el grafo.
- Las notas se ven en `main` cuando se fusiona la rama `dale-vida/sprint-0`.

## Actualización (mismo día): NetBeans
- Nuevo `backend/nbactions.xml`: en NetBeans, **Run** y **Debug** arrancan la API con `spring-boot:run` desde `backend`, así que leen el `.env` sin configurar nada.
- Pasos para abrirlo y errores típicos: [[dale-vida/README#Abrirlo en NetBeans]].
- Comprobado: `spring-boot:run` arranca la API y `/health` responde `UP`. El botón Debug no se ha podido probar aquí, porque necesita NetBeans abierto.

## Actualización (mismo día): tests en NetBeans con 31 errores
- **Qué pasó:** en NetBeans (Windows) salió `Tests run: 62, Errors: 31`. Los 31 que fallaban son justo los de integración, que levantan una base de datos en Docker. Los otros 31 (horarios, arquitectura, configuración) pasaban. **Causa:** Testcontainers no encontraba Docker.
- **Comprobado:** con Docker apagado se reproduce exactamente el mismo resultado. Con Docker encendido, 62 de 62 en verde.
- **Cambio:** ahora `PruebaIntegracion` comprueba Docker antes de empezar. Si no lo encuentra, dice en castellano qué hacer, en vez del error largo de Testcontainers.
- Solución paso a paso: [[dale-vida/README#Abrirlo en NetBeans]], apartado «Si algo falla».
- **Resultado:** con Docker Desktop abierto, los 62 tests pasan en NetBeans (Windows) en el ordenador de Álvaro.

## Lo siguiente
Ver [[Pendientes]]. Lo primero:
1. Importador de carburantes.
2. Importador de OpenStreetMap.
3. Municipios.

Sin datos importados, la API funciona pero devuelve listas vacías.
