---
tags: [dalevida, decisiones]
actualizado: 2026-12-14 (D-12 a D-17)
---
# Decisiones (y por qué)

Cada decisión técnica importante, en tres líneas: qué se decidió, por qué, y qué implica.
**Si alguien quiere cambiar una, que añada una nueva que la sustituya.** No se borra la vieja: así se ve la historia.
Volver a [[00 Inicio]].

---

### D-01 · Estructura por capas de Acceso a Datos
- **Qué:** paquetes `o0dto`, `o1controller`, `o3service` y `o4repository`. La capa `o2viewmodel` queda para los clientes (WPF y móvil).
- **Por qué:** es la que conoce todo el equipo. Así no hay que aprender una estructura nueva.
- **Implica:** `ArquitecturaTest` falla si una capa se salta a otra.

### D-02 · Java 25 + Spring Boot 4.2
- **Qué:** la última versión LTS de Java y la versión estable actual de Spring.
- **Por qué:** tienen soporte largo, *virtual threads* y validación integrada en los controladores.
- **Implica:** hay que instalar el JDK 25. Con Java 21 no compila: el `pom.xml` lo impide a propósito.

### D-03 · Supabase solo como base de datos y login
- **Qué:** nuestras tablas están en un esquema privado (`dalevida`), **no** en `public`. La API automática de Supabase (Data API) no las ve.
- **Por qué:** si las tablas estuvieran en `public`, cualquiera con la clave publicable podría leerlas o modificarlas sin pasar por nuestra API.
- **Implica:** los clientes **solo** hablan con nuestra API Java. Nunca directamente con Supabase, salvo para hacer login.

### D-04 · Dos usuarios de base de datos
- **Qué:** `postgres` solo aplica migraciones (Flyway). La API funciona con `dalevida_app`, que solo tiene los permisos justos. Por ejemplo, no puede borrar lugares ni modificar la auditoría.
- **Por qué:** si alguien encontrara un fallo en la API, el daño estaría limitado por esos permisos.
- **Implica:** si una tabla nueva necesita permisos, se dan en una migración nueva. `PermisosBaseDatosTest` lo vigila.

### D-05 · PostGIS en el esquema extensions
- **Qué:** todo el SQL espacial va cualificado: `extensions.st_distance`, `extensions.geography`.
- **Por qué:** así lo tiene Supabase. Lo imitamos en local y en los tests para que el mismo SQL funcione en todas partes.
- **Implica:** la imagen `postgis/postgis` trae PostGIS en `public`, así que un script lo quita antes de las migraciones. Ver [[Mapa del codigo#infra/ · base de datos local]].

### D-06 · Oculto = inexistente (404, nunca 403)
- **Qué:** si un lugar está oculto, la API responde exactamente lo mismo que si no existiera.
- **Por qué:** un 403 confirmaría que ese id existe. Es la regla anti-IDOR de la guía (fase 3).
- **Implica:** `LugaresApiTest` compara las dos respuestas y deben ser idénticas.

### D-07 · Si falta configuración, no arranca
- **Qué:** `ComprobadorConfiguracion` revisa las 7 variables antes de arrancar.
- **Por qué:** es mejor un error claro al principio que un fallo raro a mitad de una petición (*fail-fast*, fase 2 de la guía).
- **Implica:** una variable nueva se añade en tres sitios: `.env.example`, `ComprobadorConfiguracion.OBLIGATORIAS` y `application.yml`.

### D-08 · Errores en formato estándar RFC 9457
- **Qué:** todos los errores salen como `application/problem+json` con `status`, `title` y `detail`. Algunos llevan además un `codigo` propio.
- **Por qué:** los clientes C# y Kotlin pueden tratar todos los errores igual, y nunca se filtran trazas ni nombres de tablas.

### D-09 · Horario «DESCONOCIDO» antes que inventar
- **Qué:** si el horario no existe o no se entiende, el estado es DESCONOCIDO.
- **Por qué:** decirle a alguien de un pueblo que la farmacia está abierta cuando no lo está es peor que no decir nada.

### D-10 · Contrato primero (OpenAPI)
- **Qué:** `contracts/openapi.yaml` se escribe **antes** que el código del endpoint.
- **Por qué:** los tres trabajamos en paralelo (API, panel y móvil). El contrato es el acuerdo entre las partes.
- **Implica:** los clientes se generan desde el contrato y no se escriben a mano.

### D-11 · Sin @Validated en los controladores
- **Qué:** las anotaciones `@Min`, `@Max`, etc. van directamente en los parámetros, sin `@Validated` en la clase.
- **Por qué:** Spring 7 ya valida esos parámetros por su cuenta y responde 400. Con `@Validated` se activaría otro mecanismo más antiguo, que lanza una excepción distinta; nuestro manejador la convertiría en un 500 en vez de un 400.

### D-12 · Municipios desde Wikidata, como migración
- **Qué:** los 8.140 municipios se cargan con una migración (`V4`), generada desde Wikidata con un script.
- **Por qué:** casi no cambian, y así todas las bases de datos (local, tests, Supabase) tienen exactamente los mismos. Wikidata se puede descargar automáticamente y es de dominio público. El nomenclátor del IGN exige un formulario.
- **Implica:** para actualizarlos, migración nueva. Ver [[Municipios]].

### D-13 · Importador: todo o nada y con umbrales
- **Qué:** cada provincia se guarda en una sola transacción. Si desaparecen o se mueven más del 20 % de las gasolineras que ya había, se para sin tocar nada.
- **Por qué:** SEGURIDAD §5. Una respuesta rota del Ministerio no debe vaciar el mapa de un pueblo.
- **Implica:** si un día se aborta, hay que mirar el motivo en el log y en la tabla `importacion` antes de forzar nada. Ver [[Importador de carburantes]].

### D-14 · Búsqueda sin tildes
- **Qué:** el buscador de municipios usa `dalevida.sin_tildes()` (extensión `unaccent` de PostgreSQL). Primero salen los que empiezan por el texto.
- **Por qué:** en el móvil nadie escribe tildes. «alcazar» tiene que encontrar «Alcázar de San Juan».
- **Implica:** es una consulta SQL escrita a mano (`@Query`). Los comodines `%` y `_` se escapan en el servicio.

### D-15 · Mockito como agente en los tests
- **Qué:** `pom.xml` carga Mockito con `-javaagent` al lanzar los tests.
- **Por qué:** Java 25 avisa de que pronto no dejará que Mockito se «enganche» solo a mitad de ejecución. Así ya está preparado.

### D-16 · Primero el proyecto base
- **Qué:** se empieza por `dale-vida-base/`: una aplicación JavaFX con las capas de Acceso a Datos (incluida `o2viewmodel`) y JDBC directo contra Supabase. El backend Spring Boot de `dale-vida/` se queda guardado, sin borrar, para más adelante.
- **Por qué:** el equipo solo ha dado en clase JavaFX + JPA/JDBC. Con Spring, la API y sus tests, nadie podría tocar el código todavía. Mejor una base pequeña que se entiende entera.
- **Implica:** la aplicación habla directamente con la base de datos, así que la seguridad está en PostgreSQL: usuario con lo justo (`dalevida_base_app`), RLS y `CHECK`. Las contraseñas van en `bd.properties`, fuera de Git. Esquema propio (`dalevida_base`) para no chocar con el del backend. Ver [[Capas del proyecto base]].

### D-17 · Datos abiertos de la Junta con un importador aparte
- **Qué:** los alojamientos rurales de Castilla-La Mancha se cargan con un **programa aparte** (`importacion/ImportarAlojamientosRurales`, con su `main()`), no con un botón en la aplicación. Se ejecuta a mano desde NetBeans. Cada fila importada lleva `fuente` e `id_en_fuente` para poder volver a importar sin duplicar.
- **Por qué:** importar es una tarea del equipo, no del usuario de la aplicación. Así la aplicación no cambia y nadie puede cargar un fichero cualquiera desde ella. Se reutiliza la misma `validar()` del formulario.
- **Implica:** los datos son de la **Junta de Comunidades de Castilla-La Mancha** con licencia **CC BY-SA 3.0 ES**: hay que **citar la fuente** donde se muestren y, si se publican modificados, con la misma licencia. Ver [[Importar datos abiertos]].
