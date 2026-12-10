-- Named permission presets for STAFF accounts (검수 = REVIEW, CS = CS). The preset replaces the
-- full STAFF grant set for that account; FINANCE is a separate role and has no preset.
CREATE TABLE staff_permission_preset (
    user_id    BIGINT      PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    preset     TEXT        NOT NULL CHECK (preset IN ('REVIEW', 'CS')),
    granted_by BIGINT      REFERENCES users (id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
