-- Per-user console dashboard widget order (control center spec 4.8). Absent row = default order.
CREATE TABLE dashboard_layout (
    user_id     BIGINT      PRIMARY KEY REFERENCES users(id),
    widget_ids  JSONB       NOT NULL DEFAULT '[]'::jsonb,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
