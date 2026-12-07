-- CMS for blog, news and landing pages. Localised text lives in jsonb keyed by locale (ADR-029).

INSERT INTO permission (code, description) VALUES
    ('content:write', 'Create and edit CMS pages'),
    ('content:publish', 'Publish and unpublish CMS pages')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'content:write'), ('ADMIN', 'content:publish'),
    ('STAFF', 'content:write'), ('STAFF', 'content:publish')
ON CONFLICT DO NOTHING;

CREATE TABLE content_page (
    id         UUID PRIMARY KEY,
    kind       TEXT        NOT NULL CHECK (kind IN ('BLOG','NEWS','LANDING')),
    slug       TEXT        NOT NULL CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$' AND length(slug) <= 96),
    status     TEXT        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    title      JSONB       NOT NULL CHECK (jsonb_typeof(title) = 'object'),   -- {"ko": "...", "en": "..."}
    body       JSONB       NOT NULL CHECK (jsonb_typeof(body) = 'object'),    -- {"ko": [blocks]} structured blocks
    seo_meta   JSONB       NOT NULL DEFAULT '{}' CHECK (jsonb_typeof(seo_meta) = 'object'),
    publish_at TIMESTAMPTZ,
    created_by BIGINT      REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (kind, slug)
);
CREATE INDEX content_page_public ON content_page (kind, publish_at) WHERE status = 'PUBLISHED';
