---
tags: [dalevida, bitacora, proyecto-base]
fecha: 2026-12-12
---
# 2026-12-12 · Proyecto base (JavaFX + JDBC + Supabase)

Volver a [[00 Inicio]].

## Qué se ha hecho
Un proyecto nuevo, **`dale-vida-base/`**, hecho igual que los de Acceso a Datos (`ejemploapp`): JavaFX, MVVM y las capas `o0dto` … `o4repository`, con JDBC contra **Supabase**. Es la base sobre la que vamos a ir construyendo.

- **Base de datos** (`sql/`): esquema `dalevida_base` con `municipios` y `lugares` (un lugar pertenece a un municipio, como empleado → departamento). Usuario `dalevida_base_app` con lo justo, RLS activado y `CHECK` con las mismas reglas que el código. 9 municipios reales y 6 lugares de ejemplo.
- **Aplicación**: pantalla de carga, listado de lugares con buscador y filtro por categoría, alta y modificación con validación, borrar con confirmación, y pantalla de municipios.
- **Seguridad**: contraseñas fuera del código (`bd.properties`, que no se sube), `PreparedStatement` siempre, conexión cifrada, mensajes claros al usuario sin detalles técnicos.
- **Tests**: 20, de las reglas. No necesitan base de datos.
- **Docker opcional** (`compose.yaml`) para tener PostgreSQL en el ordenador sin Supabase.
- **Notas**: [[dale-vida-base/README|README del proyecto base]], [[Capas del proyecto base]], [[Supabase paso a paso]] y [[Receta para una tabla nueva]].

## Por qué
El backend con Spring Boot (`dale-vida/`) usa muchas cosas que todavía no hemos dado (Spring, API REST, tests con contenedores…). Este proyecto usa **solo lo que ya sabemos** de Acceso a Datos, así todo el equipo puede entenderlo y tocarlo ya. Ver [[Decisiones#D-16 · Primero el proyecto base]].

## Cómo se ha comprobado
- `mvn test`: 20 tests, 0 fallos.
- Con PostgreSQL 17 en Docker y los scripts de `sql/`:
  - Los scripts se pueden ejecutar dos veces sin duplicar nada.
  - Con el usuario de la aplicación: puede leer y escribir lugares y municipios, pero **no** puede crear tablas, borrarlas ni quitar el RLS. La tabla rechaza un teléfono con letras, una sola coordenada y borrar un municipio con lugares.
  - Desde Java (Services): alta, buscar, modificar, borrar, borrar dos veces (avisa «ya no existe»), municipio repetido, municipio con lugares, y buscar `%` o `' OR '1'='1` (0 resultados, sin errores).
  - La aplicación de verdad (ventanas) abierta en un escritorio virtual: listado, nuevo, municipios y modificar+guardar funcionan.
  - Sin `bd.properties`, la pantalla de carga avisa: «No encuentro el archivo bd.properties… Copia bd.properties.example…».
- **No probado todavía contra Supabase de verdad**: falta crear el proyecto ([[Supabase paso a paso]]).

## Qué falta
Ver [[Pendientes#Proyecto base]].
