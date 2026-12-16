---
tags: [dalevida, pendientes]
actualizado: 2026-12-12 (proyecto base)
---
# Pendientes

Lo que falta, por orden de prioridad. Al terminar una tarea, se tacha aquí y se explica en la [[00 Inicio#Bitácora|bitácora]].
Volver a [[00 Inicio]].

## Proyecto base
Lo primero ahora. Ver [[dale-vida-base/README|README del proyecto base]].
- [ ] **Crear el proyecto en Supabase** y conectar la aplicación ([[Supabase paso a paso]]). Probar que todo funciona igual que con Docker.
- [ ] Que **cada miembro del equipo** lo abra en NetBeans, pase los tests y lo arranque.
- [ ] Ejecutar en Supabase `sql/04_municipios_clm.sql` y `sql/05_importaciones.sql`, y lanzar el importador de alojamientos rurales ([[Importar datos abiertos]]).
- [ ] **Citar la fuente** («Datos: Junta de Comunidades de Castilla-La Mancha, CC BY-SA 3.0 ES») en la aplicación, por ejemplo en el pie del listado o en una ventana «Acerca de». Lo exige la licencia.
- [ ] El listado enseña como máximo 500 lugares: con 3.204 alojamientos hay que **filtrar** (por provincia o municipio) para verlos todos.
- [ ] Importador: ¿qué hacer con los alojamientos que **desaparecen** del CSV (cerrados)? Ahora se quedan. Idea: marcarlos como «no visto en la última importación».
- [ ] Siguientes ficheros de la Junta en CSV: **oficinas de turismo**, **hoteles** y **restaurantes** (mismo esquema que el de alojamientos).
- [ ] Decidir la **comarca piloto**. Ya están los 919 municipios de CLM; si es fuera de CLM, copiar los suyos de `dale-vida/backend/.../V4__municipios.sql`.
- [ ] Buscar **sin tildes** («alcazar» → «Alcázar»): extensión `unaccent`, como en [[Decisiones#D-14 · Búsqueda sin tildes]].
- [ ] Guardar en segundo plano (Task) también al pulsar Guardar, no solo al cargar.
- [ ] Siguiente tabla con la [[Receta para una tabla nueva]] (por ejemplo, horarios de autobús o eventos).
- [ ] Más adelante: pool de conexiones (HikariCP) y `sslmode=verify-full` con el certificado de Supabase.

## Próximo sprint (backend, aparcado de momento)
- [ ] **Probar el importador de carburantes contra el Ministerio real** desde un ordenador en España y guardar una respuesta real para los tests. Ver [[Importador de carburantes#Limitaciones conocidas]].
- [ ] **Decidir la provincia o comarca piloto** (SPEC, pregunta 1). De momento, `CARBURANTES_PROVINCIAS=13`.
- [ ] Mostrar el precio en la lista «cerca de mí» (filtro por combustible y orden por precio).
- [ ] Ocultar las gasolineras que lleven varios días sin aparecer en el Ministerio.
- [ ] **Importador de OpenStreetMap** (Overpass): farmacias, centros de salud, cajeros y lugares turísticos.
- [ ] **Límite de peticiones** (Bucket4j): que nadie pueda saturar la API.
- [ ] **Endpoints de gestión** (`/api/v1/gestion/**`): editar, verificar y ocultar lugares. Con login, `If-Match` para no pisar cambios de otro, y auditoría.
- [ ] **Dockerfile** multi-etapa, sin root, con *health check* (fases 5 y 6 de la guía).
- [ ] Test que compare `contracts/openapi.yaml` con la API real.

## Clientes
- [ ] Panel WPF (.NET 10): generar el cliente con Kiota desde el contrato.
- [ ] App móvil (Kotlin Multiplatform): generar el cliente y pintar la lista «cerca de mí».

## Seguridad / mantenimiento
- [ ] Fijar las acciones de GitHub por SHA ([[Integracion continua]]).
- [ ] Dependabot o Renovate para actualizar dependencias.
- [ ] Auditoría adversarial (fase 4 de la guía) cuando estén los endpoints de gestión.

## Hecho
- [x] Importador de alojamientos rurales de CLM (datos abiertos de la Junta) y municipios de CLM, 35 tests. Ver [[2026-12-14 Importador de alojamientos rurales]].
- [x] Proyecto base JavaFX + JDBC + Supabase, con 20 tests. Ver [[2026-12-12 Proyecto base JavaFX]].
- [x] Importador de carburantes, municipios de España y búsqueda sin tildes. Ver [[2026-12-12 Importador de carburantes]].
- [x] Sprint 0: base del backend, migraciones, seguridad, 62 tests y CI. Ver [[2026-12-12 Sprint 0 - backend base]].
