-- SOLO PRUEBAS: datos inventados alrededor del punto (39.000, -3.000).
-- Distancias aproximadas: 0,001° de latitud ≈ 111 m.

INSERT INTO dalevida.municipio (codigo_ine, nombre, provincia, lat, lon) VALUES
    ('99001', 'Villaprueba',  'Provincia de Prueba', 39.000, -3.000),
    ('99002', 'Otraprueba',   'Provincia de Prueba', 39.050, -3.000),
    ('99003', 'Lejosprueba',  'Provincia de Prueba', 39.500, -3.000);

INSERT INTO dalevida.lugar (id, categoria_codigo, municipio_ine, nombre, lat, lon, telefono, web, horario, fuente) VALUES
    -- ≈ 111 m · abierta siempre
    ('00000000-0000-0000-0000-000000000001', 'FARMACIA',     '99001', 'Farmacia Centro',  39.0010, -3.0000,
     '+34 900 000 001', 'https://farmacia.example', '24/7', 'MANUAL'),
    -- ≈ 250 m
    ('00000000-0000-0000-0000-000000000002', 'SUPERMERCADO', '99001', 'Tienda de la Plaza', 39.0020, -3.0010,
     NULL, NULL, 'Mo-Sa 09:00-21:00', 'MANUAL'),
    -- ≈ 5,5 km · sin horario
    ('00000000-0000-0000-0000-000000000003', 'FARMACIA',     '99002', 'Farmacia Otraprueba', 39.0500, -3.0000,
     NULL, NULL, NULL, 'MANUAL'),
    -- ≈ 55 m pero OCULTA: no debe salir nunca
    ('00000000-0000-0000-0000-000000000004', 'FARMACIA',     '99001', 'Farmacia Cerrada Definitivamente', 39.0005, -3.0000,
     NULL, NULL, NULL, 'MANUAL'),
    -- ≈ 55 km: fuera de cualquier radio permitido
    ('00000000-0000-0000-0000-000000000005', 'FARMACIA',     '99003', 'Farmacia Lejos', 39.5000, -3.0000,
     NULL, NULL, NULL, 'MANUAL');

UPDATE dalevida.lugar SET oculto = true WHERE id = '00000000-0000-0000-0000-000000000004';
