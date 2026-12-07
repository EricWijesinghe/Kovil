-- F17-03 product auto-categorization (ADR-037). Suggestion only: products.category_id changes
-- only when staff overrides in review. Reuses product:review permission (no new seed needed).
CREATE TABLE product_category_suggestion (
    product_id              BIGINT           PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
    suggested_category_id   BIGINT           NOT NULL REFERENCES categories(id),
    confidence              DOUBLE PRECISION NOT NULL CHECK (confidence >= 0 AND confidence <= 1),
    source                  TEXT             NOT NULL CHECK (source IN ('RULES', 'EMBEDDING')),
    overridden_category_id  BIGINT           REFERENCES categories(id),
    decided_by              BIGINT           REFERENCES users(id),
    decided_at              TIMESTAMPTZ,
    created_at              TIMESTAMPTZ      NOT NULL DEFAULT now()
);
