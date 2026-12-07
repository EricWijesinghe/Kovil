-- V8: RBAC permission matrix, audit_log hash-chain expand, critical-setting change requests.
-- Forward-only. Roles are checked against the same list as users.role in V1.
SET lock_timeout = '3s';

CREATE TABLE permission (
    code        TEXT PRIMARY KEY CHECK (code ~ '^[a-z]+(:[a-z]+)+$'),   -- domain:action[:scope]
    description TEXT NOT NULL DEFAULT ''
);

CREATE TABLE role_permission (
    role       TEXT NOT NULL CHECK (role IN ('DEVELOPER','ADMIN','STAFF','SELLER','CUSTOMER')),
    permission TEXT NOT NULL REFERENCES permission(code),
    PRIMARY KEY (role, permission)
);

INSERT INTO permission (code, description) VALUES
    ('role:grant',            'Grant or revoke a role; guard rules apply (no self-edit, ADMIN cannot grant ADMIN/DEVELOPER)'),
    ('audit:read',            'Query the audit log (every read is itself audited)'),
    ('setting:read',          'Read system settings'),
    ('setting:write',         'Update non-critical system settings'),
    ('setting:critical:write','Critical settings via change_request (DEVELOPER only)');

INSERT INTO role_permission (role, permission) VALUES
    ('DEVELOPER', 'role:grant'),
    ('DEVELOPER', 'audit:read'),
    ('DEVELOPER', 'setting:read'),
    ('DEVELOPER', 'setting:write'),
    ('DEVELOPER', 'setting:critical:write'),
    ('ADMIN',     'role:grant'),
    ('ADMIN',     'audit:read'),
    ('ADMIN',     'setting:read'),
    ('ADMIN',     'setting:write');

-- Hash chain: seq is assigned under an advisory lock by AuditWriter; row_hash = audit_row_hash(...).
ALTER TABLE audit_log
    ADD COLUMN seq           BIGINT,
    ADD COLUMN actor_role    TEXT CHECK (actor_role IN ('DEVELOPER','ADMIN','STAFF','SELLER','CUSTOMER')),
    ADD COLUMN target_type   TEXT,
    ADD COLUMN target_id     TEXT,
    ADD COLUMN request_id    TEXT,
    ADD COLUMN before_state  JSONB,
    ADD COLUMN after_state   JSONB;

CREATE UNIQUE INDEX audit_log_seq ON audit_log (seq, created_at);

-- Canonical row hash. Both the writer and the verifier call this function, so they cannot drift.
-- jsonb::text is the canonical form PostgreSQL stores, so the hash survives a read-back.
CREATE FUNCTION audit_row_hash(
    p_seq BIGINT, p_at TIMESTAMPTZ, p_actor BIGINT, p_actor_role TEXT, p_action TEXT,
    p_target_type TEXT, p_target_id TEXT, p_request_id TEXT,
    p_before JSONB, p_after JSONB, p_prev TEXT
) RETURNS TEXT LANGUAGE sql STABLE AS $$
    SELECT encode(sha256(convert_to(concat_ws(chr(31),
        p_seq::text,
        to_char(p_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US'),
        coalesce(p_actor::text, '~'), coalesce(p_actor_role, '~'), p_action,
        coalesce(p_target_type, '~'), coalesce(p_target_id, '~'), coalesce(p_request_id, '~'),
        coalesce(p_before::text, '~'), coalesce(p_after::text, '~'), coalesce(p_prev, '~')
    ), 'UTF8')), 'hex')
$$;

CREATE TABLE change_request (
    id              UUID        PRIMARY KEY,
    setting_key     TEXT        NOT NULL REFERENCES system_settings(key),
    proposed_value  JSONB       NOT NULL,
    status          TEXT        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','APPLIED','CANCELLED')),
    requested_by    BIGINT      NOT NULL REFERENCES users(id),
    requested_at    TIMESTAMPTZ NOT NULL,
    applicable_at   TIMESTAMPTZ NOT NULL,
    applied_at      TIMESTAMPTZ,
    idempotency_key TEXT        UNIQUE,
    CHECK (applicable_at = requested_at + INTERVAL '24 hours'),
    CHECK ((status = 'APPLIED') = (applied_at IS NOT NULL))
);
-- At most one open change per setting.
CREATE UNIQUE INDEX change_request_one_pending ON change_request (setting_key) WHERE status = 'PENDING';
