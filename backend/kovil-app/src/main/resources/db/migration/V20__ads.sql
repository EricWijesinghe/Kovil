-- Ad platform (ADR-035 creatives, ADR-036 campaigns and auctions). Money in KRW, whole won.

INSERT INTO permission (code, description) VALUES
    ('ad:manage', 'Create and edit ad campaigns, flights and creatives'),
    ('ad:review', 'Approve or reject ad creatives')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'ad:manage'), ('ADMIN', 'ad:review'),
    ('STAFF', 'ad:manage'), ('STAFF', 'ad:review')
ON CONFLICT DO NOTHING;

CREATE TABLE ad_campaign (
    id            UUID PRIMARY KEY,
    name          TEXT        NOT NULL CHECK (length(name) BETWEEN 1 AND 120),
    owner_type    TEXT        NOT NULL CHECK (owner_type IN ('STAFF','SELLER','PARTNER')),
    owner_id      TEXT        NOT NULL,
    partner_id    TEXT,
    pricing_model TEXT        NOT NULL CHECK (pricing_model IN ('CPC','FIXED','CPA')),
    -- CPC: max bid per click. FIXED: price per impression. CPA: price per conversion (capped at cpa_cap_krw).
    bid_krw       BIGINT      NOT NULL CHECK (bid_krw >= 0),
    cpa_cap_krw   BIGINT      CHECK (cpa_cap_krw IS NULL OR cpa_cap_krw > 0),
    budget_krw    BIGINT      NOT NULL CHECK (budget_krw > 0),
    spent_krw     BIGINT      NOT NULL DEFAULT 0 CHECK (spent_krw >= 0),
    pacing        TEXT        NOT NULL DEFAULT 'EVEN' CHECK (pacing IN ('EVEN','ASAP')),
    start_at      TIMESTAMPTZ NOT NULL,
    end_at        TIMESTAMPTZ NOT NULL,
    status        TEXT        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','ACTIVE','PAUSED','ENDED')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (end_at > start_at),
    CHECK (spent_krw <= budget_krw),
    CHECK (pricing_model <> 'CPA' OR partner_id IS NOT NULL)
);

CREATE TABLE ad_flight (
    id          UUID PRIMARY KEY,
    campaign_id UUID NOT NULL REFERENCES ad_campaign(id) ON DELETE CASCADE,
    placement   TEXT NOT NULL CHECK (placement IN ('HOME_BANNER','CATEGORY_BANNER','SEARCH_BANNER',
                    'SELLER_PROMOTION','SPONSORED_PRODUCT','SPONSORED_CATEGORY','CAMPAIGN_LANDING')),
    locales     TEXT[]      NOT NULL DEFAULT '{}',   -- empty = every locale
    weight      INT         NOT NULL DEFAULT 1 CHECK (weight > 0),
    UNIQUE (campaign_id, placement)
);
CREATE INDEX ad_flight_placement ON ad_flight (placement);

CREATE TABLE ad_creative (
    id            UUID PRIMARY KEY,
    campaign_id   UUID        NOT NULL REFERENCES ad_campaign(id) ON DELETE CASCADE,
    kind          TEXT        NOT NULL CHECK (kind IN ('BLOCK','HTML')),
    -- A/B arm label; assignment is deterministic by hash, see AbAssigner.
    variant       TEXT        NOT NULL DEFAULT 'A' CHECK (variant ~ '^[A-Za-z0-9_-]{1,16}$'),
    locale        TEXT,                                 -- NULL = every locale
    payload       JSONB       NOT NULL,                 -- immutable after insert; edits create a new row
    review_status TEXT        NOT NULL DEFAULT 'REVIEW' CHECK (review_status IN ('REVIEW','APPROVED','REJECTED')),
    impressions   BIGINT      NOT NULL DEFAULT 0,
    clicks        BIGINT      NOT NULL DEFAULT 0,
    created_by    BIGINT      REFERENCES users(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ad_creative_campaign ON ad_creative (campaign_id, review_status);

-- One row per served ad. The id doubles as the click id (kcid). Price is the clearing price fixed at serve time.
-- shortcut: single table, no monthly partitioning yet, move to partitions (ADR-003) before real traffic.
CREATE TABLE ad_serve (
    id          UUID PRIMARY KEY,
    campaign_id UUID        NOT NULL REFERENCES ad_campaign(id),
    creative_id UUID        NOT NULL REFERENCES ad_creative(id),
    placement   TEXT        NOT NULL,
    variant     TEXT        NOT NULL,
    price_krw   BIGINT      NOT NULL CHECK (price_krw >= 0),
    served_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Dedup: at most one impression and one click per serve. Insert conflict means duplicate, no charge.
CREATE TABLE ad_event (
    id          UUID PRIMARY KEY,
    serve_id    UUID        NOT NULL REFERENCES ad_serve(id),
    kind        TEXT        NOT NULL CHECK (kind IN ('IMPRESSION','CLICK')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (serve_id, kind)
);

CREATE TABLE ad_conversion (
    id            UUID PRIMARY KEY,
    serve_id      UUID        NOT NULL REFERENCES ad_serve(id),
    conversion_ref TEXT       NOT NULL CHECK (length(conversion_ref) BETWEEN 1 AND 128),
    amount_krw    BIGINT      NOT NULL CHECK (amount_krw >= 0),
    occurred_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (conversion_ref)
);
