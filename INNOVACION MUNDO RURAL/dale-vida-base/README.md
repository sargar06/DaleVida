---
tags: [dalevida, proyecto-base]
actualizado: 2026-12-14
---
# Proyecto base de Dale Vida (JavaFX + JDBC + Supabase)

**Empieza por aquí.** Es una aplicación de escritorio hecha igual que los proyectos de Acceso a Datos (`ejemploapp`): JavaFX, MVVM y las capas `o0dto` … `o4repository`. Con ella se gestionan los **lugares** de nuestros dos apartados (servicios cercanos y turismo) y los **municipios**, guardados en **Supabase**.

Es pequeña a propósito: tiene **un poco de todo** (alta, listado con buscador, modificar, borrar, una relación entre dos tablas, pantalla de carga, validaciones, tests y seguridad), para ir añadiendo cosas encima.

Volver a [[00 Inicio]].

## Qué hace
| Pantalla | Qué se puede hacer |
| :--- | :--- |
| Carga (splash) | Comprueba la conexión con la base de datos. Si falla, dice por qué. |
| Lugares · Listado | Ver todos, buscar por nombre o municipio, filtrar por categoría, modificar (también con doble clic) y borrar. |
| Lugares · Nuevo | Formulario con validación. Obligatorio: nombre, categoría y municipio. |
| Municipios | Ver, añadir y borrar. No deja borrar un municipio que todavía tiene lugares. |

Aparte, **fuera de la aplicación**, hay un programa para cargar los **alojamientos rurales de Castilla-La Mancha** desde los datos abiertos de la Junta: [[Importar datos abiertos]].

## Cómo arrancarlo
Necesitas **JDK 25 o 26** y **NetBeans** (como en clase). Maven ya viene con NetBeans.

1. **Base de datos.** Elige una:
   - **Supabase** (la del proyecto): sigue [[Supabase paso a paso]]. Se hace una vez por equipo.
   - **Docker en tu ordenador** (para probar sin Internet): en esta carpeta, `docker compose up -d`. Crea las tablas, los permisos y los datos de ejemplo solo.
2. **Datos de conexión.** Copia `bd.properties.example` como **`bd.properties`** (en esta misma carpeta) y rellénalo. Ese archivo **no se sube a GitHub**.
3. **NetBeans:** *File → Open Project* → la carpeta `dale-vida-base` → botón **Run**.

> Si sale «No encuentro el archivo bd.properties», es el paso 2. Si sale «Usuario o contraseña incorrectos», revisa `bd.properties`. Si sale «No hay conexión», mira Internet o que Docker esté arrancado.

## Tests
Botón derecho sobre el proyecto → **Test** (o `mvn test`). Son **35 tests** de las reglas (nombre obligatorio, teléfono sin letras, coordenadas dentro de España, código INE de 5 cifras…) y del importador (leer el CSV, encontrar municipios escritos de otra forma…). **No necesitan base de datos ni Docker**: se ejecutan en un segundo.

## Cómo está organizado
Explicado con detalle en [[Capas del proyecto base]] y, clase por clase, en [[Codigo Java explicado]].

```
dale-vida-base/
├── pom.xml                  dependencias: JavaFX, driver de PostgreSQL, JUnit
├── bd.properties.example    plantilla de conexión (bd.properties NO se sube)
├── compose.yaml             PostgreSQL local opcional (Docker)
├── sql/                     tablas, seguridad, datos de ejemplo, municipios de CLM (se ejecutan en Supabase)
├── datos/                   aquí se dejan los CSV descargados (no se suben)
└── src/main/java/es/dalevida/base/
    ├── Launcher.java, App.java          arranque (igual que en clase)
    ├── o0dto/          LugarDTO, MunicipioDTO, Categoria, Apartado
    ├── o1controller/   un controlador por pantalla (+ utilidades: diálogos, cargar FXML...)
    ├── o2viewmodel/    propiedades enlazadas con la pantalla y tareas en segundo plano
    ├── o3service/      reglas (validar) y traducir errores de la base de datos
    ├── o4repository/   SQL con JDBC: ConexionBD, modelo (filas) y repositorios (+ fichero/LectorCSV)
    └── importacion/    programas aparte con su main() para cargar datos abiertos
```

Las pantallas (`.fxml`) y los colores (`estilos.css`) están en `src/main/resources/es/dalevida/base/`.

## Seguridad (lo básico, bien hecho)
- **Ninguna contraseña en el código ni en GitHub**: están en `bd.properties`, que está en `.gitignore`.
- La aplicación entra con un **usuario con lo justo** (`dalevida_base_app`): leer y escribir dos tablas. No puede crear ni borrar tablas.
- **RLS activado** en las tablas y el esquema **no sale en la API web de Supabase**.
- **Siempre `PreparedStatement` con `?`**: escribir `' OR '1'='1` en el buscador no hace nada raro.
- **Conexión cifrada** (`sslmode=require`) con Supabase.
- **Las reglas están tres veces**: el formulario no deja escribir cosas imposibles, el Service lo comprueba todo y la tabla tiene `CHECK`. Si una falla, las otras paran el dato.
- Al usuario se le enseñan **mensajes claros**; el detalle técnico va a la consola.

## Y ahora qué
- Para cargar datos abiertos: [[Importar datos abiertos]].
- Para añadir algo nuevo (una tabla, una pantalla): [[Receta para una tabla nueva]].
- Lo que falta, en [[Pendientes#Proyecto base]].
- El backend con Spring Boot (`dale-vida/`) **se queda guardado** para más adelante: ver [[Decisiones#D-16 · Primero el proyecto base]].
