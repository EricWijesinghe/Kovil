-- Launch sales commission is 3.00 % per the spec (the V14 row at 4.00 % stays as history).
-- Immutable versioning: a new default row supersedes v1 because it is effective later.
-- Assumption: effective at deploy time; orders paid earlier keep their snapshotted rate (V2033).
INSERT INTO fee_policy (id, version, category_id, rate_bp, pg_pass_through_bp, effective_from)
VALUES ('0196a000-0000-7000-8000-000000000002', 2, NULL, 300, 150, now());
