# Wiring: audit-partitions (T02-03, T02-04)

- Read API lives at `GET /v1/admin/audit-logs` (AuditController). Issue text says `/v1/audit-logs`; the code path is the source of truth, reconcile in the API spec.
- Scheduling: `com.kovil.audit.AuditPartitionJob` runs `kovil.audit.partition-cron` (default `0 15 3 * * *`). No console or customer wiring needed.
- Migration V45 (`audit_log` monthly partitions, `audit_ensure_partitions(date, int)` function). Adds no permissions.
- ArchUnit: `ArchitectureTest.controllersNeverWriteAuditLogDirectly`.
- Console/shell: none. Audit log viewer, if added, should call the list endpoint above.
