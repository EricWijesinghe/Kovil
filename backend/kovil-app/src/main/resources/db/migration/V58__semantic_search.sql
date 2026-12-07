-- V58: semantic search rerank (F17-04, ADR-037). Embeddings stay in-region (pgvector on RDS).
-- shortcut: pgvector block is skipped when the extension is missing (plain postgres:17 test images); the
-- hybrid SQL is only emitted when an embedder returns a vector, so a skipped schema is never read.
-- Upgrade to a hard CREATE EXTENSION once every test image ships pgvector.
SET lock_timeout = '3s';

DO $$
BEGIN
    CREATE EXTENSION IF NOT EXISTS vector;
    ALTER TABLE products ADD COLUMN IF NOT EXISTS embedding vector(1024);
    CREATE INDEX IF NOT EXISTS products_embedding_hnsw ON products
        USING hnsw (embedding vector_cosine_ops) WHERE embedding IS NOT NULL;
EXCEPTION WHEN undefined_file THEN
    RAISE NOTICE 'pgvector not installed: semantic search schema skipped';
END
$$;

-- Off by default: flag is fail-closed and the query embedder is a noop until ai adapter is configured.
INSERT INTO feature_flag (key, enabled, rollout_pct, kill_switch)
VALUES ('search.semantic', FALSE, 100, FALSE)
ON CONFLICT (key) DO NOTHING;
