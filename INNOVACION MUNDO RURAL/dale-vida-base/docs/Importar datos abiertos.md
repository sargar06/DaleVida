---
tags: [dalevida, proyecto-base, datos]
actualizado: 2026-12-14
---
# Importar datos abiertos (alojamientos rurales de CLM)

Cómo se meten en la base de datos los **3.210 alojamientos rurales** que publica la Junta de Castilla-La Mancha, sin escribirlos a mano.

Volver a [[dale-vida-base/README|README del proyecto base]] · [[00 Inicio]].

## La idea en una frase
Es un **programa aparte** dentro del mismo proyecto, con su propio `main()`. Lo ejecuta una persona del equipo desde NetBeans cuando quiere cargar o actualizar datos. **La aplicación no cambia**: no hay ningún botón «importar», y quien use la aplicación ni se entera; simplemente ve más alojamientos en el listado.

## Cómo se usa (cada vez que se quiera actualizar)
Antes, **una sola vez** en Supabase: ejecutar `sql/04_municipios_clm.sql` y `sql/05_importaciones.sql` ([[Supabase paso a paso#2. Crear las tablas y la seguridad]]).

1. Descargar el CSV y dejarlo como `datos/Alojamientos Rurales.csv` ([[LEEME|datos/LEEME]]).
2. NetBeans → `importacion/ImportarAlojamientosRurales.java` → clic derecho → **Run File**.
3. Leer el resumen que sale abajo, en la consola:

```
Filas leídas:        3210
Nuevas:              3204
Actualizadas:        0
Sin cambios:         0
Descartadas:         6
   - municipio no encontrado: 4
   - repetida en el fichero: 2
Guardadas sin teléfono (el suyo no era válido): 12
Hecho.
```

Si se ejecuta otra vez con el mismo fichero: `Nuevas: 0 · Sin cambios: 3204`. **No duplica nada.** Si la Junta cambia un teléfono, sale en «Actualizadas».

## Qué hace por dentro (por capas, como todo)
| Paso | Clase (capa) | Qué hace |
| :--- | :--- | :--- |
| 0 | `importacion/ImportarAlojamientosRurales` | El `main()`. Busca el fichero, llama al Service e imprime el resumen. |
| 1 | `o4repository/fichero/LectorCSV` | Lee el CSV (streams de caracteres, tema 1). Devuelve cada fila como `Map` «columna → valor». Entiende comillas y `;` dentro de comillas. |
| 2 | `o3service/NombresMunicipio` | Encuentra el municipio de cada fila por su **nombre**, aunque esté escrito distinto (ver abajo). |
| 3 | `o3service/ImportacionAlojamientosService` | Convierte cada fila en un `LugarDTO` de categoría *Alojamiento* y lo pasa por **la misma `validar()` que el formulario**. Cuenta lo descartado. |
| 4 | `o4repository/ImportacionRepository` | Guarda todo **en una transacción** y en lotes. Nuevos → `INSERT`; ya existentes → `UPDATE` solo si algo cambió. |

### El problema de los nombres de municipio
El CSV no trae el código INE, solo el nombre, y escrito a su manera:

| En el CSV | En nuestra tabla | Cómo se arregla |
| :--- | :--- | :--- |
| `ACEBRÓN, EL` | El Acebrón | Se pasa el artículo delante, sin tildes y en minúsculas: los dos quedan `el acebron`. |
| `CHINCHILLA DE MONTE-ARAGÓN` | Chinchilla de Montearagón | Se quitan los guiones. |
| `CALZADA DE OROPESA` | La Calzada de Oropesa | Si no aparece, se prueba sin «el/la/los/las» delante. |
| `ALCOBA` | Alcoba de los Montes | A mano: lista `ALIAS` en `NombresMunicipio`. |

Siempre se busca **dentro de la provincia**, porque hay nombres repetidos en provincias distintas. Si algún día sale «municipio no encontrado» con un pueblo que sí existe, se añade a `ALIAS`.

### ¿Cómo sabe que un alojamiento «ya estaba»?
El CSV no trae un número propio para cada alojamiento. Se usa como **clave** municipio + nombre + dirección (sin tildes ni mayúsculas), y se guarda en la columna `id_en_fuente`, junto a `fuente = 'JCCM_RURALES'`. Un índice único en la tabla impide que se repita.

Por eso: si la Junta **cambia el nombre o la dirección** de una casa, se verá como una nueva (y la vieja se queda). Está apuntado en [[Pendientes#Proyecto base]].

## Las reglas de seguridad que sigue
- **Todo o nada**: una transacción. Si falla a mitad (se corta Internet), no se queda medio importado.
- **Si se descartan más del 20 %, no guarda nada**: seguramente el fichero es otro, o faltan los municipios (falta el script 04), o la Junta ha cambiado el formato. Mejor mirarlo.
- **Misma validación que el formulario** y además los `CHECK` de la tabla: un dato raro del CSV no puede entrar.
- **Un teléfono raro no hace perder el alojamiento**: se guarda sin teléfono y se cuenta.
- Usa el mismo usuario `dalevida_base_app` y el mismo `bd.properties` que la aplicación. Nada de `postgres`.
- `PreparedStatement` con `?` siempre; el CSV no puede «inyectar» SQL.
- No lee ficheros de más de 50 MB.

## Licencia
Datos de la **Junta de Comunidades de Castilla-La Mancha**, licencia **CC BY-SA 3.0 ES**: hay que **citar la fuente** donde se enseñen (por ejemplo, «Fuente: datos abiertos de la JCCM» en la pantalla o en «Acerca de») y, si se publican los datos modificados, con la misma licencia. Ver [[Decisiones#D-17 · Datos abiertos de la Junta con un importador aparte]].

Los nombres de los 919 municipios de `04_municipios_clm.sql` vienen de Wikidata (CC0, sin condiciones).

## Para el siguiente fichero
Oficinas de turismo, hoteles y restaurantes de la Junta también están en CSV. Para cada uno: un Service nuevo como `ImportacionAlojamientosService` (cambian los nombres de columna y la categoría), otro `main()` en `importacion/` y otra `FUENTE`. `LectorCSV`, `NombresMunicipio` e `ImportacionRepository` se reutilizan tal cual.
