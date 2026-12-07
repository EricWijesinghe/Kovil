# Database restore and PITR drill

Targets (ADR-040, `02-requirements.md` NFR-AVL-003/004): RPO 5 min, RTO 4 h, single region, Multi-AZ. PITR retention: prod 35 days, stg 7 days. AWS Backup daily with a 35-day vault. Drill cadence: quarterly, and before each major prod migration (rehearsal on a restored PITR copy in stg, timed, result recorded in the PR).

Instance identifiers: `kovil-prod`, `kovil-stg`, `kovil-dev` (RDS PostgreSQL 17, KMS encrypted, `rds.force_ssl`). Database `kovil`.

## When to use

- Logical corruption (bad migration, bad bulk job, accidental delete).
- Ledger or order integrity broken and a point-in-time state is needed for comparison.
- Quarterly drill (planned, on stg, never on prod unless the incident requires it).

## Procedure: restore to a new instance (never overwrite in place)

1. Declare the incident (`incident-response.md`) and freeze payouts if ledger tables are involved.
2. Choose the restore time `T` (UTC), a few seconds before the first bad change. Confirm from audit or application logs.
3. Restore to a new instance, same class and subnet group, not publicly accessible, deletion protection on:

   ```sh
   aws rds restore-db-instance-to-point-in-time \
     --source-db-instance-identifier kovil-prod \
     --target-db-instance-identifier kovil-prod-restore-<yyyymmddhhmm> \
     --restore-time <T-iso8601> \
     --db-subnet-group-name kovil-prod-db \
     --vpc-security-group-ids <db-sg-id> \
     --no-publicly-accessible --deletion-protection
   ```

   Restore time is typically 20 to 60 min (Assumption: measure in the drill and record it).
4. Verify with checksums on the tables named in NFR-AVL-004: `order`, `ledger_entry`, `payment`. Compare row counts and an aggregate checksum (e.g. `sum(amount_krw)` and `count(*)` grouped by day) against the live instance for data older than `T`.
5. Extract only the needed rows (`pg_dump -t` or `COPY`) and apply them to prod in a transaction, after review. Do not swap instances unless the whole database is lost.
6. Ledger repairs require a balancing `ledger_entry` pair, never an update of history.
7. Delete the restore instance after sign-off (it costs money). Record the ID in the incident note.

## Quarterly drill (stg)

1. Restore `kovil-stg` to a point 1 hour ago into `kovil-stg-drill-<date>`.
2. Time each step (restore start, available, checksum complete). Record in `docs/qa/` with RTO achieved vs 4 h.
3. Run the app against the restored instance in a throwaway config (no outbound Toss or SOLAPI calls; use mocks).
4. Pass criteria: restore under 4 h RTO, checksums match for the three tables, runbook steps accurate. Fix any step that was wrong, in this file, in the same PR.
5. Delete the drill instance.

## Known gaps

- RDS PITR is single-region. DR-1 (Tokyo pilot light) is deferred until the cross-border disclosure exists (ADR-038). A regional outage is not covered by this runbook.
- Confirm the AWS Backup vault lock and the restore role permission (Assumption: not yet verified in this repo).
