---
tags: [dalevida, proyecto-base, receta]
actualizado: 2026-12-12
---
# Receta para una tabla nueva

Pasos para añadir algo nuevo (por ejemplo, **eventos** de un pueblo: fiestas, mercados…) siguiendo el mismo camino que `lugares`. Ve de abajo arriba y prueba cada paso antes de seguir.

Volver a [[Capas del proyecto base]] · [[00 Inicio]].

## 1. Base de datos: `sql/04_eventos.sql`
- `CREATE TABLE IF NOT EXISTS dalevida_base.eventos (...)` con `PRIMARY KEY`, `NOT NULL`, `CHECK` y la `FOREIGN KEY` a `municipios` si toca.
- Permisos y RLS, copiando de `02_seguridad.sql`:
  ```sql
  GRANT SELECT, INSERT, UPDATE, DELETE ON dalevida_base.eventos TO dalevida_base_app;
  ALTER TABLE dalevida_base.eventos ENABLE ROW LEVEL SECURITY;
  CREATE POLICY app_gestiona_eventos ON dalevida_base.eventos
      FOR ALL TO dalevida_base_app USING (true) WITH CHECK (true);
  ```
- Ejecútalo en Supabase (SQL Editor). Para Docker, añade la línea en `compose.yaml` y haz `docker compose down -v` y `up -d`.

## 2. o4repository
- `modelo/Evento.java`: una fila (atributos + getters/setters + constructor desde el DTO).
- `EventosRepository.java`: copia `LugaresRepository` y cambia el SQL. **Siempre `?`**, nunca pegar valores en el texto.

## 3. o0dto
- `EventoDTO.java` (record) con constructor desde `Evento`.

## 4. o3service
- `EventosService.java`: `validar()` con las mismas reglas que los `CHECK`, y la traducción de errores (`ErroresBD`).
- **Test**: `src/test/.../EventosServiceTest.java` con un caso bueno y uno por regla. No necesita base de datos.

## 5. o2viewmodel
- `ListadoEventosViewModel` y/o `FormularioEventoViewModel`: propiedades, `ObservableList`, y las consultas en una `Task`.

## 6. o1controller + pantalla
- `eventos-listado.fxml` en `src/main/resources/es/dalevida/base/` (copia `lugares-listado.fxml`).
- `ListadoEventosController.java`: bindings, columnas de la tabla y botones.
- En `principal.fxml` un botón nuevo en el menú y en `PrincipalController` su método `mostrarEventos()`.

## 7. Documentar (no te lo saltes)
- Nota en la Bitácora con la fecha: qué, por qué y cómo probarlo.
- Actualizar [[Capas del proyecto base]] si cambia algo de la estructura, y [[Pendientes]].

## Ojo con…
- **Categorías nuevas de lugar**: se añaden en `Categoria.java` **y** en el `CHECK ck_lugares_categoria` de la tabla (con `ALTER TABLE ... DROP CONSTRAINT ...; ADD CONSTRAINT ...`).
- **Una columna nueva** en una tabla que ya existe: `ALTER TABLE dalevida_base.lugares ADD COLUMN ...` en un script nuevo (no cambies `01_tablas.sql` a mano en Supabase: ya se ejecutó).
