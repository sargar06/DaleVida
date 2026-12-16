---
tags: [dalevida, bitacora, proyecto-base, datos]
fecha: 2026-12-14
---
# 2026-12-14 · Importador de alojamientos rurales (CLM)

Volver a [[00 Inicio]].

## Qué se ha hecho
Cargar en el proyecto base los **alojamientos de turismo rural** que publica la Junta de Castilla-La Mancha en datos abiertos (CSV), para el apartado 6, *Turismo*.

- **`sql/04_municipios_clm.sql`**: los 919 municipios de las 5 provincias de CLM (sacados de la lista de España del backend, que viene de Wikidata).
- **`sql/05_importaciones.sql`**: columnas `fuente` e `id_en_fuente` en `lugares`, con un índice único. Así se sabe qué vino de un fichero y se puede volver a importar sin duplicar.
- **Programa aparte** `importacion/ImportarAlojamientosRurales` (con su `main()`). **La aplicación no cambia**: no hay botón de importar.
- Por capas: `LectorCSV` (leer el fichero), `NombresMunicipio` (encontrar el municipio por su nombre), `ImportacionAlojamientosService` (convertir y validar) e `ImportacionRepository` (guardar todo en una transacción).
- **Tests**: 15 nuevos (35 en total), con un CSV de muestra que imita al de la Junta y sus casos raros. Sin base de datos.
- **Notas**: [[Importar datos abiertos]] (cómo se usa y cómo funciona), [[LEEME|datos/LEEME]] (dónde descargar el CSV), [[Decisiones#D-17 · Datos abiertos de la Junta con un importador aparte]].

## Por qué así
- Importar es tarea del equipo, no del que usa la aplicación: por eso es un `main()` aparte que se lanza desde NetBeans.
- Se reutiliza **la misma validación** que el formulario: un dato raro del CSV no entra.
- El CSV no trae el código INE, solo el nombre del pueblo y escrito distinto («ACEBRÓN, EL», «MONTE-ARAGÓN»). `NombresMunicipio` lo resuelve; con eso se encuentran 3.206 de 3.210 filas (las 4 que no, no tienen municipio: «-»).

## Cómo se ha comprobado
- `mvn test`: 35 tests, 0 fallos.
- PostgreSQL 17 en Docker, scripts 01 a 05, y el **CSV real** de la Junta (3.210 filas):
  - 1.ª importación: **3.204 nuevas**, 6 descartadas (4 sin municipio, 2 repetidas en el fichero), 12 guardadas sin teléfono. Menos de 1 segundo.
  - 2.ª importación con el mismo fichero: 0 nuevas, **3.204 sin cambios**. No duplica.
  - Tras quitar a mano 5 teléfonos y borrar 3 alojamientos: 3 nuevas y 5 actualizadas. Detecta los cambios.
  - Con el fichero de muestra (demasiados descartes): «NO SE HA GUARDADO NADA», y la tabla sigue igual.
  - Sin el fichero: avisa «No encuentro el fichero… Descárgalo como explica datos/LEEME.md».
- **No probado todavía contra Supabase de verdad.**

## Qué falta
Ver [[Pendientes#Proyecto base]]: ejecutarlo en Supabase, citar la fuente en la aplicación (licencia CC BY-SA 3.0 ES), filtrar el listado (enseña 500 como máximo) y qué hacer con los alojamientos que cierran.
