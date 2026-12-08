# Restore drill runbook

Issue #144 (F18-01). Workflow: `.github/workflows/restore-drill.yml` (monthly cron, `workflow_dispatch` for ad hoc).
Method: PITR restore of the prod RDS to a new temp instance `kovil-drill-<run_id>-<attempt>` at a random point in the last 30 days, Flyway validate, row count and ledger balance check on `order`, `payment`, `ledger_entry`, then the temp instance is deleted (no final snapshot).
Pass criteria: NFR-AVL-003/004 (RPO 5 min, RTO 4 h; docs/06-operations.md 25.3).

Required vars and secrets (not set at time of writing): `AWS_DRILL_ROLE_ARN`, `DRILL_SOURCE_DB_ID`, `DRILL_SUBNET_GROUP`, `DRILL_SECURITY_GROUP_ID`, secret `DRILL_DB_PASSWORD`, optional `DRILL_RUNNER`.

## Results

| Date (UTC) | Restore point | RTO (restore to available + checks, s) | RPO (restore point age, s) | Flyway | Row counts / ledger | Temp instance deleted |
|---|---|---|---|---|---|---|
| pending | - | - | - | - | - | - |
