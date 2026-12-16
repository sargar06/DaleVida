---
tags: [dalevida, indice]
actualizado: 2026-12-14
---
# Innovación Mundo Rural · «Dale Vida»

Página de inicio de la documentación. Empieza por aquí.
**Equipo:** Samuel Garrido, Álvaro Pañeda y Jaime Ruiz. **Nuestra parte:** apartado 2 *Servicios cercanos* y apartado 6 *Turismo y recursos del entorno*.

> **Cómo usar estas notas:** en Obsidian, *Open folder as vault* y elige la carpeta **`INNOVACION MUNDO RURAL`** (no la raíz del repo: tiene miles de `.md` de librerías que ensucian el grafo; ni `NEGOCIO/`, que es otra bóveda). Las notas están en la rama `main` cuando se fusiona el trabajo: haz *pull* antes de abrir. Los enlaces `[[...]]` llevan de una nota a otra. Cada vez que se termine algo, hay que:
> 1. añadir una nota en la Bitácora,
> 2. actualizar [[Mapa del codigo]] si hay archivos nuevos,
> 3. tachar lo hecho en [[Pendientes]].

## Empieza aquí: proyecto base
La aplicación con la que arrancamos, hecha como los proyectos de Acceso a Datos (JavaFX + capas + JDBC + Supabase).
- [[dale-vida-base/README|README del proyecto base]]: qué hace y cómo arrancarlo.
- [[Capas del proyecto base]]: qué hay en cada capa y qué pasa al pulsar «Guardar».
- [[Codigo Java explicado]]: cada clase en una línea y las 6 ideas de Java que se repiten.
- [[Supabase paso a paso]]: crear la base de datos y conectar.
- [[Receta para una tabla nueva]]: cómo añadir cosas sin romper nada.
- [[Importar datos abiertos]]: cargar los alojamientos rurales de la Junta con un programa aparte.

## Qué estamos construyendo
- [[SPEC]]: qué hace la aplicación y, sobre todo, **qué NO hace**.
- [[ARQUITECTURA]]: piezas, tecnologías y cómo se conectan.
- [[SEGURIDAD]]: reglas de seguridad y pruebas. Si algo contradice este documento, manda este.

## Cómo se construye
- [[GUIA_INICIO]]: guía completa (Supabase, tablas, entidades, capas, APIs externas).
- [[dale-vida/README|README del backend]]: la API con Spring Boot (más adelante, ver [[Decisiones#D-16 · Primero el proyecto base]]).
- [[Mapa del codigo]]: qué es cada archivo, explicado fácil.
- [[Decisiones]]: por qué está hecho así.
- [[Integracion continua]]: los tests automáticos de GitHub.

## Datos
- [[Importar datos abiertos]]: alojamientos rurales de Castilla-La Mancha (proyecto base).
- [[Importador de carburantes]]: gasolineras y precios del Ministerio, cada día.
- [[Municipios]]: los 8.140 municipios de España y cómo se cargan.

## Qué hay que hacer
- [[Pasos para el equipo]]: tareas manuales (Supabase, GitHub, cada ordenador).
- [[Pendientes]]: lo que falta, por prioridad.

## Bitácora
Qué se ha hecho cada día, por qué y cómo comprobarlo. La más reciente, arriba.
- [[2026-12-14 Importador de alojamientos rurales]]: 3.204 alojamientos rurales de CLM y 919 municipios. 35 tests.
- [[2026-12-12 Proyecto base JavaFX]]: aplicación base con las capas de clase, JDBC y Supabase. 20 tests.
- [[2026-12-12 Importador de carburantes]]: gasolineras y precios del Ministerio, 8.140 municipios y búsqueda sin tildes. 129 tests.
- [[2026-12-12 Sprint 0 - backend base]]: API base, base de datos, seguridad, 62 tests y CI.

## Estado actual (2026-12-14)
| Pieza | Estado |
| :--- | :--- |
| **Proyecto base** (JavaFX + JDBC) | ✅ Funciona con PostgreSQL en Docker. Falta conectarlo a Supabase ([[Supabase paso a paso]]) |
| Alojamientos rurales de CLM (Junta) | ✅ Importador probado con el CSV real en Docker. Falta lanzarlo contra Supabase ([[Importar datos abiertos]]) |
| Backend Spring Boot (lectura pública) | ✅ Funciona y está probado. Aparcado de momento |
| Base de datos (migraciones) | ✅ Lista. Falta crear el proyecto en Supabase ([[Pasos para el equipo]]) |
| Municipios de España | ✅ Cargados (8.140) y buscador sin tildes |
| Gasolineras y precios (Ministerio) | 🟡 Hecho y probado con datos de ejemplo. Falta probarlo contra el Ministerio real desde España |
| Farmacias, salud, turismo (OpenStreetMap) | ⏳ Próximo |
| Gestión (login de ayuntamientos) | ⏳ Seguridad preparada, faltan los endpoints |
| Panel WPF (C#) | ⏳ Pendiente |
| App móvil (Kotlin) | ⏳ Pendiente |
