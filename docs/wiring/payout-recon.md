# Wiring: payout-recon (F08-04 / F08-05)

## Console (owner: console shell, do not edit from this slice)
- Route: add `route("/recon-breaks", ReconBreaksScreen)` in `apps/console/src/router.tsx`; import from `./screens/ReconBreaks`.
- Nav: entry under settlement, visible to ADMIN (screen gates `min="ADMIN"`, backend needs `settlement:reconcile`).
- Screen: `apps/console/src/screens/ReconBreaks.tsx` (read-only list, OPEN/RESOLVED toggle).

## OpenAPI
- Merge `docs/openapi-pending/payout-recon.yaml` into `packages/api/openapi.yaml`.
- Operation: `listReconBreaks` GET `/v1/admin/settlement/recon-breaks`.

## i18n
- Merge `packages/i18n/locales/pending/payout-recon.{en,ko}.json` into `locales/{en,ko}.json` (namespace `recon`).

## Config / env
- `kovil.payout.provider`: `toss` (set in application-prod.yml) or `mock` (default; refused under prod profile).
- `KOVIL_TOSS_PAYOUT_SECRET_KEY`, `KOVIL_TOSS_PAYOUT_SECURITY_KEY` (64 hex). Missing = every payout call throws (fail closed); payouts stay APPROVED.
- `KOVIL_TOSS_SECRET_KEY` (existing) is used for the settlement report lookup.
- `kovil.settlement.payout-poll-ms` (default 300000) poll interval for SENT payouts.

## Scheduled jobs
- `PayoutStatusPollJob`: SENT to COMPLETED / FAILED (FAILED reverses hold once via `payout_reversed`).
- `ReconBreakJob`: 09:30 KST, previous day. Mock provider skips.

## Permissions
- No new permission. Reuses `settlement:reconcile` (V15 seed). Migration V43 adds no seed rows.

## Unverified (Toss docs gave prose only)
- Payout base URL and auth header format (assumed `api.tosspayments.com`, Basic secret key).
- Security key use: alg `dir`, enc `A256GCM`, `iat`, `nonce` header fields from guide text; key = 64-hex decoded bytes.
- Request item field names (`id`, `amount`, `bankCode`, `accountNumber`, `scheduleType`); `sellerId` and seller registration (`POST /v2/sellers`) NOT implemented.
- Batch body wrapper `payouts` and response as array of payout objects with `id`/`status`.
- `Idempotency-Key` header name on payouts (deterministic per batch).
- Webhook `payout.changed` NOT implemented: signature scheme unknown. Polling only.
- Recon uses `GET /v1/settlements` (`dateType=soldDate`, `amount`, `paymentKey`); compares daily sum to ledger `payment_confirmed` pg_clearing. Aggregate only, no per-line recon_break. Alert is a warn log, not an outbox event.
