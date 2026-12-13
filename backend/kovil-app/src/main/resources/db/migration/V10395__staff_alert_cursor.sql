-- Staff urgent-queue push: the instant up to which new urgent work has already been announced.
-- One row per alert stream; the job advances it under an advisory lock so each item is pushed once
-- across nodes and restarts.
CREATE TABLE staff_alert_cursor (
    name  TEXT        PRIMARY KEY,
    since TIMESTAMPTZ NOT NULL
);
