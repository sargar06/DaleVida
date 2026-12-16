---
tags: [dalevida, datos, municipios]
actualizado: 2026-12-12
---
# Municipios

La tabla `municipio` tiene los **8.140 municipios de España**: código INE, nombre, provincia y coordenadas del núcleo principal.
Volver a [[00 Inicio]].

## Para qué sirven
- El **buscador** de la app (`GET /api/v1/municipios?q=`).
- Cada lugar pertenece a un municipio. Así sabemos su zona horaria (Canarias) y qué ayuntamiento lo puede gestionar.
- El [[Importador de carburantes]] los usa para saber en qué municipio está cada gasolinera.

## De dónde salen
- De **Wikidata**: código INE (propiedad P772), coordenadas (P625) y nombre en castellano.
- **Licencia CC0** (dominio público): se puede usar sin pedir permiso ni citar.
- Se descartan los municipios disueltos y los que no tienen coordenadas o nombre.

## Cómo se cargan
- Con la migración `V4__municipios.sql`. Flyway la aplica sola al arrancar la API, igual que las tablas.
- Ese archivo **no se escribe a mano**: lo genera `herramientas/generar_municipios.py`.

## Cómo actualizar la lista (casi nunca hace falta)
1. Desde la carpeta `dale-vida`, con Python 3:
   ```bash
   python herramientas/generar_municipios.py
   ```
2. **Ojo:** el script sobrescribe `V4__municipios.sql`, y **una migración ya aplicada no se edita nunca** (Flyway daría error en las bases de datos que ya la tienen). Así que:
   1. Renombra el archivo generado a la siguiente versión libre, por ejemplo `V9__actualizar_municipios.sql`.
   2. Cambia el `INSERT` por un *upsert* (`ON CONFLICT (codigo_ine) DO UPDATE SET ...`).
   3. Recupera el `V4` original con Git.

## Cosas a saber
- El nombre es la etiqueta en castellano de Wikidata. A veces no coincide con el oficial bilingüe: «La Coruña» en vez de «A Coruña», «Vitoria» en vez de «Vitoria-Gasteiz». El buscador encuentra los dos casos si escribes «coruña» o «vitoria».
- La búsqueda no distingue mayúsculas ni tildes: «alcazar» encuentra «Alcázar de San Juan» (migración V5).
