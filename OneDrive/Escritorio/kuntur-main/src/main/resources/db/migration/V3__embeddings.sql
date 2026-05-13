-- Columna para almacenar el vector de embedding (1536 dims = text-embedding-3-small)
ALTER TABLE servicios
    ADD COLUMN IF NOT EXISTS embedding vector(1536);

-- Índice HNSW para búsqueda aproximada eficiente
CREATE INDEX IF NOT EXISTS idx_servicio_embedding_hnsw
    ON servicios USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
