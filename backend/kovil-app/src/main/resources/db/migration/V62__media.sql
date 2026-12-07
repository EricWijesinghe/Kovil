-- V62: media upload pipeline (S3 presigned PUT, worker re-encode, moderation hook). Forward-only.
-- Rows hold object keys and ownership only. Bytes never enter Postgres. Public URLs are derived, not stored.
SET lock_timeout = '3s';

CREATE TABLE media_asset (
    id                UUID        PRIMARY KEY,
    owner_id          BIGINT      NOT NULL REFERENCES users(id),
    purpose           TEXT        NOT NULL CHECK (purpose IN ('PRODUCT','REVIEW','RETURN','SELLER_DOC','SUPPORT')),
    content_type      TEXT        NOT NULL CHECK (content_type IN ('image/jpeg','image/png','image/webp')),
    declared_bytes    INTEGER     NOT NULL CHECK (declared_bytes BETWEEN 1 AND 20971520),
    status            TEXT        NOT NULL DEFAULT 'PENDING_UPLOAD'
                      CHECK (status IN ('PENDING_UPLOAD','UPLOADED','PROCESSING','READY','REJECTED','FAILED')),
    moderation_status TEXT        NOT NULL DEFAULT 'PENDING' CHECK (moderation_status IN ('PENDING','APPROVED','REJECTED')),
    width             INTEGER     CHECK (width IS NULL OR width > 0),
    height            INTEGER     CHECK (height IS NULL OR height > 0),
    reject_reason     TEXT        CHECK (reject_reason IS NULL OR char_length(reject_reason) <= 200),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'READY' OR moderation_status = 'APPROVED')
);
CREATE INDEX media_asset_owner ON media_asset (owner_id, created_at DESC);
-- Worker claim queue: only rows waiting for processing are indexed.
CREATE INDEX media_asset_queue ON media_asset (created_at) WHERE status = 'UPLOADED';

INSERT INTO permission (code, description) VALUES
    ('media:upload', 'Upload images (presigned PUT) and complete own uploads'),
    ('media:read',   'Read own media assets and their URLs')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'media:upload'),
    ('CUSTOMER', 'media:read'),
    ('SELLER',   'media:upload'),
    ('SELLER',   'media:read'),
    ('STAFF',    'media:upload'),
    ('STAFF',    'media:read'),
    ('ADMIN',    'media:upload'),
    ('ADMIN',    'media:read')
ON CONFLICT (role, permission) DO NOTHING;
