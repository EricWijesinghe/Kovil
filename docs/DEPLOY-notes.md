# Deploy notes: env, wiring gaps, owner gates

Replaces the former `docs/wiring/*.md`. Env vars are read at startup; fail-closed defaults noted.

## Backend env

- **SQS events** (`kovil.events.sqs.*`): `NOTIFY_EVENTS_QUEUE_URL` = output `notify_events_queue_url` of `infra/terraform/envs/<env>`. Required when `kovil.events.sqs.enabled=true`; startup fails without it. Worker task uses profiles `worker,<env>` (relay and consumer). Local: set `KOVIL_EVENTS_SQS_ENABLED=true` + worker profile for ElasticMQ (`compose/elasticmq`, queue `kovil-dev-notify-events`); SDK needs dummy AWS credentials.
- **Seller events queue** (`kovil.events.sqs.queues.seller`): `SELLER_EVENTS_QUEUE_URL` is required in stg/uat/prod when SQS events are on (startup fails without it). Source it from a terraform output before the deploy, same as `NOTIFY_EVENTS_QUEUE_URL`.
- **IAM**: worker task role needs `sqs:SendMessage` on outbox targets and `sqs:ReceiveMessage`, `sqs:DeleteMessage` on `kovil-<env>-notify-events`. API task role needs nothing (writes `event_outbox` only).
- **Ops alarms (open)**: `event_outbox.status = 'DLQ'` rows need an alert (no metric yet). SQS DLQ `kovil-<env>-notify-events-dlq` needs a CloudWatch alarm.
- **Passkeys**: `KOVIL_PASSKEY_ENABLED` (default false), `KOVIL_PASSKEY_RP_ID`, `KOVIL_PASSKEY_ORIGINS` (comma list). Enabled with blank RP ID or origins fails at startup. Staff and customer share one RP ID for now (split when both origins ship).
- **Push / AlimTalk** (fail-closed when unset):
  - `kovil.notify.push.provider`: `expo` | `local` | unset (= none, falls to SMS).
  - `kovil.notify.alimtalk.provider`: `solapi` | `local` | unset (= none, falls to SMS).
  - `kovil.integration.solapi.alimtalk.pf-id` required with `solapi`.
  - `kovil.notify.alimtalk.templates.<ko|en>.<TEMPLATE_KEY>` owner-approved Kakao codes; missing = SMS fallback.
  - `kovil.notify.push.receipt-poll-ms` (default 900000).
  - NOTE: SMS and email defaults still log when unset (pre-existing; same fail-closed treatment needed).
- **Payouts (Toss)**: `kovil.payout.provider` = `toss` (prod) or `mock` (default; refused under prod profile). `KOVIL_TOSS_PAYOUT_SECRET_KEY`, `KOVIL_TOSS_PAYOUT_SECURITY_KEY` (64 hex). Missing = payout calls throw; payouts stay APPROVED. `KOVIL_TOSS_SECRET_KEY` used for settlement report lookup. `kovil.settlement.payout-poll-ms` (default 300000).
- **Ads**: `KOVIL_ADS_USERCONTENT_ORIGIN`, `KOVIL_ADS_WEB_ORIGIN`, `KOVIL_ADS_MEDIA_ORIGIN`. The ads-usercontent host must route `/v1/ads/frames/*` to the API (Cloudflare).
- **Web ISR purge**: `KOVIL_WEB_REVALIDATE_URL`, `KOVIL_WEB_REVALIDATE_SECRET` (must match web `REVALIDATE_SECRET`; unset = skip with log).
- **Audit partitions**: `kovil.audit.partition-cron` (default `0 15 3 * * *`).

## Public hosts (ADR-062)

- Workflow `.github/workflows/web-deploy.yml` (main push or `workflow_dispatch`) deploys: `web` (Worker `kovil-web`, custom domains `kovilstyle.com`, `www.kovilstyle.com`), `console` (Pages `kovil-console`), `app` (Pages `kovil-app`, Expo web export).
- Repo secret: `CLOUDFLARE_API_TOKEN`. Repo variable: `CLOUDFLARE_ACCOUNT_ID`. Optional vars: `CLOUDFLARE_PAGES_PROJECT`, `CLOUDFLARE_APP_PAGES_PROJECT`, `PUBLIC_SITE_URL` (default `https://kovilstyle.com`), `CONSOLE_API_BASE_URL` and `APP_API_BASE_URL` (default `https://api.kovilstyle.com`, placeholder until the API is live).
- Pages custom domains (`console.kovilstyle.com`, `app.kovilstyle.com`) are attached in the Cloudflare dashboard, not by the workflow.
- Do not add MX or email records to kovilstyle.com.

## Web / well-known

- `apps/web/scripts/well-known.mjs` runs on `build`, `preview`, `deploy`. Requires `KOVIL_APPLE_TEAM_ID`, `KOVIL_ANDROID_SHA256` (comma list). Optional: `KOVIL_IOS_BUNDLE_ID`, `KOVIL_ANDROID_PACKAGE` (both default `com.kovilstyle.app`). Escape hatch `KOVIL_WELL_KNOWN_SKIP=1`. CI build must export these.

## Feature flags

- Kill switches seeded as `kill.payments`, `kill.payouts`, `kill.sms`, `kill.ads`, `kill.ai`, `kill.search_vendor`. Guard pattern: `if (!flags.isEnabled("kill.payments", subject)) block()`. Missing row blocks (fail closed), so seed before deploying a guard.
- `FeatureFlags.isEnabled(key, FlagSubject)` returns false on unknown flag or provider error.

## Owner gates (blocking, not code)

- Kakao channel registration and AlimTalk template approval (codes above; approved text must match `TemplateCatalog`).
- SOLAPI sender number; Expo EAS project id (`EXPO_PUBLIC_EAS_PROJECT_ID`).
- Toss payout integration: base URL, auth header, security-key envelope fields, request item names, and batch wrapper are assumed from prose docs and must be verified against Toss docs. Seller registration (`POST /v2/sellers`) and `payout.changed` webhook are NOT implemented (polling only).

## Open wiring (not yet built)

- Console: passkey registration screen (`createPasskey` exists in `apps/console/src/auth/webauthn.ts`; POST `/v1/auth/passkeys` with `{challengeId, credential}`).
- Customer: passkey sign-in (`/v1/auth/passkeys/assertion/options` then `/v1/auth/passkeys/assertion`). Customer origin must be in `KOVIL_PASSKEY_ORIGINS`.
- Customer: permission-based UI gating via `apps/customer/src/api/permissions.ts` (UI only, server enforces).
- Console: ads creative preview still uses `srcDoc` with empty sandbox (no serve id for REVIEW creatives). Needs a preview-token frame route.
- Design system: console `--color-*` vars should switch to generated `dist/tokens.css`. `packages/api/src/schema.ts` is a placeholder; run `pnpm --filter @kovil/api gen` and commit output or the drift gate fails.
- Native passkey support: follow-up (mobile clients).
- Customer push: `usePushRegistration` (in `apps/customer/src/notifications/pushRegistration.ts`) runs on sign-in and unregisters on token change. If sign-out beats the registration response the server id is lost and the token stays registered until the server prunes it. Needs `expo install expo-notifications` to pin the SDK version (`~58.0.0` was a guess).

## Toss payout idempotency (verify before go-live)

- Each payout is sent as its own request, `Idempotency-Key` = the payout id (persisted before dispatch).
- The earlier batch-key scheme (key derived from the batch's id list) is retired; it only dedupes if
  batch composition is identical, which redispatch cannot guarantee.
- **Verify with Toss docs/contract:** that `Idempotency-Key` dedupes `POST /v2/payouts` for a single
  item, the replay window length, and the status code returned on a duplicate key.
- A thrown submit is flagged `dispatch_unknown` and never resubmitted; `PayoutStatusPollJob` resolves
  it from `GET /v2/payouts/{id}`. An unknown payout the provider cannot find stays flagged for ops.

## Money reversal rollout (ADR-MRP-1)

- Migrations V74-V80 add partial-refund columns, the refund outbox, payout dispatch flags, points reversal (`owed`), and price-protection ledger accounts and journal kinds. All are additive; check the DB constraint renames apply on the target database before deploy.
- Refunds now reach the PG after commit. Rows left in `payment_refund.status = 'PENDING'` are retried by `PaymentRefundSettler.reconcile` every minute (`kovil.payment.refund-reconcile-ms`). Alert on PENDING rows older than 10 minutes.
- Payouts are keyed per item. Rows with `dispatch_unknown = TRUE` are not redispatched; `PayoutStatusPollJob` resolves them. Ops should review any that stay flagged for more than a day.
- Toss payout idempotency: **verify with Toss docs/contract** that a single-item `POST /v2/payouts` with `Idempotency-Key` dedupes, the replay window, and the duplicate-key status code before enabling live payouts.
- Points reversal can leave a buyer's `owed` balance above zero. Spend is blocked until credits repay it; there is no UI yet.
- Partial-return coupon recovery is applied (ADR-MRP-1 rev.1). Partial returns refund the cumulative formula amount; see `GET /v1/orders/{id}/returns/quote`.


## Mobile (apps/customer): OTA, rollback, store gates

- **OTA**: `.github/workflows/mobile-ota.yml` runs after a green `ci` on `main` when `apps/customer` or `packages` changed. Publishes to channel `prod` (matches `eas.json` production profile). Runtime policy `fingerprint`: native changes never reach OTA builds.
- **Enable**: set repo variable `EAS_PROJECT_ID` (from `eas init`, run once with `EXPO_TOKEN`) and `KOVIL_EAS_PROJECT_ID` in the build env. Until then OTA is off.
- **Rollback (JS)**: `npx eas-cli channel:edit prod --branch <last-good-branch>` or republish a prior update group (`npx eas-cli update:republish --group <groupId>`). Find the good group with `npx eas-cli update:list --branch <branch>`.
- **Native release**: `mobile-release.yml` (manual dispatch) builds; store submission and staged rollout are NOT automated yet (needs ASC app record, ASC API key and Play app record in place, and the submit/rollout flags verified against the live EAS CLI). Owner gates stay until then.
- **Store review cannot be skipped**; OTA covers urgent JS fixes in minutes.

## Integrations: owner sets Toss, SOLAPI, juso from the console

- `docs/DEPLOY.md` does not exist; this note lives here.
- Toss, SOLAPI, juso and the Kakao Local key are set in Control Center > Integrations by the DEVELOPER account. No env var or redeploy is needed.
- Each secret write is a change request: DEVELOPER, step-up, 24 h cooldown, then Apply. Plan for the cooldown before go-live.
- Set `integrations.toss.mode` to `live` only with a `live_` key. A mismatched stored key refuses payments instead of calling Toss.
- Env vars (`KOVIL_TOSS_SECRET_KEY`, `JUSO_CONFM_KEY`, `KOVIL_INTEGRATION_SOLAPI_API_KEY`, `KOVIL_INTEGRATION_SOLAPI_API_SECRET`, `KOVIL_INTEGRATION_SOLAPI_FROM`) still work as a fallback. The control-center value wins when both exist.
- Migration `V6000__integration_credentials.sql` seeds the integration settings and creates `integration_secret` and `integration_status`. It is additive.
- Verify each provider with Test connection before enabling it. A failing test shows `ERROR` on the vendor card.
