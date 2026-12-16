---
tags: [dalevida, importador, carburantes]
actualizado: 2026-12-12
---
# Importador de carburantes

Trae las gasolineras y sus precios del Ministerio y los guarda en nuestra base de datos. Es el primer dato real de la app (apartado 2, *Servicios cercanos*).
Volver a [[00 Inicio]] · Código: [[Mapa del codigo#o4externo/ · APIs de fuera]].

## De dónde salen los datos
- **Servicio público del Ministerio** (precios de carburantes en estaciones de servicio). No necesita clave y los datos son abiertos.
- Dirección: `https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes`
- Se pide **por provincia**: `/EstacionesTerrestres/FiltroProvincia/{código}`. El código es el INE de 2 cifras, por ejemplo `13` para Ciudad Real.
- El Ministerio actualiza los precios cada media hora. Nosotros los traemos **una vez al día** (05:30), que es suficiente para un pueblo.

## Cómo funciona, paso a paso
```
05:30 (o al arrancar, si se pide)
  │
  ▼
ProgramadorImportaciones ── para cada provincia configurada:
  │
  ▼
ImportacionCarburantesService
  1. Apunta en la tabla «importacion»: EN_CURSO
  2. CarburantesCliente descarga la provincia del Ministerio
  3. Valida cada gasolinera; las malas → «descartadas»
  4. Le busca municipio: por nombre, o el más cercano (máx. 30 km)
  5. ¿Desaparecen o se mueven más del 20 %? → ABORTADA, no se toca nada
  6. Guarda gasolineras y precios en UNA transacción
  7. Cierra el apunte: OK / ERROR / ABORTADA
```

## Qué se valida (y qué pasa si falla)
| Dato | Regla | Si no se cumple |
| :--- | :--- | :--- |
| Id de la gasolinera | Solo cifras | Se descarta la gasolinera |
| Nombre (rótulo) | No vacío, 120 caracteres como máximo | Se descarta |
| Coordenadas | Números dentro de España (península, Baleares, Canarias, Ceuta, Melilla) | Se descarta |
| Provincia | La que se ha pedido | Se descarta |
| Municipio | Se encuentra por nombre o hay uno a menos de 30 km | Se descarta |
| Dirección | 200 caracteres como máximo | Se guarda sin dirección |
| Horario | Formato del Ministerio conocido (`L-V: 07:00-22:00`…) | Se guarda sin horario: la app dirá «desconocido» |
| Cada precio | Número entre 0 y 10 €, con 3 decimales como máximo | Se ignora **ese** precio; los demás sí se guardan |

Los números llegan con **coma decimal** (`"1,559"`, `"38,985"`): `LectorDatosMinetur` los convierte.

## Medidas de seguridad (SEGURIDAD §5)
- **Lista blanca:** solo se llama a la URL de `application.yml`. El único dato variable es la provincia, y se comprueba que son 2 cifras antes de usarla.
- **Tiempos máximos:** 10 s para conectar y 60 s para leer. **Tamaño máximo:** 20 MB. No se siguen redirecciones.
- **Umbrales:** si ya teníamos 10 o más gasolineras en la provincia y **desaparecen** o **se mueven más de 1 km** más del 20 %, se para (ABORTADA). Es más probable un fallo del Ministerio que 50 cierres en un día.
- **Todo o nada:** una sola transacción. Si algo falla a mitad, no queda nada a medias.
- **Lo verificado no se pisa:** si un ayuntamiento ha corregido una gasolinera (`verificado = true`), el importador no cambia su nombre, sitio ni horario. Los **precios sí** se actualizan, porque los manda el Ministerio.
- **No se duplica:** cada gasolinera se identifica por `fuente = MINETUR` + su id del Ministerio. Si se importa dos veces, la segunda no cambia nada.
- **Una sola importación a la vez:** si se lanza mientras otra está en marcha, se omite.

## Cómo probarlo en tu ordenador con datos reales
1. En `backend/.env` añade:
   ```properties
   IMPORTAR_CARBURANTES_AL_ARRANCAR=true
   CARBURANTES_PROVINCIAS=13
   ```
   Pon la provincia que quieras; para varias, sepáralas con comas (`13,45`).
2. Arranca la API (Run en NetBeans). A los pocos segundos, en la consola sale:
   `Carburantes provincia 13: 250 nuevas, 0 actualizadas, 2 descartadas` (los números serán otros).
3. Abre http://localhost:8080/api/v1/lugares?lat=38.986&lon=-3.927&categoria=GASOLINERA (centro de Ciudad Real).
4. Copia el `id` de una y ábrela: http://localhost:8080/api/v1/lugares/{id}. Salen sus `precios`.
5. Para ver el historial de importaciones, en la base de datos:
   ```sql
   SELECT * FROM dalevida.importacion ORDER BY id DESC;
   ```
6. Cuando termines, vuelve a poner `IMPORTAR_CARBURANTES_AL_ARRANCAR=false` (o borra la línea) para no importar en cada arranque.

## Limitaciones conocidas
- **No se ha podido probar contra el Ministerio real desde el entorno de desarrollo en la nube.** El servicio respondía `503` (parece que no acepta conexiones desde fuera de España). La API lo trató bien: importación en `ERROR`, nada roto y la API siguió funcionando. **Hay que probarlo desde un ordenador en España** con los pasos de arriba. Si algún campo se llama distinto, el test del cliente lo dirá.
- Por eso el ejemplo de los tests (`src/test/resources/externo/carburantes-leon.json`) está **hecho a mano** con el formato documentado del servicio. Cuando funcione desde casa, conviene guardar una respuesta real recortada y usarla en los tests.
- Las gasolineras que dejan de aparecer en el Ministerio **no se ocultan** todavía (pueden ser cierres de verdad). Está en [[Pendientes]].
- La lista «cerca de mí» aún no muestra el precio: solo la ficha. También en [[Pendientes]].

Decisiones relacionadas: [[Decisiones#D-12 · Municipios desde Wikidata, como migración|D-12]], [[Decisiones#D-13 · Importador: todo o nada y con umbrales|D-13]], [[Decisiones#D-14 · Búsqueda sin tildes|D-14]].
