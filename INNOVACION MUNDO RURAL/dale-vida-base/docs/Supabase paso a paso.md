---
tags: [dalevida, proyecto-base, supabase]
actualizado: 2026-12-14
---
# Supabase paso a paso (proyecto base)

Se hace **una vez por equipo**. Lo hace una persona y pasa los datos de conexión a las demás **por el gestor de contraseñas** (nunca por WhatsApp ni en GitHub).

Volver a [[dale-vida-base/README|README del proyecto base]] · [[00 Inicio]].

## 1. Crear el proyecto
1. Entra en supabase.com con la cuenta del equipo → **New project**.
2. Región: una de **Europa** (los datos son de España).
3. *Database password*: pulsa **Generate**, y guárdala en el gestor de contraseñas como «Supabase · postgres». Es la del superusuario: **no se usa en la aplicación**.

## 2. Crear las tablas y la seguridad
En el menú de la izquierda, **SQL Editor** → *New query*. Copia, pega y pulsa **Run**, en este orden:
1. `sql/01_tablas.sql`: el esquema `dalevida_base` y las tablas `municipios` y `lugares`.
2. `sql/02_seguridad.sql`: el usuario de la aplicación `dalevida_base_app`, sus permisos y RLS.
3. `sql/03_datos_ejemplo.sql` (opcional): 9 municipios reales y 6 lugares inventados.
4. `sql/04_municipios_clm.sql`: los 919 municipios de Castilla-La Mancha (necesarios para importar datos de la Junta). Es largo: pega todo y Run.
5. `sql/05_importaciones.sql`: dos columnas más en `lugares` (`fuente` e `id_en_fuente`) para saber qué vino de un fichero. Ver [[Importar datos abiertos]].

Se pueden volver a ejecutar sin miedo: no duplican nada.
**No ejecutes** `sql/local/99_password_local.sql` en Supabase: es solo para Docker.

## 3. Poner la contraseña del usuario de la aplicación
1. Genera una contraseña larga en el gestor de contraseñas (20 o más caracteres) y guárdala como «Supabase · dalevida_base_app».
2. En el SQL Editor, en una consulta nueva:
   ```sql
   ALTER ROLE dalevida_base_app WITH LOGIN PASSWORD 'pega-aquí-la-contraseña';
   ```
3. Pulsa **Run** y después **borra esa consulta** del SQL Editor (Supabase guarda las consultas y no queremos la contraseña ahí).

## 4. Sacar los datos de conexión
1. Arriba, botón **Connect** → pestaña de cadenas de conexión → **Session pooler** (funciona en cualquier red; la conexión «directa» solo funciona con IPv6).
2. Verás algo así: `postgresql://postgres.abcdefghijklmnop:[YOUR-PASSWORD]@aws-0-eu-west-1.pooler.supabase.com:5432/postgres`
   - **host:** `aws-0-eu-west-1.pooler.supabase.com` (el tuyo puede cambiar).
   - **referencia del proyecto:** lo que va detrás de `postgres.` → `abcdefghijklmnop`.
3. Rellena `bd.properties` (copia de `bd.properties.example`):
   ```properties
   bd.url=jdbc:postgresql://aws-0-eu-west-1.pooler.supabase.com:5432/postgres?sslmode=require
   bd.usuario=dalevida_base_app.abcdefghijklmnop
   bd.password=la-contraseña-del-paso-3
   ```
   El usuario es **`dalevida_base_app.`+ la referencia**: el *pooler* de Supabase necesita saber a qué proyecto vas.

## 5. Comprobar
Arranca la aplicación (Run en NetBeans). Si la pantalla de carga pasa a la ventana principal y salen los lugares de ejemplo, está todo bien.

| Mensaje | Qué pasa |
| :--- | :--- |
| No encuentro el archivo bd.properties | Falta el paso 4.3 (o está en otra carpeta). |
| Usuario o contraseña incorrectos | Revisa el usuario (con la referencia) y la contraseña. ¿Hiciste el paso 3? |
| No hay conexión con la base de datos | Internet, o el host está mal copiado. |
| Código 42501 (permiso denegado) | Falta ejecutar `02_seguridad.sql`. |

## Qué NO hay que tocar
- **No** añadas el esquema `dalevida_base` en *Settings → API → Exposed schemas*. Fuera de ahí, la API web de Supabase no puede leerlo: solo se entra con JDBC y con este usuario.
- **No** uses la clave `service_role` / `sb_secret` en ninguna aplicación.
- **No** uses el usuario `postgres` en `bd.properties`.
