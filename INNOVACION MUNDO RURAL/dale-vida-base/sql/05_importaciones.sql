-- =====================================================================
--  05 · COLUMNAS PARA LOS DATOS IMPORTADOS (de la Junta, etc.)
--
--  fuente:        de dónde viene el lugar. NULL = dado de alta a mano.
--                 Ej: 'JCCM_RURALES' = alojamientos rurales de la Junta de CLM.
--  id_en_fuente:  cómo se reconoce ESE lugar dentro de su fuente. Sirve para que
--                 importar el mismo fichero otra vez actualice en vez de duplicar.
--
--  Se puede ejecutar varias veces.
-- =====================================================================

ALTER TABLE dalevida_base.lugares ADD COLUMN IF NOT EXISTS fuente       VARCHAR(30);
ALTER TABLE dalevida_base.lugares ADD COLUMN IF NOT EXISTS id_en_fuente VARCHAR(400);

-- No puede haber dos lugares con la misma fuente y el mismo id_en_fuente.
-- (Los lugares dados de alta a mano tienen las dos a NULL y no cuentan.)
CREATE UNIQUE INDEX IF NOT EXISTS ux_lugares_fuente
    ON dalevida_base.lugares (fuente, id_en_fuente);

-- O las dos columnas o ninguna.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_lugares_fuente') THEN
        ALTER TABLE dalevida_base.lugares ADD CONSTRAINT ck_lugares_fuente
            CHECK ((fuente IS NULL) = (id_en_fuente IS NULL));
    END IF;
END
$$;
