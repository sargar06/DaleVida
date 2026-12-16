# SPEC · Innovación Mundo Rural «Dale Vida»

Índice de la documentación: [[00 Inicio]]
## Apartados 2 (Servicios cercanos) y 6 (Turismo y recursos del entorno)

> Fase 1 de la guía: contrato de especificación y fronteras. **No se escribe código hasta que el equipo apruebe este documento.**
> Estado: borrador para discutir con el equipo.
>
> Documentos relacionados: [`ARQUITECTURA.md`](ARQUITECTURA.md) (pila y capas), [`SEGURIDAD.md`](SEGURIDAD.md) (requisitos de seguridad) y [`GUIA_INICIO.md`](GUIA_INICIO.md) (cómo empezar).

---

## 0. La idea que ordena todo

Los apartados 2 y 6 son, en el fondo, **el mismo problema**: «enséñame lugares útiles cerca de mí, con su información fiable y cómo llegar».

| Apartado | Qué es para el sistema |
| :--- | :--- |
| 2 · Servicios cercanos | Lugares de categoría *servicio* (farmacia, centro de salud, gasolinera…) |
| 6 · Turismo | Lugares de categoría *turismo* (alojamiento, restaurante, patrimonio, espacio natural) **+ rutas** (líneas, no puntos) |

Por eso proponemos **un único núcleo «Lugares»** (modelo, base de datos, API y pantalla de mapa) y dos módulos encima que solo cambian filtros, fichas y textos. Ventaja extra: el apartado 5 (aparcamientos, puntos de recarga) y el 3 (directorio de profesionales) también son «lugares», así que el resto del equipo puede reutilizar el mismo núcleo en vez de hacer tres mapas distintos.

---

## 1. Qué hace el sistema

### 1.1 Núcleo común (Lugares)
- Elegir ubicación: GPS del móvil **o** seleccionar el municipio de una lista (mucha gente mayor no da permiso de GPS).
- Ver lugares en **mapa y en lista**, ordenados por distancia, con filtro por categoría y radio (5 / 10 / 25 / 50 km).
- Ficha de lugar: nombre, categoría, dirección, teléfono (pulsar = llamar), web, horario, distancia y botón **«Cómo llegar»**, que abre la app de mapas del móvil.
- Indicador **«Abierto ahora / Cerrado / Horario desconocido»**.
- **Funciona sin cobertura**: guarda en el móvil los últimos datos consultados del municipio (en zonas rurales la cobertura falla justo cuando más se necesita).
- Favoritos guardados en el propio dispositivo.
- Atribución visible de las fuentes de datos (obligatoria por licencia, ver §4.3).

### 1.2 Apartado 2 · Servicios cercanos
| Categoría | Valor específico para el mundo rural |
| :--- | :--- |
| Centros de salud / consultorios | Consultorios locales que abren solo ciertos días: horario semanal visible y «próximo día que abre». |
| Farmacias | La más cercana aunque esté en otro pueblo; botiquines rurales. |
| Supermercados / tiendas | Incluye tiendas pequeñas de pueblo, no solo cadenas. |
| Gasolineras | **Precio del combustible** del día (API oficial del Ministerio, ver §4.2) y ordenar por precio o distancia. |
| Bancos y cajeros | Cajeros y oficinas; en la ampliación, días de paso del **bus financiero / oficina móvil**. |
| Correos y oficinas administrativas | Correos, ayuntamiento, oficina comarcal; horarios de atención. |

- Botón rápido **«¿Qué tengo más cerca?»**: el lugar más próximo de cada categoría esencial en una sola pantalla.

### 1.3 Apartado 6 · Turismo y recursos del entorno
| Categoría | Qué se muestra |
| :--- | :--- |
| Rutas senderistas | Trazado en el mapa, distancia, desnivel, dificultad, tipo (GR / PR / SL), circular o lineal; descarga del track en **GPX**. |
| Alojamientos rurales | Casas rurales, albergues, campings, con contacto y web. |
| Restaurantes cercanos | Restaurantes y bares con horario y teléfono. |
| Patrimonio histórico | Iglesias, castillos, yacimientos, monumentos; texto breve e imagen si existen en fuentes abiertas. |
| Espacios naturales | Parques, reservas, espacios protegidos, miradores, áreas recreativas. |

- Pantalla **«Qué ver cerca»**: mezcla de rutas, patrimonio y naturaleza alrededor del municipio elegido.

---

## 2. Qué NO hace (lista negativa)

Todo lo que esté aquí queda **fuera** aunque «sea fácil añadirlo». Si alguien lo quiere, se discute y se cambia este documento antes de programarlo.

1. **No hace reservas ni pagos.** Para reservar un alojamiento o restaurante se enlaza a su teléfono o web.
2. **No tiene reseñas, valoraciones ni comentarios de usuarios** (exigen moderación y generan riesgos legales).
3. **No navega paso a paso.** «Cómo llegar» delega en Google Maps / OsmAnd / la app de mapas del móvil.
4. **No pide cita médica ni guarda datos de salud.** Solo informa de dónde está y cuándo abre el centro.
5. **No sigue la ubicación en segundo plano** ni la guarda en el servidor: la posición se usa solo para la consulta en curso.
6. **No obliga a crear cuenta** para consultar. Todo lo público se lee sin login. Las únicas cuentas son las de los gestores municipales en el panel de escritorio (C#).
7. **No copia datos de Google Maps** ni de webs de terceros (*scraping*): solo fuentes abiertas o con licencia que lo permita.
8. **No muestra publicidad** ni posiciona lugares a cambio de dinero.
9. **No permite subir archivos** (fotos, documentos) en este alcance: elimina una categoría entera de ataques.
10. **Los clientes no acceden directamente a la base de datos** (Supabase): todo pasa por la API Java.
11. **No resuelve las farmacias de guardia automáticamente** en el MVP: no existe una API nacional única (cada colegio provincial publica a su manera). Queda como ampliación.

---

## 3. Criterios de aceptación verificables

| # | Criterio | Cómo se comprueba |
| :--- | :--- | :--- |
| CA-1 | Con un municipio seleccionado, la lista de servicios carga en < 2 s con conexión y aparece ordenada por distancia. | Prueba manual + test de la API. |
| CA-2 | Sin conexión, la app muestra los últimos datos guardados del municipio con el aviso «Datos de dd/mm/aaaa». | Modo avión en el móvil. |
| CA-3 | El radio máximo aceptado es 50 km; latitud ∈ [-90, 90], longitud ∈ [-180, 180]; categoría de una lista cerrada. Fuera de eso: `400`. | Tests de validación. |
| CA-4 | Un lugar que no existe devuelve `404` con el formato de error estándar. | Test de la API. |
| CA-5 | Si un lugar no tiene horario, se muestra «Horario desconocido», nunca «Cerrado». | Test unitario del cálculo de «abierto ahora». |
| CA-6 | El precio de combustible muestra su fecha de actualización y no se muestra si tiene más de 48 h. | Test unitario. |
| CA-7 | Una ruta descargada en GPX se abre sin errores en otra app (Wikiloc, OsmAnd). | Prueba manual. |
| CA-8 | La atribución «© OpenStreetMap contributors» es visible en el mapa. | Revisión visual. |
| CA-9 | La app se puede usar con letra grande del sistema y lector de pantalla (público mayor). | Prueba con TalkBack y tamaño de fuente máximo. |

### Formato único de error de la API (RFC 9457 · Problem Details)
```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "El recurso solicitado no existe.",
  "instance": "/api/v1/lugares/6f1c…",
  "codigo": "RECURSO_NO_ENCONTRADO"
}
```
- `400` entrada inválida · `401` sin token válido o sin MFA · `403` gestor sin permiso de rol · `404` no existe **o es de otro municipio** · `412` otra persona editó antes · `429` demasiadas peticiones · `500` error genérico **sin traza interna**.
- Un recurso ajeno devuelve **exactamente el mismo `404`** que uno inexistente.

---

## 4. Tecnologías y estructura

Decidido por el equipo: **backend Java**, **cliente de escritorio C#**, **móvil Kotlin / Compose Multiplatform**, **base de datos Supabase** y **estructura por capas de Acceso a Datos**. La concreción está en:

| Tema | Documento |
| :--- | :--- |
| Pila, capas, estructura de carpetas, estándares de código, API | [`ARQUITECTURA.md`](ARQUITECTURA.md) |
| Requisitos de seguridad, modelo de amenazas y pruebas | [`SEGURIDAD.md`](SEGURIDAD.md) |
| Supabase, tablas SQL, entidades, primer endpoint, APIs externas | [`GUIA_INICIO.md`](GUIA_INICIO.md) |

### 4.1 Fuentes de datos (todas abiertas)

| Necesidad | Fuente | Notas |
| :--- | :--- | :--- |
| Farmacias, salud, supermercados, bancos, cajeros, Correos, ayuntamientos | **OpenStreetMap** vía **Overpass API** | Etiquetas `amenity=pharmacy`, `clinic`/`doctors`, `shop=supermarket`/`convenience`, `amenity=bank`/`atm`/`post_office`/`townhall` |
| Gasolineras y precios | **API REST de precios de carburantes del Ministerio** | Oficial, gratuita, sin clave, actualización diaria |
| Rutas senderistas | OSM (relaciones `route=hiking`, GR/PR/SL) | Trazado completo para dibujar y exportar GPX |
| Alojamientos y restaurantes | OSM (`tourism=guest_house`/`chalet`/`camp_site`/`hostel`, `amenity=restaurant`/`bar`) | Completar con datos abiertos autonómicos si existen |
| Patrimonio | OSM (`historic=*`) + Wikidata/Wikipedia | Citar fuente (CC BY-SA) |
| Espacios naturales | OSM (`boundary=protected_area`, `leisure=nature_reserve`) | Opcional: Red Natura 2000 (MITECO) |
| Municipios | INE + Nomenclátor del IGN | Código INE y coordenadas |

La app **nunca** consulta estas fuentes directamente: un importador del backend las descarga una vez al día y las guarda en nuestra base de datos.

**Licencias:** OSM bajo ODbL, con «© OpenStreetMap contributors» visible. Wikipedia bajo CC BY-SA. Datos del Ministerio con reutilización libre citando la fuente.

---

## 5. Fases de entrega

| Fase | Contenido |
| :--- | :--- |
| **Sprint 0 · Bases** | Supabase, migraciones, esqueleto de la API por capas, contrato v1, CI y seguridad base (GUIA_INICIO §8) |
| **MVP** | Núcleo Lugares + apartado 2 sin precios + apartado 6 con alojamientos, restaurantes y patrimonio. Móvil: selector de municipio, mapa, lista, ficha, «Cómo llegar», caché offline. Panel WPF: login con MFA, listar y editar lugares de mis municipios, con auditoría |
| **Iteración 2** | Gasolineras con precio, rutas con trazado y GPX, «¿Qué tengo más cerca?», «Qué ver cerca» |
| **Ampliación** | Farmacias de guardia por provincia, bus financiero / Correos rural, negocios que editan su propia ficha |

---

## 6. Riesgos conocidos

| Riesgo | Mitigación |
| :--- | :--- |
| En pueblos pequeños OSM está incompleto | Los ayuntamientos corrigen desde el panel (`verificado`); se contribuye de vuelta a OSM |
| Horarios de consultorios que cambian por temporada | Fecha de actualización visible y teléfono siempre a mano |
| Overpass caído o lento | Importación diaria + caché: se sirven los datos del día anterior |
| Mapa en Compose Multiplatform poco maduro | Prueba técnica la primera semana; plan B en ARQUITECTURA §6 |
| Límites del plan gratuito de Supabase (conexiones, pausa por inactividad) | *Pool* pequeño; el proyecto de entrega se mantiene activo |
| Público mayor y poco tecnológico | Letra y botones grandes, pocas pantallas, municipio sin GPS, llamada con un toque |

---

## 7. Decisiones abiertas para el equipo

1. **¿Zona piloto?** (comarca o provincia) — define qué se importa y con qué se prueba.
2. **¿Compartimos el núcleo «Lugares» con los apartados 3 y 5?** (recomendado).
3. **¿El cliente C# puede ser WPF (solo Windows)** o el profesorado exige multiplataforma o web (Avalonia / Blazor)?
4. **¿Android + iOS o solo Android?** Depende de si alguien tiene Mac para compilar iOS.
5. **Frameworks propuestos** (Spring Boot, WPF + CommunityToolkit.Mvvm, Compose Multiplatform + Ktor + Room): ¿aprobados?
