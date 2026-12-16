-- =====================================================================
-- V3: categorías iniciales de los apartados 2 (SERVICIO) y 6 (TURISMO).
-- Deben coincidir con el enum CategoriaLugar (lo comprueba CategoriasSincronizadasTest).
-- Los apartados 3 y 5 añadirán las suyas con su propia migración.
-- =====================================================================
INSERT INTO dalevida.categoria (codigo, tipo, nombre, esencial) VALUES
    ('CENTRO_SALUD',      'SERVICIO', 'Centro de salud / consultorio', true),
    ('FARMACIA',          'SERVICIO', 'Farmacia',                      true),
    ('SUPERMERCADO',      'SERVICIO', 'Supermercado / tienda',         true),
    ('GASOLINERA',        'SERVICIO', 'Gasolinera',                    true),
    ('CAJERO',            'SERVICIO', 'Cajero automático',             true),
    ('BANCO',             'SERVICIO', 'Oficina bancaria',              false),
    ('CORREOS',           'SERVICIO', 'Oficina de Correos',            false),
    ('AYUNTAMIENTO',      'SERVICIO', 'Ayuntamiento',                  false),
    ('OFICINA_ADMIN',     'SERVICIO', 'Oficina administrativa',        false),
    ('ALOJAMIENTO_RURAL', 'TURISMO',  'Alojamiento rural',             false),
    ('RESTAURANTE',       'TURISMO',  'Restaurante / bar',             false),
    ('PATRIMONIO',        'TURISMO',  'Patrimonio histórico',          false),
    ('ESPACIO_NATURAL',   'TURISMO',  'Espacio natural',               false),
    ('MIRADOR',           'TURISMO',  'Mirador',                       false),
    ('AREA_RECREATIVA',   'TURISMO',  'Área recreativa',               false);
