---
tags: [dalevida, ci]
actualizado: 2026-12-12
---
# Integración continua (GitHub Actions)

Volver a [[00 Inicio]].

**Qué es:** cada vez que alguien sube cambios del backend, GitHub compila la API y pasa todos los tests (129) en una máquina limpia. Si algo falla, sale una ✗ roja en el commit.

**Dónde:** `.github/workflows/dalevida-backend.yml`, en la raíz del repositorio. GitHub solo lee los workflows de ahí.

**Cuándo se ejecuta:**
- En un *push* o *pull request* que cambie algo dentro de `INNOVACION MUNDO RURAL/dale-vida/backend/`.
- A mano, desde la pestaña *Actions* → *Dale Vida backend* → *Run workflow*.

**Qué hace, paso a paso:**
1. Descarga el código. No guarda credenciales de Git (`persist-credentials: false`).
2. Instala Java 25 (Temurin) y reutiliza la caché de Maven.
3. Ejecuta `./mvnw -B -ntp verify`. Testcontainers usa el Docker de la máquina de GitHub para levantar PostGIS.

**Seguridad:**
- `permissions: contents: read`: el workflow solo puede leer el código, nunca escribir.
- No usa ningún secreto. Los tests crean su propia base de datos temporal.

**Pendiente:** fijar las acciones por SHA en vez de por versión (`actions/checkout@<sha>`). Así un cambio en la acción de un tercero no puede colarse. Ver [[Pendientes]].

**Si falla:**
1. Abre la ejecución en la pestaña *Actions* y mira el primer paso en rojo.
2. Reprodúcelo en local con `./mvnw verify`.
3. Arregla el problema. **Nunca** se desactiva un test para que salga verde.
