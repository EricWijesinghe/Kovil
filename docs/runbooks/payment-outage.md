# Payment outage (Toss Payments down or degraded)

Severity: SEV1 when checkout confirm fails; SEV2 when only webhooks or settlement lookups fail. Read `incident-response.md` first for roles.

## Detect

- Alarms: ALB 5xx on `POST /v1/payments/confirm` or `POST /v1/orders` (ALB target 5xx), Sentry spike on Toss client errors, webhook processing p99 >60 s, DLQ depth >0.
- Confirm it is Toss and not us: check Toss status and console; run a test-key confirm from the API host (`test_sk` only, never a live key outside prod).
- Distinguish by error code: `INVALID_API_KEY` means key config (see below), timeouts or 5xx from Toss mean vendor, `ALREADY_PROCESSED_PAYMENT` is idempotency, not an outage.

## Immediate actions (first 15 min)

1. Declare SEV1 and post the status page "payments degraded" notice (`docs/status-page.md`).
2. Do NOT retry confirms in bulk. Confirms are idempotent by `Idempotency-Key` (stored at least 15 days), but a bulk replay adds load to a recovering vendor.
3. Keep order creation open only if the intent (`payment_intent`) is still valid; otherwise pause checkout with a clear message in ko and en.
4. Freeze payouts if any confirm succeeded at Toss but not in our ledger (`payment` + `ledger_entry` in one transaction). Payout kill switch: set the payout feature flag off, then record the time.

## Key or config problems

- `INVALID_API_KEY` or key mismatch: a `live` key paired with a `test` key or running outside prod makes the startup validator fail. Check the secret version in Secrets Manager, not the code.
- Rotate only after confirming a leak; rotation procedure lives in the owner's secure store.

## Reconciliation after recovery

1. Run the daily settlement diff early (Toss settlement data ready ~09:00 D+1). Trigger it manually for the outage window.
2. For each `payment` in an uncertain state, re-fetch by `orderId` from Toss before any state change (Toss trust model).
3. Any mismatch creates a `recon_break` row. Resolve each break or leave payouts frozen. Target: 0 unexplained breaks within 24 h.
4. Confirm the outbox backlog drained (event age p95 <30 s).

## Customer communication

- Status page: "Payments temporarily unavailable. Your cart and orders are safe." Update every 30 min.
- No promises on refunds or timing until reconciliation is complete.

## Exit criteria

- Toss success rate back to baseline for 30 min
- Webhook backlog drained, DLQ depth 0
- Reconciliation complete or breaks explicitly tracked
- Payouts unfrozen by an explicit decision, logged in the incident note
