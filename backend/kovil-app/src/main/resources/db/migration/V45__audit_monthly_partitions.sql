-- V45: audit_log monthly range partitions (T02-03). The table was partitioned with only a DEFAULT
-- partition (V1). Rebuild the DEFAULT partition as a legacy copy, create monthly partitions, copy rows
-- back with ids and hash-chain columns intact, then recreate DEFAULT. The append-only trigger on the
-- parent is untouched; the legacy copy is dropped only after row counts match.
SET lock_timeout = '3s';

-- Creates monthly partitions from p_from's month through (now + p_ahead) months. Idempotent.
-- shortcut: DEFAULT partition catches rows for unplanned months and blocks creating an overlapping
-- monthly partition, so AuditPartitionJob must run daily to stay ahead of the clock.
CREATE FUNCTION audit_ensure_partitions(p_from DATE, p_ahead INT) RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE
    m     DATE := date_trunc('month', p_from)::date;
    until DATE := (date_trunc('month', now()) + make_interval(months => p_ahead))::date;
BEGIN
    WHILE m <= until LOOP
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS %I PARTITION OF audit_log FOR VALUES FROM (%L) TO (%L)',
            'audit_log_' || to_char(m, 'YYYYMM'), m, (m + interval '1 month')::date);
        m := (m + interval '1 month')::date;
    END LOOP;
END $$;

ALTER TABLE audit_log DETACH PARTITION audit_log_default;
ALTER TABLE audit_log_default RENAME TO audit_log_legacy;

SELECT audit_ensure_partitions(
    COALESCE((SELECT min(created_at)::date FROM audit_log_legacy), CURRENT_DATE), 2);

INSERT INTO audit_log OVERRIDING SYSTEM VALUE
SELECT * FROM audit_log_legacy ORDER BY id;

DO $$
BEGIN
    IF (SELECT count(*) FROM audit_log) <> (SELECT count(*) FROM audit_log_legacy) THEN
        RAISE EXCEPTION 'audit_log partition copy row count mismatch';
    END IF;
END $$;

CREATE TABLE audit_log_default PARTITION OF audit_log DEFAULT;
DROP TABLE audit_log_legacy;
