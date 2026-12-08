-- Last successful run per scheduled job, read by the system health page (control center spec 4.9).
CREATE TABLE job_heartbeat (
    job_name     TEXT        PRIMARY KEY,
    last_run_at  TIMESTAMPTZ NOT NULL
);
