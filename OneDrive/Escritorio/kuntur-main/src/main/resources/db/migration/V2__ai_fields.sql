-- Agregar campo de calificación promedio si no existe
ALTER TABLE servicios
    ADD COLUMN IF NOT EXISTS calificacion_promedio DOUBLE PRECISION NOT NULL DEFAULT 0;

-- Campos para resúmenes generados por IA
ALTER TABLE servicios
    ADD COLUMN IF NOT EXISTS resumen_calificaciones TEXT,
    ADD COLUMN IF NOT EXISTS resumen_actualizado_en TIMESTAMP;

-- Índice para acelerar las consultas RAG
CREATE INDEX IF NOT EXISTS idx_servicio_activo_rating
    ON servicios(activo, calificacion_promedio DESC);
