-- Control center: append-only setting history and scheduled applies.
-- system_settings is unchanged. A JSON null value means "reset to env seed or compiled default".

CREATE TABLE setting_history (
    id                 BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key                TEXT        NOT NULL REFERENCES system_settings(key),
    version            INT         NOT NULL CHECK (version >= 1),
    old_value          JSONB,
    new_value          JSONB       NOT NULL,
    actor_id           BIGINT      REFERENCES users(id),
    actor_role         TEXT,
    reason             TEXT,
    change_request_id  UUID        REFERENCES change_request(id),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (key, version)
);

-- Version 1 for every seeded key so rollback can reach the original value.
INSERT INTO setting_history (key, version, old_value, new_value, actor_id, reason, created_at)
SELECT key, 1, NULL, value, updated_by, 'backfill', updated_at FROM system_settings;

CREATE FUNCTION setting_history_immutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'setting_history is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER setting_history_no_update BEFORE UPDATE OR DELETE ON setting_history
    FOR EACH ROW EXECUTE FUNCTION setting_history_immutable();

CREATE TABLE setting_schedule (
    id                 UUID        PRIMARY KEY,
    key                TEXT        NOT NULL REFERENCES system_settings(key),
    value              JSONB       NOT NULL,
    apply_at           TIMESTAMPTZ NOT NULL,
    created_by         BIGINT      NOT NULL REFERENCES users(id),
    status             TEXT        NOT NULL DEFAULT 'PENDING'
                                   CHECK (status IN ('PENDING','APPLIED','CANCELLED','FAILED')),
    applied_at         TIMESTAMPTZ,
    change_request_id  UUID        REFERENCES change_request(id),
    failure_reason     TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX setting_schedule_due ON setting_schedule (apply_at) WHERE status = 'PENDING';
