-- Full-screen app launch ad (Naver-style splash interstitial). Served by GET /v1/ads/launch.

CREATE TABLE app_launch_ad (
    id              UUID PRIMARY KEY,
    name            TEXT        NOT NULL CHECK (length(name) BETWEEN 1 AND 120),
    media_kind      TEXT        NOT NULL CHECK (media_kind IN ('IMAGE','VIDEO')),
    media_url       TEXT        NOT NULL CHECK (media_url ~ '^https://[^\s]+$'),
    cta_deep_link   TEXT        CHECK (cta_deep_link IS NULL OR cta_deep_link ~ '^kovil://[^\s]+$'),
    locales         TEXT[]      NOT NULL DEFAULT '{}',   -- empty = every locale
    platforms       TEXT[]      NOT NULL DEFAULT '{}',   -- empty = every platform (IOS, ANDROID, WEB)
    audience        TEXT        NOT NULL DEFAULT 'ALL' CHECK (audience IN ('ALL','NEW','RETURNING')),
    priority        INT         NOT NULL DEFAULT 0,
    min_app_version TEXT        CHECK (min_app_version IS NULL OR min_app_version ~ '^[0-9]+(\.[0-9]+)*$'),
    starts_at       TIMESTAMPTZ NOT NULL,
    ends_at         TIMESTAMPTZ NOT NULL,
    status          TEXT        NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','ACTIVE','PAUSED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);

CREATE TABLE app_launch_event (
    id          BIGSERIAL PRIMARY KEY,
    ad_id       UUID        NOT NULL REFERENCES app_launch_ad(id) ON DELETE CASCADE,
    device_id   UUID        NOT NULL,
    kind        TEXT        NOT NULL CHECK (kind IN ('IMPRESSION','CLICK','SKIP','CLOSE')),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX app_launch_event_device_idx ON app_launch_event (device_id, occurred_at);
