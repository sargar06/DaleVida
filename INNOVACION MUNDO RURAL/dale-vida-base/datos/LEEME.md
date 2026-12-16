---
tags: [dalevida, proyecto-base, datos]
actualizado: 2026-12-14
---
# Carpeta `datos/`

Aquí se dejan los **ficheros descargados** de datos abiertos para importarlos. Los `.csv` de esta carpeta **no se suben a GitHub** (están en `.gitignore`): cada uno se los descarga.

Explicación completa en [[Importar datos abiertos]].

## Alojamientos rurales de Castilla-La Mancha
1. Abre el portal de datos abiertos de la Junta: <https://datosabiertos.castillalamancha.es> → tema **Turismo** → **Alojamientos de turismo rural**.
2. Descarga el **CSV** (a día 2026-12-14: <https://datosabiertos.castillalamancha.es/sites/default/files/2026-11/Alojamientos%20Rurales.csv>; la dirección cambia cuando lo actualizan).
3. Guárdalo aquí con este nombre exacto: **`Alojamientos Rurales.csv`**.
4. En NetBeans: `src/main/java/es/dalevida/base/importacion/ImportarAlojamientosRurales.java` → clic derecho → **Run File**.

**No lo abras y lo guardes con Excel antes**: Excel cambia la codificación y los separadores y el importador puede leerlo mal. Si quieres mirarlo, ábrelo y ciérralo sin guardar.

Licencia de estos datos: **CC BY-SA 3.0 ES**, de la Junta de Comunidades de Castilla-La Mancha. Ver [[Decisiones#D-17 · Datos abiertos de la Junta con un importador aparte]].
