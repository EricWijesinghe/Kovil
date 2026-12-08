# Progress

## P0 Foundation exit criteria (docs/05-roadmap.md, M0-foundation)

Legend: ✅ verified locally · ⏳ needs CI, GitHub or Docker · ❌ not done

| Criterion | Status | Evidence |
|---|---|---|
| Monorepo builds in CI | ⏳ | Backend `./gradlew build`: only Docker test fails locally. JS: `pnpm-lock.yaml` not committed, nothing installed; CI generates it. |
| `docker compose up` gives PG 17, MinIO, Valkey, Toss/SOLAPI mocks | ⏳ | `docker compose -f compose/compose.yaml config -q` exit 0. Daemon down; stack not started. WireMock mappings and JSON fixtures parse. |
| Flyway V1 applied in Testcontainers | ⏳ | `FlywayMigrationTest` written; fails with no Docker daemon. Migrations V1–V6 reviewed (money BIGINT KRW with CHECKs, append-only triggers on audit_log and ledger_entry, balanced-journal deferred trigger). |
| gitleaks + CodeQL + Dependabot green | ⏳ | Workflows and `dependabot.yml` written; actionlint and YAML parse clean; all `uses:` SHA-pinned. Not run on GitHub. Local secret pattern scan clean (only placeholders). gitleaks not run (no binary, Docker down). |
| ADR set accepted | ✅ | `docs/00-decisions.md` status line: Accepted (draft v1, rev.1). 39 spine ADRs indexed in `docs/adr/README.md`. Founder sign-off is an owner act. |
| No cloud resource created | ✅ | No `terraform apply`, no GitHub repo, no push. |
| Terraform scaffold, plan-only (F19-02) | ⏳ | `fmt -check` exit 0; `init -backend=false` and `validate` pass for bootstrap, 4 envs and 8 modules. Plan not run (needs AWS and Cloudflare). |
| Local env, Flyway V1 (F19-01) | ⏳ | See compose and Flyway rows. `dev-up.sh --self-check` passes per builder. |
| Seed GitHub labels, milestones, issues (T00-05) | ⏳ | `scripts/seed-github.py --self-test` ok; `--dry-run` plans 40 labels, 10 milestones, 136 issues. Not run against GitHub. |
| LICENSE | ⏳ | `LICENSE` is All rights reserved. Owner has not chosen a license. |
| CODEOWNERS | ⏳ | `.github/CODEOWNERS` placeholder `@founder`. Owner must replace it. |

## P1 Core backend exit criteria (docs/05-roadmap.md, M1-core-backend)

| Criterion | Status | Evidence |
|---|---|---|
| Auth JaCoCo ≥ 80 % | ❌ | Not measured. Builder A reports `shared.security` at 47 % (others' `Actor`/`Permissions`). |
| ArchUnit green | ✅ | `ArchitectureTest` passes after controller helpers moved to `shared/web/RequestParams` and public ads/content endpoints marked `permitAll()`. |
| Modulith `verify()` green | ✅ | `ModulithTest` passes; `address` now allows `shared`. |
| ADR-012/019 rules covered by tests (self-role-edit, ADMIN-cannot-grant, critical write denied) | ⏳ | Written in rbac tests (`RoleGuard`, `CriticalGuard`); not separately re-verified this pass. |
| OpenAPI spec diff in CI | ❌ | Not wired in this pass. `/v1/me/permissions` marked `x-kovil-phase: P2`; passkey 501 vs contract 404 open. |

Build: `./gradlew --offline build` compiles and runs unit, slice, ArchUnit and Modulith tests. Fixed in this pass: illegal regex escape in `AddressDtos` phone pattern, `MethodSecurityConfig` visibility. Test run: 256 tests, 251 pass, 5 fail with no Docker daemon (`FlywayMigrationTest`, `AddressRepositoryTest`, `AuditChainIntegrationTest`, `JdbcAuthStoresTest`, `CatalogSearchIT`). `spotlessCheck` passes.

Security spot-checks (not a full review): SQL uses JdbcClient params; the only concatenated identifiers (`ServeRepository` column, `UserRepository` column) come from fixed literals. OTP is HMAC-hashed with a 5-attempt cap and 5-minute TTL. Refresh tokens are SHA-256 hashed. Secrets come from env with no defaults. Known open: access tokens outlive logout by up to 15 min; challenges are in memory; no real Turnstile/HIBP/SOLAPI; V7–V9 unverified on Postgres.

## Verification log (integrator)

- `./gradlew build` (JAVA_HOME jdk-21.0.12): FAILED only in `FlywayMigrationTest` (Docker). All other tests pass.
- `terraform fmt -check -recursive infra/terraform`: exit 0. `init -backend=false` + `validate`: 13 of 13 dirs pass.
- `docker compose -f compose/compose.yaml config -q`: exit 0.
- JSON and YAML parse of 71 files outside build dirs: 0 errors.
- `packages/i18n` `node --test`: 7/7. `packages/ui` `node --test test/tokens.test.mjs`: 2/2.
- Secret pattern scan (AKIA, sk_live, test_sk_, private keys, password=, PATs): only placeholders and variable refs.

## Open items for the owner

- Replace `@founder` in CODEOWNERS and `OWNER/kovil` in issue template config.
- Create `infrastructure` environment. Set repo vars `AWS_ROLE_ARN`, `TFSTATE_BUCKET`, and secret `CLOUDFLARE_API_TOKEN`.
- Choose license. Allow Actions to create PRs for the lockfile bot.
- Digest-pin base images (Dockerfile, compose). Add monthly `audit_log` partitions before launch.


---


## Apps wave 1 (reviewer pass)

Scope: apps/customer, apps/console, apps/web, packages/ui/src, i18n. Nothing installed or compiled; static review only.

**Fixes applied**
- `apps/customer/src/api/config.ts`: mock auth gated to `__DEV__`. Release build with unset `EXPO_PUBLIC_API_URL` now fails closed (was: any password issued a mock session, seller role on "seller" email).
- `apps/customer/package.json`: `@kovil/api|i18n|ui` `*` → `workspace:*`.
- `packages/i18n/locales/{en,ko}.json`: added `o.orders` (used by console Orders screen, missing).
- `apps/web/app/[locale]/sell/page.tsx`: `#apply` anchor now resolves (`<div id="apply">`).

**Checks passed**
- `node packages/i18n/scripts/check-i18n.mjs` → ok; `node --test` 7/7.
- Used `t()`/`w.`/`cn.`/`shop.`/`auth.`/`seller.` keys all present in en+ko (test-fixture keys excluded).
- Import vs deps: no undeclared packages in customer, console, web.
- No static import from `(shop)` into `(seller)`.
- Console role policy matches ADR-012/019 (ADMIN cannot grant ADMIN/DEVELOPER; critical DEVELOPER only; nobody edits own role).
- Web CSP has `frame-src` from env, `frame-ancestors 'none'`, JSON-LD escapes `<`. Campaign iframe sandbox has no allow-scripts and no allow-same-origin (ADR-035).

**Open risks**
- ADR-035 vs bridge: sandbox without allow-scripts cannot postMessage height/click. Bridge in `apps/web/components/CampaignFrame.tsx` is dead for creatives. Owner decision: keep sandbox (recommended), drop bridge, use pixel + fixed height.
- Seller gate in customer is client-side only (`app/(seller)/_layout.tsx`). Real enforcement must be API-side.
- Customer session token in memory only (no secure storage yet).
- CSP `script-src 'unsafe-inline'` (shortcut, documented in code).
- P2 exit criteria: RTL covered at `isRtl` unit level only, no `ar` screen test. Contrast report absent. No `(seller)` bundle split on native. Android emulator and web shell run unverified.
- P6 exit criteria: sitemap/JSON-LD/hreflang validation and CSP/sandbox tests not run. Partner campaign not verified.

**Status**: P2 partial, P6 partial. Blocked on install/CI run.

## Wave 2 (delivery, ads+content, address, qa)

Scope: review and fixes only. Nothing committed or pushed. P1-owned paths not touched.

**Fixes applied**
- `backend/kovil-app/src/main/java/com/kovil/ads/HtmlCreativeValidator.java`: style-block close now `</style\b[^>]*>`. Before, `<style>x</style foo><img onerror=...></style>` passed (browser ends style at `</style foo>`, then parses the img).
- `backend/kovil-app/src/main/java/com/kovil/ads/CssPolicy.java`: `<` forbidden in CSS (second layer for the same bypass).
- `backend/kovil-app/src/test/java/com/kovil/ads/HtmlCreativeValidatorTest.java`: 3 regression payloads.
- `backend/kovil-app/src/main/java/com/kovil/integration/juso/internal/JusoProperties.java`: base-url must be `https://` or loopback `http://` (tests only; confmKey travels in query string).
- `.github/actions/ecs-deploy/action.yml`: `environment-name` moved from `${{ }}` in run to env var.

**Checks passed**
- `./gradlew compileJava compileTestJava --offline`: BUILD SUCCESSFUL.
- Unit tests (ads AbAssigner/HtmlCreativeValidator/Selection, content, address service/validator, juso): 113 pass before fix, all pass after.
- `actionlint .github/workflows/*.yml`: rc 0. YAML parse of all `.github` YAML: ok.
- Authz: every wave-2 endpoint has `@PreAuthorize`. Public ads routes rate limited.

**Open risks**
- Rate limit keys on `request.getRemoteAddr()`. Behind ALB this is one shared key unless forwarded headers are configured.
- Not run: Testcontainers tests (`AddressRepositoryTest`, `AdsFlowIT`), Docker down.
- Trivy `ignore-unfixed: true` hides unfixed CVEs by design.
- Deploy: no Cosign verify step (F18-06 open). Prod uses circuit breaker, not canary.

**Backlog**
- backlog.yaml has no status field. No issue judged fully done: F13-02 lacks creative versioning, F13-03 has no ads-usercontent domain, F18-06 lacks verify step, F19-03 owner-blocked.

**Status**: wave 2 review complete. Blocked on Docker/CI for integration tests.

## P3 Commerce core (integrator pass)

**Verified this pass**
- `./gradlew --offline compileJava compileTestJava` green. `-Werror` fixed: `UNPROCESSABLE_ENTITY` replaced by `UNPROCESSABLE_CONTENT` in cart and order.
- `./gradlew test` (online, to resolve `awssdk sesv2`): 361 run, 11 failed. All 11 are Docker-only `initializationError` (Testcontainers, daemon down). `ModulithTest` and `ArchitectureTest` green.
- Modulith fix: `@NamedInterface("api")` `package-info.java` added to cart, inventory, payment, notify, settlement, order `api` packages.
- ArchUnit fix: `NotifyController.userId` and `OrderController.stored/replay` moved out of controllers (rule covers every method in `@RestController`).

**Security fixes**
- Confirm amount check exists (`PaymentConfirmService`). Mismatch is recorded and rejected with 422.
- Webhook: fail-closed on missing secret, constant-time HMAC compare, re-fetch from Toss before state change.
- Refund: Toss cancel uses payment id as idempotency key. Already-canceled short-circuits.
- Owner scoping: buyer and seller order queries filter on `buyer_id` or `seller_id`.
- Oversell: conditional `UPDATE ... WHERE on_hand - reserved >= qty`.
- Toss key environment guard added (`TossConfig`). Prod needs `live_` key, non-prod rejects `live_`. Unit tests in `TossConfigTest`.

**Open risks**
- Idempotency key is not scoped per endpoint. The same key with the same body hash on checkout and cancel replays the wrong response. Needs a namespace.
- Idempotency 15-day retention cleanup job not built.
- `StockLedgerIT`, `PaymentReplayIT`, and the other Testcontainers ITs have not run.
- Toss webhook signature scheme and header are unverified against Toss docs.
- Intent expiry worker not built.

## P4/P5 settlement, returns, shipping, reviews (integrator pass)

**Verified this pass**
- `./gradlew --offline spotlessApply compileJava compileTestJava test -x jacocoTestCoverageVerification`: compiles. 361 tests run, 11 failed. All 11 are Docker-only `initializationError` (Testcontainers, daemon down): FlywayMigrationTest, AddressRepositoryTest, AdsFlowIT, AuditChainIntegrationTest, JdbcAuthStoresTest, CatalogSearchIT, StockLedgerIT, ConsentRegistryIntegrationTest, PaymentReplayIT, ReviewRepositoryTest, LedgerConstraintsIntegrationTest.
- `ArchitectureTest` (all 3 rules including `everyControllerMethodIsAuthorized`) and `ModulithTest.moduleBoundariesHold` green.
- Pure unit tests for settlement, returns, shipping, review green.

**Security review (code read, no CRITICAL or HIGH found)**
- Ledger: `LedgerPoster` enforces zero-sum before commit; deferred DB trigger covered by `LedgerConstraintsIntegrationTest` (not run).
- Payouts: `PayoutService` locks rows (`FOR UPDATE`), state-checks `PROPOSED`, blocks self-approval, enforces 24 h account hold, step-up above 5M KRW, monthly cap (rejected rows excluded). Dispatch passes payout id as provider idempotency key. Concurrent approve loses at the lock and gets 409.
- Bank account: `FieldCipher` encrypts `account_enc`; only `last4` is stored in clear.
- IDOR: returns use `buyer_id` / `seller_id` predicates and `FOR UPDATE` on seller paths. Reviews gate on delivered purchase via `JdbcReviewPurchaseAdapter`; own-content vote and report refused.

**Open risks**
- Payout dispatch: crash or failed tx after gateway `SENT` leaves row `APPROVED` with no re-dispatch path. Stuck payouts need an ops sweep, and a retry must reuse the same key.
- Toss payout adapter is a 501 stub. Mock gateway is default. F08-04 not done.
- Order and payment events not wired into settlement and returns (`SettlementInbound`, `ReturnRefundRequested` consumers).
- F12-03 (partial, not DONE): `ReviewPublished`/`ReviewHidden` events and photo presign not built.

**DONE**
- F07-02 Return and exchange request and inspection
- F08-01 Double-entry ledger and journal rules
- F08-02 fee_policy versioned rows
- F08-03 Payout create and approve with step-up above 5M KRW

## Wave 3 (wiring, ci-fix, customer/console slices, security pass)

**Verified this pass**
- `backend: ./gradlew --offline spotlessApply compileJava compileTestJava test -x jacocoTestCoverageVerification`: compiles, 367 tests, 11 failed. All 11 are Docker-only `initializationError` or Flyway/Testcontainers (AddressRepositoryTest, AdsFlowIT, AuditChainIntegrationTest, JdbcAuthStoresTest, CatalogSearchIT, StockLedgerIT, ConsentRegistryIntegrationTest, PaymentReplayIT, ReviewRepositoryTest, LedgerConstraintsIntegrationTest, FlywayMigrationTest). Not run locally: CI is the gate.
- JS: every bare import in `apps/customer`, `apps/web`, `apps/console` is declared in its package.json. `packages/ui` imports `react` and `react-native` without declaring them (Expo peers); fix needs a lockfile update, so not changed.
- i18n: `packages/i18n` check passes; every `t("...")` key used in the three apps exists in `en.json`.
- Web: JSON-LD escapes `<`; `CampaignFrame` and console `PreviewFrame` sandbox omit allow-scripts and allow-same-origin.

**Security review**
- Partial refund: `PaymentApiImpl.refundPartial` caps each call at the captured amount. Idempotency key is the return id, so a replayed return does not refund twice. Cumulative refunds tracked in `payment.refunded_krw` (V26) with `payment_refund` keyed by refund key; conditional UPDATE caps total at captured amount, replays are no-ops.
- Payout redispatch: dispatch key is the payout id, so re-dispatch cannot double-pay at the gateway. Open: a crash after `SENT` leaves the row `APPROVED`.
- OTP send: per-destination limit (3 per 10 min) and Turnstile. No per-IP cap. Open.
- Console step-up: server returns 412 `STEP_UP_REQUIRED`; the UI shows a message only, no passkey re-auth. Open.

**DONE**
- F06-01 payment_intent and confirm with amount check

**Open**
- F08-04 Toss payout adapter still a stub.
- F10-03 partial (approve/reject shipped, step-up flow missing).
- F11-02/F11-03 partial (OrderPlaced notify only; OTP sender not routed through notify).
- F12-03 partial (public review routes shipped, events and photo presign not built).
- `docs/ci-js-errors.md` absent; JS CI failed at install.

## Apps wave 3 (8 UI slices merged)

**Merged**
- i18n: 8 `pending/*.{en,ko}.json` deep-merged into `en.json` and `ko.json`. Pure additions, 0 conflicts. CRLF kept. `pending/` removed. `check-i18n` ok, 7/7 tests.
- Removed unused `seller.settlementSoon` (replaced by seller dashboard links).

**Wired**
- console `router.tsx`: `/review-reports`, `/seller-applications`, `/ads/campaigns[/$id]`, `/cms/pages[/$id]`. `/campaigns` retired.
- console `ui/Shell.tsx` nav and `auth/policy.ts` `SCREEN_MIN_ROLE` (new keys STAFF; required for the `satisfies` typing).
- Retired mock campaign code: `screens/Campaigns.tsx`, `screens/PreviewFrame.tsx` (only user), `api/admin.ts` campaign methods, `CampaignItem`/`CampaignDraft` types.
- customer `orders/[id]`: `OrderTimeline` card, `ReturnEntryButton` when PAID.
- customer `profile`: notification settings and returns links (inside signed-in branch).
- customer `product/[id]`: `ReviewsSection`.
- customer `(seller)/index`: money, status, returns, reviews links.
- `docs/wiring/*` applied and removed.

**Not wired (blocked)**
- Review write button in `orders/[id]`: `OrderItem` has no `productId`.
- `(seller)/_layout` redirects non-SELLER users, so applicants cannot reach `money/status`.
- Optional Stack entries (`settings/notifications`, `review/[productId]`) skipped; expo-router auto-registers them.
- Web CSP `img-src` allows only the media origin; CMS https images from other hosts are blocked. `frame-src` covers the ads origin only; srcdoc frames need a browser check.

**CI (main, ci.yml)**
- Run 47821612083 `js` failed at `@kovil/i18n:lint`: `no-undef` for `process`/`console` in `scripts/check-i18n.mjs`. Fixed: `packages/i18n/eslint.config.mjs` adds node globals for `**/*.mjs`.
- Run 47822100930 (newest) `js` skipped (no JS change); not re-run.
- Turbo stops at first failure (no `--continue`), so CI never reached typecheck/test for other packages. Unknown state.
- `packages/ui/package.json`: peerDependencies `react >=19.0.0`, `react-native >=0.88.0`. No lockfile change.

**Verified**
- Bare-import scan over `apps/*` and `packages/*`: every import declared.
- Literal `t("...")` keys in customer and console all exist in `en.json`.

**Open**
- Nothing run locally (no install): tsc, eslint and vitest for wave-3 code unverified.
- Campaign edit, returns oversight, KYC detail and review eligibility endpoints absent from openapi.

## Wave 4 (refunds, returns oversight, review eligibility, openapi merge)

**Changed**
- Partial refunds cumulative: `payment.refunded_krw` (V26) and `payment_refund` keyed by refund key. `PaymentApiImpl.refundPartial` inserts the key, then conditional UPDATE caps the total, then calls the gateway inside the same tx (gateway failure rolls back the local total). `REFUND_EXCEEDS_CAPTURED` 409.
- `OrderItem.productId` (join on `product_variant`/`products`, no migration).
- `GET /v1/me/review-eligibility?productId=` (ORDER_PLACE, buyer-scoped; returns orderId and sellerOrderId only when a delivered purchase exists).
- `GET /v1/admin/returns` (status, kind, limit clamped 1..100) and `GET /v1/admin/returns/{id}`, `admin:return:read` granted to ADMIN (V23). Buyer id and photo keys not exposed.
- Customer: seller status route open to applicants; `ReviewEntryButton` on delivered orders; exchange size picker receives product.
- `packages/api/openapi.yaml`: new paths, `ReviewEligibility`, `OrderItem.productId`. No `docs/openapi-pending/` fragment existed to merge.

**Verified**
- `backend: ./gradlew --offline spotlessCheck compileJava compileTestJava test -x jacocoTestCoverageVerification`: 405 tests, 11 failed, all Docker/Testcontainers `initializationError` plus FlywayMigrationTest (same set as wave 3).
- New unit tests passing: `PaymentApiRefundTest`, `AdminReturnServiceTest`, `ArchitectureTest`.
- openapi.yaml parses (3.1.0, 107 paths), no duplicate operationIds. `packages/api` test not run (no install).

**Security review**
- No CRITICAL or HIGH findings left open in either scope.
- Full cancel (`cancelForOrder`) does not consume `refunded_krw`. Toss rejects over-cancel (`PAYMENT_CANCEL_REJECTED` 409), so not a money leak, but the cancel fails locally. Open: cancel only the remaining amount.
- Partial refund after full cancel returns `REFUND_EXCEEDS_CAPTURED` (status is no longer APPROVED). Safe, message is misleading. Open: dedicated error code.
- Review eligibility does not check for an existing review. Open.

**DONE**
- F06-03 Refund and cancel flows

**Open**
- Console returns screen (wave-3 open item) and F10-03 step-up flow.
- F12-03 review events and photo presign (partial).
- KYC detail, ads items: not started.
- Customer TS not type-checked; `src/schema.ts` not regenerated.

## Wave 5 (8 slices: otp-caps, otp-sender, event-notify, step-up, ads-admin, kyc-admin, console-returns, refund-fixes)

**Verified**
- `backend: ./gradlew --offline spotlessApply compileJava compileTestJava test`: compile green; ModulithTest green after moving `OrderDelivered` to `order.api` (breaks integration -> notify -> shipping cycle) and adding `auth/api/package-info.java` (`@NamedInterface("api")`). Remaining failures: Docker/Testcontainers `initializationError` plus FlywayMigrationTest only.
- `jacocoTestCoverageVerification` not green: skipped by test failures (Docker).
- openapi: 4 fragments merged into `packages/api/openapi.yaml`; no dangling `$ref`, no duplicate operationIds, all paths `/v1`. File re-serialized by PyYAML (large whitespace diff, same content).
- i18n: `pending/*` deep-merged into `en.json`/`ko.json`; `check-i18n.mjs` passes.
- Console: router `/returns`, Shell nav item, `returns` in `SCREEN_MIN_ROLE` (STAFF). Not typechecked (no node_modules).

**Security review**
- Step-up: token bound to user, SHA-256 stored, 5 min TTL, TOTP rate-limited. Token is reusable within TTL (not single-use). Open by design.
- OTP caps: IP taken from `getRemoteAddr` (X-Forwarded-For not trusted). Device cap uses client `X-Device-Id`, so rotating it bypasses the device cap; IP cap still applies. Behind a proxy, all clients share one IP bucket unless forward headers are configured. Open.
- Ads PATCH: `hasAuthority('ad:manage')`. JWT authorities are ROLE_* only, so this fails closed for everyone. Same as existing `ad:review` gates. Open.
- KYC: fixed. `salesRegNo` was returned in clear; now masked like `bizRegNoMasked`. Test and openapi updated.
- Refund: full cancel now refunds remainder under row lock inside `@Transactional`. Math checked; no leak found.

**DONE**
- F01-03 Abuse baseline: Turnstile, rate limits
- T01-04 Email OTP via SES port
- F11-02 Outbox to SQS to channel workers, DLQ
- T02-06 DEVELOPER-only write path; step-up stub
- F13-01 Placements and campaigns, seller bids and caps
- F10-03 Seller verification and payout approval
- F07-02 Return and exchange request and inspection
- F06-03 Refund and cancel flows

**Open**
- Not committed or pushed. Docker ITs unverified.
- Console returns: no timeline or items in ReturnView; no list cursor.
- Step-up Console `stepUp.test.ts` not run.

## Wave 6 (6 slices: ui-motion, home, pdp, web-seo, visual-qa, ops)

**Verified (local)**
- i18n: `pending/{home,pdp,web-seo}.{en,ko}.json` deep-merged into `en.json`/`ko.json` (no key conflicts); pending dir deleted; `check-i18n.mjs` passes; `node --test` 7/7.
- Customer home/pdp named imports from `@kovil/ui` resolve to existing exports (incl. `tokens`/`format` star re-exports, `gradient.tiles`). Bare imports (`expo-image`, `@expo/vector-icons`, `react-native-reanimated`, `react-native-safe-area-context`, `expo-router`, `vitest`) all declared in `apps/customer/package.json`.
- `actionlint` clean on `e2e.yml`; YAML parses.
- Terraform: `fmt -check -recursive` clean; `validate` valid in dev, stg, prod.

**Not run (no local installs)**
- vitest, tsc, lint, `next build`, lighthouse, Playwright visual, expo export.
- Terraform plan (no apply).

**Open**
- ui-motion: Reanimated layout-builder chains and `GlassView tintColor` tsc; reduce-motion/transparency device check; Press highlight untested on device.
- home: `/v1/products` has no `cursor` param (infinite scroll inert until openapi adds it); `useFeed` untested; "Trending" ranks by discount depth.
- pdp: no device test of pinch or sheets; shipping thresholds hardcoded; share has no URL.
- web-seo: `SITE_ENV=production` required in deploy env (else noindex); `SITEMAP_PRODUCT_SHARDS` manual; needs API count/sitemap endpoint; `/search` route missing (SearchAction dangles); OG font lacks Hangul; Naver/Daum meta unverified.
- visual-qa: customer expo export is build-check only; console `ar` may be unsupported.
- ops: SNS email subscriptions and billing alerts per account to confirm; us-east-1 billing alarm has no dashboard widget; PIPA 72h and PIPC/KISA details unverified.
- Not committed or pushed.

## Wave 7 (9 slices: promo, points, referral, analytics, search, recs, seller-wizards, pay-methods, price-protect)

**Verified (local)**
- Backend: `./gradlew --offline spotlessApply compileJava compileTestJava` green. Unit tests 543 run, only Docker-backed tests fail (Testcontainers, 17). ArchitectureTest, ModulithTest, PermissionSeedGuardTest pass.
- Fixed in merge: `DiscountCalculatorTest` (undefined `lines`, seller-only expectation), `TierTest` (GOLD 999 at 2% = 19, not 0), `OrderController` helper flagged by ArchUnit, `priceprotect` allowedDependencies missing `shared`.
- OpenAPI: fragments merged (`openapi.yaml` 127 paths), OAS 3.1 nullable converted to type unions, every new op has summary, operationId and x-permission (public ops `security: []`). Redocly lint: 0 errors, warnings only.
- i18n: `pending/*` deep-merged into `en.json`/`ko.json`; `check-i18n.mjs` ok.

**DONE**
- DONE: F05-04 Coupon and promo preview hook
- DONE: F15-02 Coupons with stacking rules
- DONE: F15-03 Points ledger, check-in, tiers
- DONE: F15-01 Referral and welcome pack
- DONE: F16-01 events table, monthly partitions, first-party click IDs
- DONE: F16-02 Materialized views for seller and ops KPIs
- DONE: F16-03 Funnel dashboard in console
- DONE: F12-01 PG FTS and pg_trgm search v1, attribute filters
- DONE: F12-02 Rule-based recommendations (co-view)
- DONE: F09-01 Seller onboarding wizard (L1 and manual docs)
- DONE: F09-02 Product submit wizard and review status
- DONE: F06-04 Payment methods: virtual account, easy pay
- DONE: F07-03 Price-protection credit

**Wiring applied**
- Console: `/funnel`, `/promo/coupons` routes, nav, policy keys.
- Customer: PDP `YouMayAlsoLike` rail; profile links to points, referral, coupons; seller gate admits `onboarding`; `products/new` redirects to wizard; `ProductForm.tsx` deleted.
- Backend: `order.PaymentOrderListeners` (VA hold extension, PaymentFailed cancel); `loyalty` consumes `ReferralRewarded` (V33 kind `EARN_REFERRAL`).

**Open**
- Not committed or pushed. Docker ITs unverified (Flyway, all Testcontainers). jacocoTestCoverageVerification not verified.
- No npm install: vitest, tsc, expo, next not run.
- Analytics `productId` is `long` (internal id); contract says UUID. Needs catalog port.
- `WelcomePackRequested` has no promo consumer (WELCOME_V1 bundle undefined).
- Referral: `EXPO_PUBLIC_WEB_ORIGIN` unset; device fingerprint from client header; reward runs synchronously in PurchaseConfirmed tx.
- Coupons: category scope not built; seller-funded discounts not in settlement.
- Points: earn per order not per seller order; refunds don't reverse earn.
- Price-protect: customer claim button not wired; no Testcontainers IT.
- Seller: products list REJECTED/reviewNote link not wired; no upload endpoints; no per-variant price or shipping fields.
- Pay-methods: Toss VA field names and webhook signature scheme unverified.
- Business assumptions: points rates, ₩20k referral threshold, 50% checkout cap.

## Wave 8 (9 slices: turnstile-hibp, passkeys, sqs-outbox, push-alimtalk, payout-recon, flags-perms, audit-partitions, ds-gates, checkout-ads-web)

**Verified (local)**
- Backend: `./gradlew --offline spotlessApply compileJava compileTestJava` green. `test`: 644 run, 26 failed, all Testcontainers-backed (Docker down). ArchitectureTest, ModulithTest, PermissionSeedGuardTest pass. Fixed in merge: `AuditRepository`/`AuditWriter` visibility for ITs, `EventExternalizerTest` compile, `PushReceiptCheckerTest` and `SoftAuthenticator` -Werror warnings, `FeatureFlagController` helpers moved to `FlagValidation` (ArchUnit @PreAuthorize rule).
- Security fix: HIBP outage now fails closed (`SERVICE_UNAVAILABLE` 503) instead of allowing the password. Turnstile fail-closed unchanged.
- OpenAPI: fragments merged into `openapi.yaml` (135 paths), operationIds unique, every op has summary, refs resolve. `ProblemDetails` ref in push fragment corrected to `Problem`. Redocly lint not run (no node_modules).
- i18n: `pending/*` merged into `en.json`/`ko.json`; `check-i18n.mjs` ok.
- Console: `/flags` and `/recon-breaks` routes, nav entries and `SCREEN_MIN_ROLE` added.

**Open**
- Jacoco gate fails: `com.kovil.shared.events` 0.59 vs 0.80 floor (needs Docker ITs or more unit tests).
- Docker ITs unverified: Flyway V40-V45, AuditPartitionIT (V45 hash chain), PasskeyRepositoryIT, EventOutboxIntegrationTest, ReconBreakIntegrationTest.
- `docs/wiring/*` not deleted: customer `_layout` wiring (push registration, passkey sign-in, checkout seller blocks) not applied; operator env notes kept there.
- `ds-gates`: no backlog item matched; `packages/api/src/schema.ts` placeholder; `intl-messageformat` not in lockfile.
- Accepted risk: push token `ON CONFLICT` reassigns ownership to the new user (device takeover on login).
- Passkey: staff 200 Session (doc said 204), customer hook not built. Payout: webhook not built, Toss payload fields unverified.

**DONE**
- DONE: T01-05 Turnstile verify on signup and OTP send; Bucket4j on Caffeine
- DONE: T02-03 audit_log partitioned monthly, append-only trigger, AuditWriter
- DONE: T02-04 Audit read API (ADMIN read, DEVELOPER full)
- DONE: F10-04 DEVELOPER: settings, flags, role grants, audit viewer
- DONE: F11-02 Outbox to SQS to channel workers, DLQ
- DONE: F13-03 Sandbox serving on ads-usercontent domain, CSP
- DONE: F05-03 Checkout UI and seller identity block

## Wave 9 (8 parity slices: likes-follow, recent-viewed, product-qna, fit-profile, time-deals, inbox, support, confirm-receipts)

**Verified (local)**
- Backend: `./gradlew spotlessApply compileJava compileTestJava` green. `test`: 723 run, 34 failed, all Testcontainers-backed (`initializationError`, Docker down). ArchitectureTest, NewArrivalListenerTest, TemplateCatalogTest pass. `jacocoTestCoverageVerification` passes on existing exec data.
- OpenAPI: 202 ops, operationIds unique, every op has summary. Redocly lint not run (no node_modules).
- i18n: `pending/*` already merged; `check-i18n.mjs` ok. `docs/wiring` already folded into `DEPLOY-notes.md`.
- Security review: likes, follows, secret Q&A, tickets, inbox, recent and fit profile are owner-scoped on every query. Fit metrics sealed via `FieldCipher`. Purchase confirm is one guarded `UPDATE ... FOR UPDATE SKIP LOCKED` per row, so one event per transition.
- Fix: time-deal checkout reserves only the deal-priced SKUs and fails with `TIME_DEAL_UNAVAILABLE` if a quoted deal lost quota before the lock. `activeItems` ordered by id to avoid lock-order deadlocks.

**Open**
- Docker ITs unverified: V46-V53 Flyway, TimeDealReservationIT, FitRepositoryTest, RecentRepositoryIT, InboxServiceIntegrationTest, PurchaseConfirmationRepositoryIntegrationTest.
- Fit similar-buyer counts read plaintext `review.height_cm`/`weight_kg`. Counts can be probed with narrow ranges; add a minimum sample threshold.
- Merged `origin/main` (CI fixes) into wave/w9 without conflicts.

## Wave 10 (AI platform slices: categorize, search-rerank, support-assistant, seller-assistant, fraud-ops)

**Merged this wave**
- F17-03 categorization: `CategoryRules`/`CategoryKeywords`, `PiiRedactor`, `ProductCategorizer`, V57, `PUT /v1/admin/products/{id}/category`, `ReviewDetail.categorySuggestion`, console `CategorySuggestion` panel.
- search-rerank: `QueryEmbedder` port (noop default), `SemanticRerank`, `QueryEmbeddingCache`, V58, `GET /v1/products` hybrid ranking behind `search.semantic`, offline eval script `backend/scripts/search-eval/`.
- support-assistant: `com.kovil.supportassist` (consent + messages), V59. Tool data scoped to caller `buyer_id`.
- seller-assistant F17-06: `POST /v1/seller/assist/listing-drafts` behind `ai.seller_assist` (off), V60, customer `ListingAssistPanel` mounted in product wizard basics step (category mapping not wired).
- fraud-ops: `com.kovil.fraud` assess/review/decision/ops brief, V61, console `/fraud` and `/ops/brief`.
- OpenAPI fragments folded into `packages/api/openapi.yaml` (`categorySuggestion` on ReviewDetail). i18n folded into `en`/`ko`; `check-i18n` passes.
- `system.api` exposed as `@NamedInterface("api")` (ModulithTest green).
- Security fix: seller-assist resident-number pattern now covers foreign-resident 5-8 prefixes.

**Not done / open**
- ai-core: `com.kovil.ai` module (AiGateway, Bedrock Titan embeddings + Converse, one PiiRedactor, `ai_usage` V56 monthly cap). Off by default (`kovil.ai.enabled`); slices fall back to rules/templates when disabled or over budget.
- Four PII redactors (catalog, query, fraud, seller) have divergent patterns. Consolidate into the ai module redactor.
- Docker ITs not run (29 Testcontainers failures, all `PostgresIntegrationTest` init). Includes FraudFlowIT, SupportAssistSqlIT, ProductCategorySuggestionIT, V57-V61 migrations unverified.
- Jacoco gate: `com.kovil.shared.events` 0.74 vs 0.80.
- Console and customer TS unverified (no `npm install`). Redocly lint not run.
- Seller category codes not mapped to catalog ids.

## Wave 11 (media, trust & safety, PIPA, carrier tracking, hardening, ops drills, email)

**Merged this wave**
- media: `com.kovil.media`, presigned PUT bound to type and exact length, server-side magic-byte sniff and WebP re-encode, V62. `POST /v1/media/uploads`, `POST /v1/media/uploads/{id}/complete`, `GET /v1/media/{id}`. Public API `MediaApi.requireReadyOwned`, `publicViews`.
- trust-safety: `com.kovil.trust`, reports, takedowns, counter-notices, sanctions and appeals, V63. `TrustStatus` API for consumers.
- pipa: `com.kovil.privacy`, consents, acceptances, deletion, signed export download, retention rules, V64. Public: `GET /v1/me/privacy/documents/current`, `GET /v1/me/privacy/exports/{id}/download` (HMAC link).
- carrier: Delivery Tracker gateway behind `kovil.carrier.tracking.provider`, polling only, KDEXP/DAESIN/ILYANG codes, V65.
- sec-harden: step-up single-use grants, OTP device id signed and echoed as `X-Device-Id`, metric cipher, V66. Closes #171, #172.
- ops-drills: restore-drill and load-test workflows, ecs-deploy action verifies cosign and CycloneDX attestation.
- email: SES events, one-click unsubscribe, template preview, suppression, V67. `POST /v1/notify/unsubscribe`, `POST /v1/notify/ses/events` in `PUBLIC_POST_ROUTES`.
- OpenAPI fragments folded into `packages/api/openapi.yaml` (Redocly lint valid). `docs/openapi-pending/` removed. `check-i18n` passes.
- `ArchitectureTest.MODULES` gains media, trust, privacy.

**Not done / open**
- Docker ITs not run (MediaFlowIT, TrustStatusIT, pipa Testcontainers IT, StepUpGrantRepositoryIT, EmailSuppressionRepositoryIntegrationTest, AiBudgetReservationIT). Repository `*Test` classes that need Testcontainers also fail locally with no Docker.
- Carrier: Delivery Tracker endpoint, field names and carrier ids unverified against vendor docs.
- Email: SNS signature not verified (URL token gate only). OTP locale not wired.
- pipa i18n pending locales (`packages/i18n/locales/pending/pipa.*.json`) not written.
- Security review was targeted (presign, sniff/re-encode, export signature, step-up replay, SES token). Not exhaustive.

## Wave 12 (newcomer kit, USIM/eSIM, seller dashboard, console T&S, legal pages, tax invoices)

**Merged this wave**
- newcomer F15-04: V70 `product_attr_schema` + bundles, `com.kovil.bundle` (stock = min over components, LIVE-only), `catalog` Newcomer endpoints, customer `/newcomer`, `/bundle/[id]`. Food-label fields are an engineering reading of 식품 표시기준; legal to verify.
- telecom F15-05: V71 `com.kovil.telecom` (partners, listings, orders, HMAC callbacks, commission ledger). Partner HIREVISA disabled; listings inactive. Launch blocked on 전기통신사업법 memo.
- seller-dash F09-03: customer `(seller)/dashboard`. Ad-spend card stub until E13.
- console-ts: trust queue, media moderation, user lookup screens (`/trust`, `/media/moderation`, `/user-lookup`, STAFF). **Backend endpoints not built** (`/v1/admin/trust/*`, `/v1/admin/media/*`, `/v1/admin/users/*`).
- legal-web: `/[locale]/legal/{terms,privacy,refund,youth,business}`, `BusinessFooter` (env-driven, `[TBD]` when unset). Draft copy, counsel review gate (ADR-033).
- tax-invoice F08-06: V72 `com.kovil.taxinvoice`, `integration/popbill`, `integration/tosscashreceipt`. Provider off by default; rows stay PENDING.
- OpenAPI fragments folded into `packages/api/openapi.yaml` (+210 paths total on branch, redocly lint passes, 0 errors). i18n folded into `en`/`ko`; `check-i18n` passes.
- Wiring applied: console router/Shell/policy, web layout footer, customer profile legal entry, home newcomer/telecom entries, seller home dashboard entry, ArchitectureTest module list (`telecom`, `bundle`, `taxinvoice`).

**Security review (CRITICAL/HIGH)**
- Fixed: `cash_receipt.identity_no` (phone/card number, PII) now `FieldCipher`-encrypted at rest (BYTEA, V72 edited pre-release).
- Fixed: `PopbillProperties.toString()` masks the HMAC secret.
- Fixed: customer tax endpoints lacked `@PreAuthorize` (ArchitectureTest violation).
- Fixed: `Identifiers.mask` throws on values shorter than 4 chars (now masks fully).
- Fixed: `"[\s-]"` invalid Java escape in `TaxInvoiceService` (compile error from merge).
- Reviewed, no change: bundle stock. Holds use the conditional UPDATE in `StockLedger` (oversell-safe, sorted SKU order). `BundleService.units` is display-only. Checkout does not call `skuQuantities` yet, so kits are not purchasable.
- Reviewed, no change: telecom callback replay. 300 s timestamp window plus signed `eventId` dedupe (`telecom_callback` PK) makes replays a no-op. No separate nonce header; `eventId` is the nonce. Partner is disabled, so the contract is free to change before enabling.
- Contract: `x-permission` added to new-wave ops (`seller:bundle:write`, `telecom:*`, `tax:*`, `support:pii:reveal`). `support:pii:reveal` is a new permission name and needs a V-seed plus step-up enforcement when the console backend lands.

**Not done / open**
- Console backend for trust/media/user-lookup (contract only).
- Checkout integration: kit holds via `BundleApi.skuQuantities`; bundle-status and cart-kit guard.
- Tax forms on order detail; console tax-invoice list. Toss `계좌이체` not mapped.
- Pre-existing records with secrets lack masked `toString` (`CryptoProperties`, `TossProperties`, `TossPayoutProperties`).
- Telecom: no retry job for PENDING orders; `POST /v1/telecom/orders` has no Idempotency-Key.
- Customer and web TS not typechecked (no `npm install`).

**Test notes**
- `./gradlew spotlessApply compileJava compileTestJava test jacocoTestCoverageVerification`: compile green. 851 test cases; all non-Docker unit tests and ArchitectureTest pass. 36 suites fail with Testcontainers "no valid Docker environment" (ITs + FlywayMigrationTest + AuditPartitionIT). Coverage verification passed for kovil-app.
- Not run: Docker ITs, customer/web/console vitest and tsc.

## Wave 13 (console T&S wiring, privacy center, SNS signatures, CI IT guard, i18n)

**Merged this wave**
- console-wire: trust reports/sanctions/takedowns/media/user-lookup clients wired to contract. Router `/trust/takedowns`. `docs/wiring/console-wire.md`. Folded `console-wire` OpenAPI fragment into `packages/api/openapi.yaml` (+3 schemas, POST bodies, two GET response schemas) and regenerated `schema.ts`. Takedown shapes are PROPOSED pending backend owner.
- privacy-ui: customer `/settings/privacy`, consents, deletion (typed `DELETE` gate), exports, `PaymentTrustLine` at checkout. `docs/wiring/privacy-ui.md`.
- sns (#175): `SnsSignatureVerifier` checks SNS v1/v2 signatures, topic, 1h freshness, replay. `NotifyEmailController` signed Type replaces the unsigned header. `docs/wiring/sns.md`.
- ci-its: backend job asserts every `*IT`/`*IntegrationTest` class executed and has no skips.
- pipa-i18n: 293 keys each for zh-Hans/vi, folded into locales. Coverage zh-Hans/vi 26.3%.

**Security review**
- SNS: signature, topic, age, replay checked before key use. `SubscribeURL` only fetched on SNS https hosts. Shortcut kept: replay and cert cache are per instance.
- Account deletion: gate is a typed phrase only. No server step-up. Open.
- PII reveal: server step-up headers passed; reason stored with the audit event.

**Test notes**
- `SesEventHandlerTest` 12/12. `check-i18n` ok. `check-i18n.test.mjs` 8/8. `icu.test.mjs` fails (`intl-messageformat` not installed).
- Not run: customer/console vitest and tsc (no `node_modules`). Docker ITs not run locally.

**Not done / open**
- Deletion has no server re-auth. No export list endpoint.
- SNS replay guard is per instance.
- Takedown and sanction response shapes need backend owner sign-off.

## Wave 14 (21-locale translations, deletion re-auth, contract fix, quality audit fixes)

**Merged this wave**
- i18n: 19 locales promoted from `pending/` to `packages/i18n/locales/` (ar, bn, hi, id, ja, kk, km, ky, mn, my, ne, ru, si, th, tl, ur, uz, vi, zh-Hans). All 21 locales (en, ko included) now carry 1508/1508 keys. `check-i18n` reports every locale at 100%. Added the five `privacy.delete.reauth*` keys to ko, zh-Hans, vi. Other locales were translated with them. Glosses kept for 광고성 정보 수신 동의 and 통신판매업 신고. Brands (CJ대한통운, Toss Payments) kept as-is. `{arg}` placeholders unchanged.
- deletion re-auth: `PrivacyController` returns 412 `STEP_UP_REQUIRED` without a step-up token. OTP fallback `POST /v1/auth/step-up/otp` for accounts without TOTP. openapi `required: true` on both bodies.
- audit (`docs/audit/2026-12-08.md`): fixed C1 (paid orders marked PAID via `markPaid`), C2 (cancel refunds via `cancelForOrder`), H1 (approved sellers get SELLER role), H2 (CONFIRMING intents swept on expiry), H3 (settlement release sweep isolates bad rows), M1 (hold-expiry sweep isolates bad rows). Open: H4, M2, M3, N1.

**Test notes**
- `check-i18n` ok, 21/21 at 100%. `icu.test.mjs` still needs `intl-messageformat` installed; ICU validation here was structural only.
- Docker ITs not run locally. The SQL change for H2 needs the Docker IT.

**Not done / open**
- Audit H4 (return refunds do not reverse seller payable), M2 (client IP behind ALB and Cloudflare), M3 (idempotency claim stuck IN_PROGRESS), N1 (approval after expiry or cancel). Each needs a design decision.
- Frontend deletion flow (`DeleteAccountSection.tsx`) not run: no `node_modules`.
- No oasdiff exception for the new 412 response.

## Wave 16 (close remaining code-gap issues)

**Verified (local)**
- Backend: `./gradlew --offline spotlessApply compileJava compileTestJava test jacocoTestCoverageVerification`. Unit tests green; 52 failures are Docker-backed ITs (no Docker locally). ArchitectureTest passes; new `roleRowsAreWrittenOnlyOnTheRoleGrantPath` exempts `*Test` classes. JaCoCo verification passes.
- OpenAPI: `docs/openapi-pending/*` folded into `packages/api/openapi.yaml` (settlement `/v1/me/coupons` replaces the old block; seller-tools paths and schemas added). OAS 3.1 `nullable` converted to type unions. Redocly lint: 0 errors. `src/schema.ts` regenerated with openapi-typescript 7.13.0.
- i18n: seller-tools pending deep-merged into en/ko; 10 new keys plus 9 pre-existing `w.product.gallery` / `returns.quote*` keys translated into all 19 other locales. `check-i18n` ok, coverage 100%. Non-en/ko drafts need native review.
- Config: `kovil.events.sqs.queues.seller` added (`SELLER_EVENTS_QUEUE_URL`), required in stg/uat/prod when SQS is on.

**Open / owner-gated**
- #144 DB restore drill and #145 2x/10x load runs: need a deployed env and AWS.
- #67/#73/#170 bundle split: needs ADR-012 owner decision.
- #118 ads-sandbox infra (separate eTLD+1, DNS, Cloudflare route): owner/infra.
- Seller SQS queue env var must be provisioned before stg/prod deploy.
- #98 document upload inert until `expo-document-picker` is added.
## Control Center (settings registry, console control center, live config, ops kill switches, capabilities)

**Merged this wave**
- Settings registry (`system/registry/`, `SettingsService`, `SettingsController`): typed specs with source (DB, ENV, DEFAULT), version history, rollback, group save with `dryRun`, and scheduled changes. Migration `V81__control_center_settings.sql` (`setting_history`, `setting_schedule`).
- Console control center (`apps/console/src/settings/`, `dashboard/`, `health/`): schema-driven category screens, diff confirm, schedule and history UI. Copy in `packages/i18n/locales/`.
- Live propagation (`system/live/`, `packages/config/live/`): `GET /v1/config/public` (ETag, 30 s) and `GET /v1/config/stream` (SSE, `Last-Event-ID` replay). Epoch lives in `system_settings` `live.epoch`.
- Ops kill switches (`system/ops/`): maintenance, read-only, disabled features, semver floors. Migration `V82__feature_check.sql`. Maintenance bypass is limited to DEVELOPER, ADMIN and STAFF.
- Capabilities (`rbac/Capability*`, `security/`): `GET /v1/me/capabilities`, step-up gate, lockout guard, CIDR allowlist.
- OpenAPI: four pending fragments folded into `packages/api/openapi.yaml`, `schema.ts` regenerated. Pending i18n folded into all 21 locales.

**Migrations**
- `V81__control_center_settings.sql` and `V82__feature_check.sql`. Renumbered from V77 and V78 because `main` already used those numbers. Both are additive.

**Test notes**
- `gradlew spotlessApply compileJava compileTestJava test jacocoTestCoverageVerification`: compile and unit tests green. Docker ITs fail locally with "no valid Docker environment" (expected).
- `ArchitectureTest.everyControllerMethodIsAuthorized`: fixed by moving SSE helpers out of `PublicConfigController` into `PublicConfigSupport`.
- `check-i18n` ok. `icu.test.mjs` still needs `intl-messageformat` installed.

**Not done / open**
- Version floors are not checked against the current store release. A floor above the store build would block clients. Needs a `latest_store_version` source.
- Critical-write 412 (CriticalGuard) vs spec 403 is still unresolved.
- Frontend vitest and tsc not run locally (no `node_modules`).
- `packages/config` gained a react peer dependency. Confirm the lockfile in CI.

## Wave 17 (auth-rbac, seller chunk, customer contract, seller tools tests, deploy config, console guard)

**Merged**
- #196 auth-rbac: kid rotation test (`TokenServiceTest.rotatedOutKeyVerifiesUntilDroppedFromSet`), spotless fix. Wiring in `docs/wiring/auth-rbac.md`.
- #191 seller-chunk: `PayoutAccountForm` lazy-loaded, `sellerLeaks()` bundle helper (warn only). Wiring in `docs/wiring/seller-chunk.md`, ADR-012 Rev 2.
- #192 customer-contract: cart/checkout/order types alias `components["schemas"]`, WireMock mapping for commerce cart/order. `Order` family kept hand-written.
- #194 seller-tools-tests: `productStatusView` helper and tests. Closes #99.
- #195 deploy-config: seller events queue module, DLQ and output in dev/stg/uat/prod.
- #193 console: `Gate` takes `perm`, Flags screen requires `flag:read`, feature self-test action.

**Open after wave 17 (owner or CI)**
- #30 kid rotation: real secret and AWS apply pending (owner).
- #43 RoleGuard: code complete. Reopened after #196 squash commit auto-closed it. Owner to confirm.
- #170, #67, #73 seller chunk: bundle split unverified. `expo export` in CI. Payout-account route may still pull the form into `__common`.
- #68, #74 customer contract: remaining parts unverified.
- #100 ad spend (needs #183), #98 document picker (owner-later), #102 and #105 console (other screens and rollout still open).
- #130 newcomer, #131 telecom (owner legal memo ADR-033), #109, #96, #94 (owner-gated).
- #125, #141 web-ai (owner inputs and legal text).

**Not done**
- PR #169 (`wave/infra-prod`) still conflicting. Not merged.
- Terraform not planned or applied.
