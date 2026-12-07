# Security and personal-data incident

Applies to suspected or confirmed unauthorised access, loss, leak or misuse of personal data, credentials, or payment-related data. Statutory references are the working assumption for solo ops and must be checked against the current PIPA enforcement decree and KISA/PIPC guidance before first use; confirm with counsel (Assumption).

Card data never touches KOVIL servers (Toss, SAQ-A). A leak of card data is therefore unlikely, but still treated as SEV1.

## Clock

- Awareness time = the moment anyone (founder, vendor, user, scanner) reports a credible sign. Log it in UTC in the first line of the incident note.
- Target: contain within 4 h of awareness.
- Statutory: notify affected data subjects without delay, and report to PIPC and KISA within 72 h of awareness (Assumption: verify the 72 h figure and the exact thresholds for the report form).

## Hour 0 to 4: contain and preserve

1. Declare SEV1 (`incident-response.md`). Open the incident note `docs/qa/security-incident-<yyyymmdd>.md`.
2. Contain: revoke or rotate the affected credential (Secrets Manager, Toss keys, SOLAPI, DB password, origin secret), disable the affected route or feature flag, block the offending IP or user at Cloudflare WAF.
3. Preserve evidence before rotating logs: export CloudWatch log groups `/kovil/<env>/api`, ALB logs, CloudTrail for the window, and Sentry events. Do not delete anything. Keep hashes of exported files.
4. Do not post details publicly. Do not discuss on social channels.

## Hour 4 to 72: scope and notify

1. Scope: which data categories (identity, contact, orders, addresses, payment references, seller documents), how many subjects, which period, whether the data was exfiltrated or only exposed.
2. Notify affected users by email and in-app, in ko and en, with: what happened, what data, what we did, what they should do (for example reset password), and a contact channel.
3. Report to PIPC and KISA within 72 h of awareness using their forms, with the scoped facts and the containment steps. A partial report is better than a late one; update later.
4. If payment-related data or a seller payout route is affected, notify Toss Payments per the contract and pause payouts (`payment-outage.md` freeze).
5. Record every notice with a timestamp and recipient count.

## Eradicate and recover

- Fix root cause with a regression test. Run the security reviewer on the change (ADR scope: auth, PII, crypto).
- Rotate all secrets that could have been reached from the affected host.
- Re-enable features only after the fix is deployed (`deploy-rollback.md`).

## Post-incident

- Blameless review within 5 business days: timeline, data affected, notice timestamps, root cause, detection gap, actions.
- Update the transfer register (국외이전 register, ADR-038) if a vendor processed the data.
- Update `docs/runbooks/` if any step here was wrong.
