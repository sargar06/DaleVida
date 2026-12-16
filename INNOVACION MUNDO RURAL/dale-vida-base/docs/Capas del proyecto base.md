---
tags: [dalevida, proyecto-base, capas]
actualizado: 2026-12-12
---
# Capas del proyecto base

Las mismas capas que en Acceso a Datos. Cada una **solo habla con la de debajo**:

```
 Pantalla (.fxml)
     │  binding (los datos van y vienen solos)
 o1controller   ──►  configura la pantalla y responde a los botones
     │
 o2viewmodel    ──►  propiedades de la pantalla + tareas en segundo plano (Task)
     │
 o3service      ──►  reglas: comprueba los datos y traduce los errores
     │
 o4repository   ──►  SQL con JDBC (lo único que sabe que hay PostgreSQL)
     │
 Supabase (PostgreSQL)

 o0dto: los datos que viajan entre capas (LugarDTO, MunicipioDTO...)
```

Volver a [[dale-vida-base/README|README del proyecto base]] · [[00 Inicio]].

## Ejemplo: qué pasa al pulsar «Guardar» en un lugar nuevo
1. **`lugares-formulario.fxml`**: el botón llama a `#guardar`.
2. **`FormularioLugarController.guardar()`**: no lee las cajas de texto una a una; ya están **enlazadas** (`bindBidirectional`) con el ViewModel. Solo llama a `viewModel.guardar()` y enseña un diálogo con el resultado.
3. **`FormularioLugarViewModel.guardar()`**: junta las propiedades en un **`LugarDTO`** (convierte el texto de las coordenadas en número) y llama a `lugaresService.insertar(dto)`.
4. **`LugaresService.insertar()`**:
   - `validar(dto)`: quita espacios, convierte «vacío» en `null` y comprueba **todas** las reglas. Si algo falla, lanza `DatosNoValidosException` con la lista de problemas.
   - Convierte el DTO en el **modelo** `Lugar` (la fila de la tabla) y llama al repositorio.
   - Si PostgreSQL protesta (por ejemplo, el municipio ya no existe: código `23503`), lo **traduce** a un mensaje entendible.
5. **`LugaresRepository.crear()`**: `INSERT ... VALUES (?, ?, ...) RETURNING id` con `PreparedStatement`. La base de datos pone el `id` y nos lo devuelve.
6. **`ConexionBD.abrir()`**: abre la conexión con los datos de `bd.properties` (y se cierra sola al terminar, `try-with-resources`).

Leer el listado es igual pero al revés: `ResultSet` → `Lugar` (modelo) → `LugarDTO` → lista observable del ViewModel → la tabla se pinta sola.

## Qué hay en cada capa

### o0dto · los datos que viajan
- `LugarDTO`, `MunicipioDTO`: *records* (datos de solo lectura). `LugarDTO` lleva dentro su `MunicipioDTO`, como `EmpleadoDTO` llevaba su `DepartamentoDTO`.
- `Categoria` (Farmacia, Ruta…) y `Apartado` (Servicios cercanos / Turismo): *enums*. `toString()` da el texto que se ve en pantalla.

### o1controller · las pantallas
- Un controlador por `.fxml`: `SplashController`, `PrincipalController` (menú y cambio de pantalla), `ListadoLugaresController`, `FormularioLugarController`, `MunicipiosController`.
- `utilidades/`: `Dialogos` (mensajes; traduce errores de base de datos a frases claras), `OperacionesFXML` (cargar pantallas), `Tareas` (lanzar una `Task` en otro hilo), `Formatos` (limitar lo que se escribe en un `TextField`).

### o2viewmodel · el estado de cada pantalla
- Propiedades (`StringProperty`, `ObjectProperty`) que el controlador enlaza con los controles.
- Listas observables (`ObservableList`): si cambian, la tabla cambia sola.
- Las consultas van en una **`Task`** (otro hilo), para que la ventana no se congele mientras contesta Supabase. Al terminar bien, `setOnSucceeded` rellena la lista en el hilo de JavaFX.

### o3service · las reglas
- `LugaresService`, `MunicipiosService`: `validar()`, alta, modificar, borrar y traducir errores.
- `DatosNoValidosException`: mensaje pensado para enseñarse tal cual.
- `ErroresBD`: los códigos de PostgreSQL que nos interesan (`23505` repetido, `23503` clave foránea, `23514` CHECK).

### o4repository · el SQL
- `bbdd/ConexionBD`: lee `bd.properties`, abre conexiones (cifradas si no es tu ordenador) y pone los parámetros `?`.
- `modelo/Lugar`, `modelo/Municipio`: una fila de cada tabla (clases normales con getters y setters).
- `LugaresRepository`, `MunicipiosRepository`: todo el SQL. Devuelven el número de filas tocadas (0 = no existía) y dejan pasar la `SQLException` para que el Service decida.
- `exceptions/`: `PreexistingEntityException` y `NonexistentEntityException`, con los mismos nombres que las de JPA de clase.

## Diferencias con `ejemploapp` de clase (y por qué)
| En clase | Aquí | Por qué |
| :--- | :--- | :--- |
| `OperacionesBBDD`: una conexión abierta siempre | `ConexionBD.abrir()` en cada operación | Si se corta Internet, la siguiente operación reconecta sola, y dos hilos no se pisan. |
| URL y contraseña en el código / `persistence.xml` | En `bd.properties`, fuera de Git | Con Supabase la base de datos está en Internet: la contraseña no puede estar en GitHub. |
| `ListView` | `TableView` con columnas | Hay muchos datos por fila. |
| `Platform.runLater` dentro de la `Task` | `setOnSucceeded` | Hace lo mismo (ejecutar en el hilo de JavaFX) y queda más corto. |
| Usuario `dam2` (lo puede todo) | `dalevida_base_app` (solo 2 tablas) | Mínimo privilegio. |

Para añadir una tabla o una pantalla: [[Receta para una tabla nueva]].
