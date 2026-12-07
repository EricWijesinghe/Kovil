# Incident response (solo on-call)

Owner: founder (solo). Scope: production (`prod`) and staging where noted. Terraform alarms live in `infra/terraform/modules/observability`; dashboard `kovil-<env>`.

## Severity matrix

| Sev | Definition (any one) | Ack target | Update cadence | Example |
|---|---|---|---|---|
| SEV1 | Checkout or payment confirm down; full API outage; suspected data breach; ledger imbalance; payout break | 15 min, 24/7 | every 30 min | Toss confirm 100 % failing; ALB 5xx >50 % |
| SEV2 | Degraded core path: p95 checkout >800 ms sustained; 5xx 1–50 %; webhooks backlog >60 s p99; DLQ growing | 60 min, 24/7 | every 60 min | DLQ depth >0 for 30 min |
| SEV3 | Non-core feature broken with workaround; single-locale display bug; cost alarm at 80 % | next business day | on fix | Search p95 >300 ms |
| SEV4 | Cosmetic, docs, tech debt surfaced by alarm | backlog | none | Dashboard widget empty |

Security or privacy incidents are SEV1 by default and follow `security-incident.md` (72 h clock starts at awareness).

## Alert routing (solo)

- CloudWatch alarms -> SNS `kovil-<env>-alerts` -> email (`alert_emails`). Confirm the subscription email once after first apply, or no alarm reaches you.
- Billing alarms (80 %, 100 % of monthly budget) -> SNS `kovil-<env>-billing-alerts` (us-east-1) -> email.
- Add an SMS subscription to the alerts topic for SEV1/SEV2 (Assumption: solo SMS path is the pager; no paging vendor yet).
- Sentry issue alerts (errors, PII scrubbed) feed SEV2/SEV3 triage.

## Response loop

1. **Acknowledge** in the incident channel (`#incidents` or a dated note in `docs/qa/` if no channel) with severity and start time UTC.
2. **Stabilise before diagnosing**: roll back first if a deploy is within the last 60 min (`deploy-rollback.md`). Flip the kill switch for payouts if money integrity is at risk (`payment-outage.md`).
3. **Diagnose** from the dashboard, then Sentry, then logs filtered by `requestId`.
4. **Communicate**: status page update per cadence (`docs/status-page.md`). Customer-facing text in ko and en first.
5. **Resolve**: confirm SLI recovery for 30 min, then close alarms (OK state arrives automatically).
6. **Review**: blameless note within 5 business days in `docs/qa/incident-<yyyymmdd>.md`: timeline, impact (orders, payments, users), root cause, detection gap, action items with owners. SEV1/SEV2 only are mandatory.

## Escalation when solo

- No second engineer: if a fix needs more than 2 h on SEV1, post the status page update and pause the feature freeze exemption. Do not ship unreviewed hotfixes except the payment/security fixes allowed by the error budget policy (`06-operations.md` 24.2).
- Vendor support: Toss Payments (payment and settlement), AWS Support (plan level to confirm, Assumption), Cloudflare (edge), SOLAPI (OTP).
- Keep a list of vendor support channels and contract IDs in the owner's secure store, not this repo.

## Error budget interaction

- >50 % of 30-day API budget burned in 7 days: freeze feature deploys, fixes only.
- Budget exhausted: freeze everything except security and payment fixes.
- Ledger imbalance or payout break: freeze payouts regardless of budget.

## Checklist

- [ ] Severity set and logged
- [ ] Status page matches severity
- [ ] Rollback or kill switch decision recorded with time
- [ ] Money and PII impact assessed (triggers `security-incident.md` if PII)
- [ ] Post-incident note scheduled for SEV1/SEV2
