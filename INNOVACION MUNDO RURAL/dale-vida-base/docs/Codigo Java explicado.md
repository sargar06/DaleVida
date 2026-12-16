---
tags: [dalevida, proyecto-base, explicacion]
actualizado: 2026-12-14
---
# Código Java explicado (en corto)

Qué hace cada clase de `src/main/java/es/dalevida/base/`, en una línea, y las 6 ideas de Java que salen todo el rato. Para ver cómo viaja un dato de una capa a otra al pulsar «Guardar», mira [[Capas del proyecto base]].

Volver a [[dale-vida-base/README|README del proyecto base]] · [[00 Inicio]].

## Arranque
| Clase | Qué hace |
| :--- | :--- |
| `Launcher` | Tiene el `main`. Solo llama a `App.main()` (truco de clase para que arranque sin configurar módulos). |
| `App` | Es la aplicación JavaFX. En `start()` abre `splash.fxml`. |

## o0dto · los datos que viajan entre capas
| Clase | Qué hace |
| :--- | :--- |
| `LugarDTO` | Un lugar: nombre, categoría, municipio, dirección, teléfono, horario y coordenadas. Lleva dentro su `MunicipioDTO`. |
| `MunicipioDTO` | Un municipio: código INE, nombre y provincia. Su `toString()` es lo que sale en el ComboBox: «Astorga (León)». |
| `Categoria` | Lista cerrada de tipos de lugar (Farmacia, Ruta…). Cada una sabe su texto y su apartado. |
| `Apartado` | Servicios cercanos o Turismo. |

## o1controller · las pantallas
| Clase | Qué hace |
| :--- | :--- |
| `SplashController` | Lanza la comprobación de conexión. Si va bien abre la ventana principal; si no, avisa y cierra. |
| `PrincipalController` | El menú de la izquierda. Cambia la pantalla del centro (`mostrarListado`, `mostrarNuevoLugar`…). |
| `ListadoLugaresController` | Tabla de lugares, buscador, filtro y botones Nuevo / Modificar / Eliminar. |
| `FormularioLugarController` | Formulario de alta y modificación. «Guardar» se activa solo cuando lo obligatorio está relleno. |
| `MunicipiosController` | Tabla de municipios, alta rápida y borrar. |
| `utilidades/Dialogos` | Ventanas de error, información y «¿Seguro?». Convierte los errores de la base de datos en frases claras. |
| `utilidades/OperacionesFXML` | Carga un `.fxml` en una ventana o en el centro de la principal. |
| `utilidades/Tareas` | Lanza una tarea en otro hilo para que la ventana no se congele. |
| `utilidades/Formatos` | Limita lo que se puede escribir en una caja (solo números, máximo de letras…). |

## o2viewmodel · el estado de cada pantalla
| Clase | Qué hace |
| :--- | :--- |
| `SplashViewModel` | La tarea que comprueba la conexión y va contando el progreso. |
| `ListadoLugaresViewModel` | La lista que enseña la tabla, el texto del buscador y la categoría del filtro. `buscarAsync()` busca en segundo plano. |
| `FormularioLugarViewModel` | Una propiedad por campo del formulario. `guardar()` las junta en un `LugarDTO` y llama al Service. |
| `MunicipiosViewModel` | Lista de municipios y los tres campos del alta. |

## o3service · las reglas
| Clase | Qué hace |
| :--- | :--- |
| `LugaresService` | `validar()` comprueba todas las reglas de un lugar y devuelve los datos limpios. Después inserta, modifica o borra con el repositorio. |
| `MunicipiosService` | Lo mismo para municipios (código INE de 5 cifras, nombre y provincia obligatorios). |
| `ConexionService` | Comprueba que hay conexión (lo usa la pantalla de carga). |
| `DatosNoValidosException` | Error con un mensaje para enseñarlo tal cual: «- El nombre es obligatorio.» |
| `ErroresBD` | Los códigos de error de PostgreSQL que nos importan: `23505` repetido, `23503` clave foránea, `23514` CHECK. |
| `Textos` | Ayudas: quitar espacios, «vacío» → `null`, comprobar longitudes. |

## o4repository · el SQL
| Clase | Qué hace |
| :--- | :--- |
| `bbdd/ConexionBD` | Lee `bd.properties` y abre conexiones (cifradas si la base de datos no está en tu PC). `ponerParametros` rellena los `?`. |
| `modelo/Lugar`, `modelo/Municipio` | Una fila de cada tabla: atributos, getters y setters. |
| `LugaresRepository` | Todo el SQL de lugares: `crear`, `modificar`, `eliminar`, `buscarPorId` y `buscar(texto, categoria)`. |
| `MunicipiosRepository` | Todo el SQL de municipios: `listarTodos`, `crear` y `eliminar`. |
| `exceptions/...` | `PreexistingEntityException` («ya existe») y `NonexistentEntityException` («ya no existe»), como las de JPA de clase. |

## Las 6 ideas que se repiten

**1. `record` (en los DTO).** Una clase de datos en una línea: Java crea solo el constructor, los getters (`lugar.nombre()`, sin `get`), `equals` y `toString`. Los datos no se pueden cambiar después.
```java
public record MunicipioDTO(String codigoIne, String nombre, String provincia) { }
```

**2. `enum` (Categoria).** Una lista cerrada de valores. En la base de datos se guarda el nombre (`"FARMACIA"`) y se recupera con `Categoria.valueOf("FARMACIA")`.

**3. `try-with-resources` (en los repositorios).** Lo que se abre en el paréntesis se cierra solo al terminar, aunque haya un error. Como al trabajar con ficheros.
```java
try (Connection con = ConexionBD.abrir();
     PreparedStatement ps = con.prepareStatement(sql)) {
    ...
}   // aquí se cierran ps y con
```

**4. `PreparedStatement` con `?`.** Los valores nunca se pegan dentro del texto SQL; van aparte. Así nadie puede colar SQL desde un campo del formulario.
```java
String sql = "DELETE FROM dalevida_base.lugares WHERE id = ?";
ConexionBD.ponerParametros(ps, id);
```

**5. Binding y `Task` (JavaFX).**
- `bindBidirectional`: la caja de texto y la propiedad del ViewModel siempre valen lo mismo; si cambia una, cambia la otra.
- `Task`: lo que tarda (hablar con Supabase) se hace en otro hilo. Al acabar bien, `setOnSucceeded` rellena la lista y la tabla se repinta sola.

**6. Excepciones que suben y se traducen.** El repositorio deja pasar la `SQLException`. El Service mira su código (`getSQLState()`) y la cambia por un error entendible («No se puede borrar La Bañeza: todavía tiene lugares»). El controlador la recoge con `try/catch` y la enseña con `Dialogos`.
