-- =====================================================================
--  03 · DATOS DE EJEMPLO (para tener algo que ver al arrancar)
--
--  Los municipios son reales (código INE oficial).
--  Los lugares son INVENTADOS: llevan "(ejemplo)" en el nombre.
--  Se pueden borrar desde la aplicación cuando haya datos de verdad.
--  Se puede ejecutar varias veces: no duplica nada.
-- =====================================================================

INSERT INTO dalevida_base.municipios (codigo_ine, nombre, provincia) VALUES
    ('24089', 'León',                 'León'),
    ('24010', 'La Bañeza',            'León'),
    ('24008', 'Astorga',              'León'),
    ('24142', 'San Andrés del Rabanedo', 'León'),
    ('34120', 'Palencia',             'Palencia'),
    ('47186', 'Valladolid',           'Valladolid'),
    ('49275', 'Zamora',               'Zamora'),
    ('13034', 'Ciudad Real',          'Ciudad Real'),
    ('13005', 'Alcázar de San Juan',  'Ciudad Real')
ON CONFLICT (codigo_ine) DO NOTHING;

-- Solo se insertan si la tabla de lugares está vacía.
INSERT INTO dalevida_base.lugares
    (nombre, categoria, codigo_ine, direccion, telefono, horario, latitud, longitud)
SELECT * FROM (VALUES
    ('Farmacia Plaza Mayor (ejemplo)', 'FARMACIA',     '24010', 'Plaza Mayor 1',        '987 000 001', 'L-V 9:30-14:00 y 17:00-20:00', 42.300100, -5.897800),
    ('Centro de salud (ejemplo)',      'CENTRO_SALUD', '24010', 'Calle del Ejemplo 5',  '987 000 002', 'L-V 8:00-15:00',               42.298500, -5.901200),
    ('Cajero de la plaza (ejemplo)',   'CAJERO',       '24008', 'Plaza de España 2',    NULL,          '24 horas',                     42.458900, -6.056300),
    ('Casa rural El Roble (ejemplo)',  'ALOJAMIENTO',  '24008', 'Camino Viejo s/n',     '+34 600 000 003', NULL,                       42.455000, -6.060000),
    ('Muralla romana (ejemplo)',       'MONUMENTO',    '24008', NULL,                   NULL,          'Siempre abierto',              42.457600, -6.053100),
    ('Ruta del río (ejemplo)',         'RUTA',         '13005', 'Salida junto al puente', NULL,        NULL,                           NULL,      NULL)
) AS ejemplo (nombre, categoria, codigo_ine, direccion, telefono, horario, latitud, longitud)
WHERE NOT EXISTS (SELECT 1 FROM dalevida_base.lugares);
