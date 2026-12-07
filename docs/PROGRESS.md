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
