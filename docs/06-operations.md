# KOVIL 06 · Operations (QA, Deploy, Monitoring, Backup, DR)

Status: Draft v1 · Date: 2026-12-07 · Owner: founder (solo)
Binding input: `00-decisions.md` (ADR-xxx refs). Cross-refs: `01-business.md`, `02-requirements.md`, `03-architecture.md` (module and data design), `04-platform.md` (app shells), `05-roadmap.md` (milestones L+n = months from launch), `07-growth.md`, `08-strategy.md`.
Style: `Assumption:` = unverified, re-check before the dependent ADR is implemented.

## 0. Summary

| Area | Decision | ADR |
|---|---|---|
| Test gate | Unit + module integration + contract + E2E + load + security + a11y gates per PR and per RC | 025 |
| Deploy unit | One image digest, promoted dev → stg → uat → prod; no rebuild | 024, 025 |
| Prod rollout | ECS blue/green via CodeDeploy canary 10 % / 5 min, auto-rollback on alarm | 020, 025 |
| Schema change | Forward-only Flyway, expand/contract, one-shot migrate task | 003 |
| Mobile | EAS Build/Submit; OTA via EAS Update for JS-only; fingerprint runtimeVersion | 044 |
| Observability | OTel → ADOT → CloudWatch/X-Ray; Sentry; SLOs per table 24.2 | 027 |
| Alerts | Tiered P1–P3, solo on-call, runbook per alarm | 027 (amended, see Challenges) |
| Backup | RDS PITR 35 d prod; AWS Backup daily 35 d; S3 versioning + object lock | 040 |
| RPO / RTO | Single region: RPO 5 min, RTO 4 h | 040 |
| DR tier | DR-0 (backup-restore, Multi-AZ) now; DR-1 (Tokyo pilot light) after 국외이전 disclosure | 038, 040 |

---

## 22. QA Strategy

### 22.1 Test pyramid

| Layer | Scope | Share of test count (target) | Tooling | Runs |
|---|---|---|---|---|
| Unit | Domain logic: pricing, `fee_policy`, ledger math, RBAC predicates, i18n formatters | ~60 % | JUnit 5 + AssertJ; Jest + jest-expo + RNTL (customer app); Vitest (console, `packages/ui`, `packages/i18n`) | PR |
| Module integration | Per Spring Modulith module, real PostgreSQL 17 | ~25 % | Spring Boot Test slices, Testcontainers, WireMock (Toss, SOLAPI, juso mocks; also local env per ADR-024) | PR |
| Architecture | Module boundaries, layering, no cross-module internals | gate | ArchUnit + Modulith `verify()` (ADR-001) | PR |
| Contract | `/v1` shape and breaking change | ~5 % | oasdiff (breaking-change gate, ADR-004); Schemathesis fuzz vs `openapi.yaml` on dev/stg; Pact only for partner-facing payloads (Assumption) | PR + nightly |
| E2E web | Sign-up, checkout, seller onboarding, console approvals | ~5 % | Playwright (`apps/customer` web, `apps/console`, `apps/web`) | PR smoke, nightly full |
| E2E mobile | Critical flows on Android emulator and iOS simulator | ~3 % | Maestro (YAML; Detox rejected: heavier native setup) | nightly, RC |
| Non-functional | Load, DAST, a11y, visual | n/a | k6, OWASP ZAP, axe-core, Playwright screenshots | weekly, RC |

Notes:
- Mocks never replace PostgreSQL in money, stock or auth tests (Testcontainers only).
- Toss test keys only (`test_sk`/`test_gsk` paired, ADR-031). A config validator fails startup when a `live` key is paired with a `test` key or when a `live` key runs outside prod.
- Assumption: GitHub standard hosted runners are free for public repos (repo is public per brief); verify before counting on it for iOS simulator time.

### 22.2 Coverage targets

| Scope | Target | Enforced by |
|---|---|---|
| `order`, `payment`, `settlement`, `auth` (line) | ≥80 % | JaCoCo gate in `ci.yml` (ADR-002) |
| Other backend modules | ≥70 % | JaCoCo, warn then gate at M3 |
| TS packages and apps | ≥70 % statements | Vitest / Jest coverage |
| Mutation testing (PIT on payment, settlement, auth) | trend only | Nightly; report, no gate |

### 22.3 Money and stock test rules (non-negotiable)

| Test | Assert | Layer |
|---|---|---|
| Ledger invariant | every `journal_id` sums to zero (jqwik property test, random journals) | Unit + integration |
| Amount tamper | confirm with client amount ≠ DB total → rejected, no Toss call | Integration (WireMock Toss) |
| Webhook bad signature | `tosspayments-webhook-signature` mismatch → 401, no state change | Integration |
| Webhook replay / delay | duplicate or late event after confirm → idempotent, no double capture | Integration |
| Webhook trust | Body says PAID, GET-by-orderId says otherwise → state unchanged | Integration |
| Stock race | 200 concurrent reservations on stock=50 → exactly 50 succeed (`UPDATE … WHERE qty >= n RETURNING`) | Testcontainers, concurrency |
| Idempotency | Same `Idempotency-Key` on POST `/v1/orders` and `/v1/payments/confirm` → same response, one row | Integration |
| Payout gate | Payout > ₩5M without step-up → blocked (ADR-032) | Integration |
| Outbox | Event row written in same tx as domain change; rollback removes both | Integration |

### 22.4 Security, authz and privacy tests

| Test | Method | Gate |
|---|---|---|
| Route authz matrix | Generate endpoint × role table from `role_permission`; assert deny for every lower role (deny-by-default, ADR-012) | PR (blocks) |
| Seller isolation | CUSTOMER session cannot fetch any `(seller)` endpoint or chunk (ADR-005) | E2E |
| Critical setting | ADMIN write to `critical` → 403; DEVELOPER write → `change_request` with 24 h cooldown (ADR-019) | Integration |
| PII in logs | Test logger scrubber on phone, email, RRN pattern, card pattern (ADR-039) | Unit |
| Marketing HTML sanitizer | Corpus of XSS payloads (script, on*, javascript:, external url()) → all stripped/rejected (ADR-035) | Unit, nightly fuzz |
| DAST | OWASP ZAP baseline weekly on stg (never prod); full active scan before RC | Weekly, RC (high = block) |
| Dependency and secrets | CodeQL, gitleaks, dependency-review (ADR-026) | PR |
| External pen test | Before first live payment and before L2 eKYC | Owner gate (paid vendor) |

### 22.5 Load and performance (k6)

| Profile | Shape | Pass criteria |
|---|---|---|
| Smoke | 5 VUs, 2 min | 0 errors |
| Baseline | 200 RPS, 30 min | p95 browse <300 ms; error <0.1 % |
| Launch peak | 1,000 RPS, 15 min (Assumption: 10× launch-day traffic) | Checkout p95 <800 ms; payment confirm error <0.5 % (ADR-027) |
| Flash sale spike | 0 → 2,000 RPS in 60 s | Rate limits engage (429), 5xx <1 %, no pool exhaustion |
| Soak | 150 RPS, 8 h, weekly on stg | Heap growth <10 %, no connection leak |
| Search scale | 1M synthetic SKUs | p95 <300 ms (ADR-003 OpenSearch trigger) |

Assumption: load runs need a temporarily scaled stg (ADR-024 says prod-shaped); cost = a few hours of compute, owner approves each run via `infrastructure` gate.

### 22.6 Accessibility, i18n and visual

| Area | Rule | Tool |
|---|---|---|
| Web a11y | WCAG 2.2 AA (Assumption: target standard); 0 critical/serious axe violations per page | axe-core in Playwright, PR |
| Mobile a11y | Every touchable has role and label; lint enforced | eslint-plugin-react-native-a11y, PR |
| Assistive tech | VoiceOver and TalkBack pass on critical flows | Manual, RC |
| Glass fallbacks | Reduce-motion and reduce-transparency render solid surfaces; contrast ≥4.5:1 text on glass (ADR-030) | Playwright emulation + RN snapshot, PR |
| 21 locales | ko and en keys mandatory (CI fails); other locales warn on missing keys (ADR-029) | Key-diff script, PR |
| Text expansion | +40 % width test for Thai, Vietnamese, Russian, Korean, Indonesian (Assumption) | Playwright screenshot, PR |
| RTL | ar and ur layout mirror checks (logical properties, ADR-029) | Playwright screenshot, RC |
| Visual regression (web/console) | Component and page snapshots at 360, 768, 1440 px, light and dark; threshold 0.2 %; animations frozen | Playwright snapshots, PR |
| Visual regression (mobile) | Maestro screenshot diff on key screens | RC only (Assumption) |

### 22.7 Device matrix (MVP)

| Platform | Devices | Notes |
|---|---|---|
| Android | Galaxy A-series mid-tier (ADR-030 perf target), latest Pixel emulator, Android 13 floor (Assumption) | Emulators on public-repo runners; real devices owner-gated |
| iOS | Latest and latest−1 simulator; iPhone SE-class size | Needs macOS runner; Apple Developer account owner-blocked (ADR-044) |
| Web | Chrome, Safari (iOS + macOS), Samsung Internet, Edge | Playwright projects |

### 22.8 UAT process

| Step | Action | Owner |
|---|---|---|
| 1 | Cut RC tag `rc-YYYY.MM.DD-n` from `main` | Founder |
| 2 | Terraform workspace `uat` created (ADR-024), data = masked stg copy refreshed at RC | Founder |
| 3 | 40 scripted scenario issues labelled `type:uat` (sign-up KR phone, foreigner email OTP, passport-only path, Toss test checkout, payout dry-run, seller onboarding, ad campaign, sandboxed HTML banner, 21-locale smoke) (Assumption: count) | Founder |
| 4 | External testers: 3–5 foreign residents, native zh/vi/th speakers, via TestFlight and Play internal track (Assumption: incentive budget, owner approval) | Founder |
| 5 | Severity: S1 blocks; S2 blocks unless workaround documented; S3 ships with issue | Testers |
| 6 | Exit: 0 open S1/S2, sign-off comment in RC issue | Founder (`prod` gate) |
| 7 | `terraform destroy` UAT within 24 h of sign-off | Founder |

### 22.9 Quality gates

| Gate | When | Blocks | Criteria |
|---|---|---|---|
| G1 Lint, format, types | PR | Yes | Zero errors (Spotless/Checkstyle, ESLint, `tsc`) |
| G2 Unit + integration | PR | Yes | All green; coverage per 22.2 |
| G3 ArchUnit + Modulith | PR | Yes | 0 violations |
| G4 OpenAPI diff | PR | Yes | No breaking `/v1` change without new version |
| G5 Static security | PR | Yes | CodeQL: 0 high; gitleaks: 0; dependency-review: 0 high |
| G6 E2E smoke | PR (web), merge | Yes | Critical path green |
| G7 a11y | PR | Yes (critical/serious) | 0 violations |
| G8 Image scan | build | Yes (critical CVE) | Trivy: 0 critical |
| G9 Full E2E + Maestro | RC | Yes | 100 % critical flows |
| G10 Load | RC | Yes | Pass criteria 22.5 |
| G11 DAST | RC | Yes (high) | 0 unresolved high |
| G12 UAT sign-off | RC | Yes | 0 open S1/S2 |
| G13 Migration review | Any `V*.sql` | Yes | Checklist 23.4 + timing on masked copy |
| G14 Coverage trend, mutation score | Weekly | No | Report only |

Pipeline (PR → prod):

```mermaid
flowchart LR
  PR[PR] --> G1[G1-G7 ci.yml]
  G1 --> M[merge main]
  M --> B[build.yml: image, Trivy, Cosign, SBOM]
  B --> DEV[deploy dev, auto]
  DEV --> RC{rc tag}
  RC --> STG[deploy stg: G9 G10 G11]
  STG --> UAT[UAT env: G12]
  UAT --> OWN{production env approval}
  OWN --> PROD[canary 10 % then 100 %]
```

---

## 23. Deployment Strategy

### 23.1 Pipelines per app

| Artifact | Workflows (ADR-025) | Trigger | Key steps | Artifact | Target |
|---|---|---|---|---|---|
| Backend API + workers (Gradle) | `ci.yml`, `build.yml`, `deploy-{env}.yml` | PR; merge to main; tag | Test gates → jar → distroless ARM64 image → Trivy → Cosign → SBOM → ECR push by digest | Image digest | ECS dev, stg, uat, prod |
| Infra (`infra/terraform`) | `ci.yml` (plan), `deploy-infra.yml` (apply) | PR; manual apply | fmt, validate, tflint, plan posted to PR; apply only via `infrastructure` env | Plan file | AWS, Cloudflare, GitHub |
| `apps/customer` (Expo) | `ci.yml` (mobile job), `mobile-release.yml` | PR; `mobile-rc-*` tag | Jest, tsc, lint, prebuild check, Maestro (RC); EAS Build → EAS Submit; EAS Update for JS-only | EAS build ID, update group | TestFlight / Play internal → store |
| `apps/console` (Vite SPA) | `ci.yml`, `web-deploy.yml` (matrix) | PR preview; main → dev; tag → stg/prod | Vitest, Playwright, axe, build | Pages deployment | `console.<domain>` |
| `apps/web` (Next.js, OpenNext) | `ci.yml`, `web-deploy.yml` | Same as console | Vitest, Playwright, sitemap and JSON-LD check, build | Worker version | `<domain>` (see Challenge 2) |
| `packages/api` | Generated from `openapi.yaml` | Spec change | Regenerate, diff, publish to workspace | Package | Consumers |

### 23.2 Environment promotion

| Env | Gets | Trigger | Approval | Notes |
|---|---|---|---|---|
| local | Compose stack | Manual | None | Postgres, MinIO, Valkey, Toss and SOLAPI mocks |
| dev | Every main merge | Auto | None | Nightly scale-to-0 (ADR-024) |
| stg | Release tag `v{major}.{minor}.{patch}` | Auto after dev green | None | Prod-shaped, masked data |
| uat | RC tag `rc-*` | Manual | Owner sign-off (22.8) | Destroyed after sign-off |
| prod | Same digest as passed stg/uat | Manual | `prod` env, owner reviewer | Mon–Thu 10:00–17:00 KST (Assumption); no Friday deploys; hotfix exception needs issue label `hotfix` |

Rules:
- Build once. Same digest in every env. Config differs only via `envs/{env}.tfvars` and Secrets Manager keys (ADR-024).
- Feature freeze: no prod deploy for 24 h before a seasonal campaign or flash sale; campaigns run behind flags.
- Digest pinned in the deploy workflow input; no `latest` tag deploys.

### 23.3 ECS deployment strategy

| Env | Strategy | Settings | Auto-rollback trigger |
|---|---|---|---|
| dev | Rolling, desired 1 | Deployment circuit breaker on | Circuit breaker |
| stg | Rolling, min 100 %, max 200 % | Circuit breaker on | Circuit breaker, smoke fail |
| prod | Blue/green, CodeDeploy for ECS, `CodeDeployDefault.ECSCanary10Percent5Minutes` (Assumption: name and no extra charge, verify) | Canary 10 % for 5 min, then 100 %; deregistration delay 30 s | ALB 5xx >1 % over 2 min; p95 >1.5 s over 5 min; alarm `payment-confirm-error` |

Health: `/actuator/health/readiness` gates traffic (ADR-025); `liveness` is separate and never checks DB. Graceful shutdown: Spring 30 s drain.

Why canary for prod: payment and stock code paths. Why not Lambda or App Runner: ADR-020.

### 23.4 DB migration safety (Flyway, ADR-003)

| Rule | Detail |
|---|---|
| Forward-only | No down migrations; rollback = forward fix |
| Expand → migrate → contract | (1) add nullable column, table or index; deploy code writing both; (2) backfill in batches of 1,000 rows with 100 ms pause (Assumption); switch reads; (3) drop old column in a later release (≥1 release after switch) |
| Lock safety | `SET lock_timeout = '3s'` and `statement_timeout = '60s'` at top of each migration |
| Concurrent index | `CREATE INDEX CONCURRENTLY` in its own file with `-- flyway:executeInTransaction=false` (Assumption: directive supported by pinned Flyway version, verify) |
| Partitioned tables | `events`, `audit_log` by month (ADR-003, rev.1: ledger unpartitioned); next 3 partitions pre-created by scheduled job; no whole-table ALTER without review |
| Who runs it | One-shot ECS migrate task from the same image, before service update; never at app startup; Flyway lock table prevents parallel runs |
| Blocked by lint | `DROP`, `TRUNCATE`, column type narrowing, `NOT NULL` without default on populated table (regex lint in CI, Assumption) |
| Pre-prod proof | Run on masked stg copy; record duration; if >10 M rows, estimate prod duration and require lock plan |
| Review | G13 checklist; CODEOWNERS on `db/migration` (owner); security-reviewer agent for money and auth tables |

Compatibility: app N and N−1 run together during a rolling or canary window, so every migration must be readable by N−1.

### 23.5 Mobile release (EAS, ADR-044)

| Channel | Used for | Rule |
|---|---|---|
| EAS Update `dev` / `stg` / `prod` | JS and asset changes | `runtimeVersion` policy `fingerprint` (native change forces new build); CODEOWNERS blocks OTA touching payment SDK call paths; rollout 10 % → 100 % (Assumption) |
| Native build (EAS Build) | Native deps, Expo SDK bump, payment SDK | Store review |
| iOS | TestFlight internal → App Store phased release (7 days) | Apple Developer account owner-blocked |
| Android | Internal → production staged rollout 5 % → 20 % → 50 % → 100 % | Assumption: new personal Play accounts need closed testing (12 testers × 14 days); verify |
| Version gate | `/v1/app-config` returns `minVersion`; below it, force-update screen | Kill switch for broken builds |

### 23.6 Feature flags (ADR-028)

| Stage | Action | Limit |
|---|---|---|
| Create | Key `area.feature` in PR; default off | Flag key lint |
| Dark launch | `rollout_pct = 0`, internal audience | — |
| Ramp | 1 % → 10 % → 50 % → 100 % over days | Each step logged in audit |
| Clean up | Remove code path | ≤60 days after 100 % |
| Kill switch | Permanent flags for payments, payouts, sms, ads, ai, search-vendor | DEVELOPER-only write for `critical` |

### 23.7 Rollback procedures

| Scenario | Action | Target time |
|---|---|---|
| API regression | CodeDeploy auto-rollback; manual: point service at previous task definition digest | ≤5 min |
| Feature regression | Flip flag to 0 (30 s cache, ADR-028) | ≤1 min |
| Bad expand migration | Disable new reads by flag; forward-fix migration | ≤60 min |
| Payment regression | Kill switch `payments.new_flow`; Toss webhook retry window ~3 d 19 h (brief) lets missed events replay | ≤5 min |
| Data corruption | PITR restore to new instance, compare, cut over or extract rows (`db-pitr-restore` runbook) | ≤4 h (ADR-040) |
| Web (console on Pages) | Roll back to previous Pages deployment | ≤2 min |
| Web (`apps/web` on Workers) | `wrangler rollback` to previous version (Assumption) | ≤2 min |
| Mobile JS (OTA) | Republish previous update in the channel | ≤30 min |
| Mobile native | Halt phased rollout; EAS hotfix build; expedited review (Assumption) | 1–3 days |

---

## 24. Monitoring Strategy

### 24.1 Observability stack (confirms ADR-027, adds specifics)

| Layer | Tool | Notes |
|---|---|---|
| Instrumentation | OTel Java agent (API, workers); OTel JS SDK (web, console); Sentry RN SDK (app) | Trace IDs propagate app → API → Toss/SOLAPI calls |
| Collector | ADOT collector sidecar on ECS | Exports to CloudWatch and X-Ray |
| Logs | CloudWatch Logs, JSON, `traceId`, hashed `userId`; retention prod 30 d, nonprod 7 d | Athena over S3 export when >50 GB/mo (Assumption) |
| Metrics | Micrometer → OTel → CloudWatch EMF | Custom metric series budget ≤150 at MVP (Assumption) |
| Traces | X-Ray, 10 % sampling plus 100 % of errors | Grafana Tempo later |
| Client errors | Sentry free tier (app, web, console) | PII scrubbed before send; see Challenge 4 for residency |
| Availability probe | Cloudflare health check (edge) plus scheduled Playwright synthetic flows every 15 min via GitHub Actions (public-repo runners, Assumption) | Read-only flows; test accounts only |
| Status page | Upptime on GitHub Pages at `status.<domain>` (Assumption: free) | See 24.6 |
| Business dashboards | `events` materialized views (ADR-003) | Read replica |

Alert routing: Slack/Discord webhook (secrets in GitHub; later Secrets Manager, ADR-027).

### 24.2 SLIs and SLOs (30-day window)

| Journey | SLI | SLO | Error budget |
|---|---|---|---|
| API availability | Non-5xx responses / total (429 excluded) | 99.9 % | 43.2 min |
| Checkout | p95 latency, `POST /v1/orders` + confirm | <800 ms | n/a (latency SLO) |
| Payment confirm | Error rate | <0.5 % | Budget = 0.5 % of attempts |
| Webhook processing | Received → processed | p99 <60 s for 99.5 % | n/a |
| Outbox | Event age at publish, p95 | <30 s | n/a |
| Search | p95 | <300 ms | n/a |
| Payout reconciliation | Payouts matched to Toss settlement within 24 h | 100 % (0 unexplained breaks) | `recon_break` = 0 |
| Mobile | Crash-free sessions | ≥99.5 % | n/a |
| OTP | SOLAPI accepted within 10 s | 99 % | n/a |
| Ad serving | p95 | <150 ms | n/a |

Burn-rate alerts (availability): 14.4× over 1 h and 6× over 6 h (multi-window, SRE pattern).

Error budget policy: >50 % of 30-day budget burned in 7 days → feature deploys frozen, fixes only. Budget exhausted → freeze all except security and payment fixes. Ledger imbalance or payout break → freeze payouts (kill switch), no budget needed.

### 24.3 Dashboards

| Dashboard | Panels |
|---|---|
| Service health | RPS, 5xx %, p50/p95/p99 per route, JVM heap and GC, Hikari pool use, ECS running tasks |
| Money | Payments by status, confirm error rate, webhook lag, ledger imbalance (must be 0), recon breaks, payouts queued |
| Queue | Outbox pending count and age, SQS depth, DLQ count |
| Edge | Cloudflare WAF blocks, rate-limit hits, bot score, origin 5xx |
| Security | Auth failures per IP, OTP attempts, admin logins, `critical` setting changes, audit writes, impossible-travel flags |
| Business | Sign-ups by locale and channel, GMV, orders, conversion, ad impressions |
| Mobile | Crash-free rate, OTA adoption per update, cold start p95 |

### 24.4 Alert tiers

| Tier | Example triggers | Route | Response target |
|---|---|---|---|
| P1 critical | API unavailable (5xx >5 % for 5 min); payment confirm error >5 %; ledger imbalance; DB unreachable; breach indicator | Discord/Slack push + SMS (Assumption: AWS SNS SMS, owner approves cost) | Ack ≤15 min; mitigate ≤60 min |
| P2 high | Fast burn (2 % of budget in 1 h); outbox age >5 min; payout failure; DLQ >0 for 15 min; backup job failed | Slack/Discord | Ack ≤4 h (business hours) |
| P3 low | Cert expiry <21 d; medium CVE; log volume spike; LatestRestorableTime lag >10 min | Auto-created GitHub issue, `prio:P3` | Next sprint |
| Info | Deploys, flag changes, OTA publishes | Channel feed | None |

Hygiene: every alarm links to a runbook; alarms without a runbook are deleted; monthly alarm review.

### 24.5 On-call and incident response (solo)

| Item | Rule |
|---|---|
| Incident commander | Founder (only human until hires) |
| Coverage | Before prod launch: best effort, business hours. After launch: P1 24/7 (Assumption: owner accepts; decision needed, see Open questions) |
| Severity | SEV1 payment, money, PII or security, or full outage; SEV2 major feature down or >10 % users; SEV3 degraded with workaround; SEV4 minor |
| Tracking | GitHub issue labelled `type:incident`, `sev:n`; timeline comments |

Response steps:
1. Detect (alarm or report) → declare issue.
2. Assess: scope, money at risk, PII at risk.
3. Mitigate: flag off, rollback (23.7), Cloudflare rate-limit or block rule, payout freeze.
4. Communicate: status page; in-app banner via flag; SMS to affected users only if needed.
5. Resolve and verify SLI recovery.
6. Postmortem within 5 business days; blameless; actions become issues.

Security and PII incidents additionally:
- Revoke sessions and rotate affected secrets (ADR-026).
- Preserve CloudTrail and audit logs; do not delete.
- PIPA art. 34: notify data subjects without delay; report to PIPC within the statutory window (Assumption: 72 h, verify decree text). Templates in Korean and English, kept in `docs/ops/` (future).

Payment incident: freeze payouts (kill switch), reconcile against Toss settlement (ADR-032), correct with compensating ledger entries only (no edits).

Runbooks (future, `docs/ops/runbooks/`): API down, DB failover, PITR restore, Toss outage, SOLAPI outage, Cloudflare bypass, secret rotation, payout freeze, ledger break, deploy rollback.

### 24.6 Status page

| Item | Decision |
|---|---|
| Tool | Upptime (GitHub Actions + GitHub Pages), Assumption: free and public repo |
| URL | `status.<domain>` (Cloudflare CNAME) |
| Components | Web, API, Checkout, Sign-in, SMS and OTP, Payouts, Ads |
| Incident posting | Manual from incident issue |
| Upgrade | Paid status vendor when customer count justifies (owner gate) |

---

## 25. Backup Strategy

### 25.1 Per data store

| Store | Content | Method | Frequency | Retention | Location | RPO | Restore RTO | Encryption | Restore test |
|---|---|---|---|---|---|---|---|---|---|
| RDS PostgreSQL prod | Orders, payments, ledger, audit | PITR + AWS Backup daily snapshot | Continuous WAL; daily snapshot | PITR 35 d; snapshots 35 d | ap-northeast-2 | 5 min | 4 h | KMS CMK | Quarterly |
| RDS PostgreSQL stg | Masked data | PITR | Continuous | 7 d | ap-northeast-2 | 5 min | 4 h | KMS CMK | Rebuild only |
| RDS dev | Fixtures | None (rebuild) | n/a | n/a | n/a | n/a | 1 h | KMS CMK | n/a |
| S3 media prod | Product images, creatives | Versioning + object lock (governance mode, 30 d) | Per write | Noncurrent 90 d (Assumption) | In-region | 0 | 1 h | SSE-KMS | Semi-annual sample |
| S3 Terraform state | State files | Versioning, native lockfile (ADR-022) | Per write | Noncurrent 90 d | In-region | 0 | 1 h | SSE-KMS | Annual |
| S3 log archive | CloudWatch exports, CloudTrail | Lifecycle to cheaper class after 90 d | Daily export | Access logs ≥1 yr (안전성 확보조치기준, Assumption: verify) | In-region | 24 h | 4 h | SSE-KMS | Annual |
| Secrets Manager | Runtime secrets (ADR-039) | Secret versions; owner keeps sealed offline copy (Assumption: in owner's password manager) | On change | Versions 30 d | In-region | Last change | 1 h | KMS | With rotation drill |
| ECR images | Deployed digests | Immutable tags, keep deployed + last 30 d | Per build | As stated | In-region | Rebuild from git | 30 min | KMS | n/a |
| Git repo (GitHub) | Code, IaC, docs | Weekly `git bundle` to encrypted S3 in mgmt account (Assumption) | Weekly | 12 weeks | In-region | 7 d | 1 h | SSE-KMS | Annual |
| Cloudflare config | DNS, WAF and rate-limit rules | Terraform `cloudflare` provider state and repo (ADR-022) | On change | Git history | n/a | 0 | 1 h | n/a | Annual |
| Valkey (when added) | Rate-limit counters, optional sessions | None; rebuild | n/a | n/a | In-region | n/a | 0 | n/a | n/a |
| SQS | In-flight messages | None; source of truth is outbox in PG | n/a | n/a | n/a | 0 (outbox) | n/a | n/a | n/a |
| OpenSearch (E08+) | Search index | Rebuild from PG; daily snapshot to S3 | Daily | 7 d | In-region | Rebuild ≤2 h (Assumption) | 2 h | KMS | Annual |
| Toss-held payment data | Payment records | Daily Toss settlement pull (ADR-032) as external reconciliation source | Daily | Per ledger | External | 24 h | Reconcile | Toss-managed | Monthly recon |

### 25.2 Mechanisms

| Mechanism | Setting |
|---|---|
| RDS PITR | On for prod and stg. Restore always creates a new instance; never in-place |
| AWS Backup plan | Daily 03:00 KST (Assumption: low traffic); vault `kovil-prod-vault`; 35 d; KMS CMK |
| Vault lock | Governance mode first; compliance mode after 30 days of clean runs (Assumption) |
| Cross-account copy | Copy prod vault to `kovil-mgmt` vault, same region (ADR-038 compliant); protects against prod-account compromise; storage cost owner approval |
| Key protection | CMK deletion window 30 d; keys disabled, never deleted |
| Access | Restore requires DEVELOPER role with MFA (ADR-010); break-glass per ADR-019 |
| Monitoring | Backup job failure → P2. `LatestRestorableTime` lag >10 min → P3 (scheduled check) |
| Deletion requests | Data deleted on request persists in backups until expiry (≤35 d). Disclosed in privacy policy (Assumption: acceptable with disclosure, legal review) |

### 25.3 Restore drills

| Drill | Frequency | Method | Pass criteria | Evidence |
|---|---|---|---|---|
| DB logical restore | Quarterly (ADR-040) | PITR to random timestamp in temp `db.t4g.medium`; destroy after | Row count and checksum match on `order`, `ledger_entry`, `payment`; ledger sums to zero; ≤4 h | Issue `type:dr-drill` with timings |
| Object restore | Semi-annual | Restore prior version of 100 random media objects | Checksums match | Same |
| Full env rebuild | Annual | New Terraform workspace, deploy digest, restore data | Smoke passes; ≤4 h | Same |
| Vault restore | Annual | AWS Backup restore to temp | Matches DB drill | Same |
| Secret rotation | Per runbook | Rotate Toss test key, redeploy | No downtime | Same |

---

## 26. Disaster Recovery Strategy

### 26.1 DR tier choice

| Tier | Description | RTO | RPO | Monthly extra (Assumption) | Status |
|---|---|---|---|---|---|
| DR-0 | Multi-AZ in ap-northeast-2 + backup restore (ADR-040) | 4 h (region loss: depends on backup copy) | 5 min (AZ and DB) | ~$0 beyond backup storage | Chosen for MVP |
| DR-1 | Pilot light in ap-northeast-1 (Tokyo): cross-region RDS replica, IaC, ECR replication | 1–2 h | ~5 min replica lag | +$60–120 | Blocked until 국외이전 disclosure (ADR-038) |
| DR-2 | Warm standby in two regions | 15–30 min | Seconds | +$300 or more | Rejected: cost, residency |
| DR-3 | Active-active | ~0 | ~0 | Multiple of prod | Rejected: solo team, residency |

Seoul has four AZs (Assumption: verify): AZ loss is covered by Multi-AZ at DR-0; region loss is the only case needing DR-1.

```mermaid
flowchart TD
  I[Incident] --> A{Scope}
  A -->|One AZ| AZ[Auto failover RDS and ECS]
  A -->|Data corruption| P[PITR restore to new instance]
  A -->|Seoul region down| R{DR-1 active?}
  R -->|Yes| T[Promote Tokyo replica, switch DNS, RTO 1-2 h]
  R -->|No| B[Restore from copy, RTO up to 4 h, RPO up to 24 h]
  A -->|Cloudflare down| C[Origin bypass runbook, owner approval]
```

### 26.2 Failure scenarios

| Scenario | Detection | Automated response | Manual step | RTO | RPO |
|---|---|---|---|---|---|
| AZ failure | ECS and RDS health | RDS Multi-AZ failover (Assumption: 1–2 min); ECS reschedules; ALB drops AZ | Verify | ~2 min | 0 |
| RDS instance failure | RDS event | Multi-AZ failover | Check replication | ~2 min | 0 |
| Logical corruption or bad delete | Money dashboard, customer report | None | PITR to T−1 min into new instance; compare; cut over or extract rows | ≤4 h | ≤5 min |
| Seoul region outage | Multi-service alarms | None | DR-1 runbook if active; otherwise restore from copy | 4 h target (with copy); 1–2 h (DR-1) | 5 min (DR-1); up to 24 h (copy) |
| Cloudflare outage | Cloudflare status, synthetic | None | Owner-approved DNS change to ALB with origin lock temporarily off; TTL ≤300 s (ADR-021) | ~30 min | 0 |
| Toss outage | Error rate, Toss status | Payment button hidden by kill switch; orders hold stock 15 min (ADR-031) | Notify users; reconcile on recovery | Duration of outage | 0 |
| SOLAPI outage | Delivery failure rate | Sign-up falls back to email OTP (ADR-009) | Notice | Duration | 0 |
| AWS account compromise | GuardDuty, billing, CloudTrail | SCP denies, key revoke | Root break-glass; rotate; forensics | Contain ≤1 h | 0 for data at rest |
| Mass S3 delete or encryption | Object-level alarms | Object lock and versions | Restore prior versions | ≤1 h | 0 |
| Secret leak | gitleaks, vendor notice | Revocation in vendor console | Rotate per ADR-026 | ≤1 h | n/a |

### 26.3 Runbooks

| Runbook (`docs/ops/`, future) | Covers | Verified by |
|---|---|---|
| `dr-activation-tokyo.md` | Promote replica, IaC apply, DNS switch, reverse sync | Game day G5 |
| `db-pitr-restore.md` | New instance, compare, cut over | Quarterly drill |
| `cloudflare-bypass.md` | Origin lock off, WAF gap risk, restore | Tabletop G4 |
| `az-failure.md` | Observe, verify failover | Game day G2 |
| `secret-rotation.md` | Per secret, zero-downtime order | Rotation drill |

Each runbook: prerequisites, exact commands, verification step, rollback of the recovery itself, time estimate, comms template.

### 26.4 Game days

| Game day | Timing | Scope | Injection | Pass criteria |
|---|---|---|---|---|
| G1 | Launch −2 wk | Backup | PITR restore drill (25.3) | ≤4 h; checksums match |
| G2 | L+1 mo | Stg | Stop 50 % ECS tasks; reboot RDS with failover | Errors <1 % after 2 min; no lost writes |
| G3 | L+3 mo | Stg | Stop worker 2 h, replay Toss webhooks | Zero double-captures; ledger balanced |
| G4 | L+6 mo | Stg plus tabletop | Cloudflare bypass dry run | Runbook executes in ≤30 min |
| G5 | L+12 mo | Tabletop, optional DR-1 | Seoul region loss scenario | Decision and RTO estimate documented |

Findings become GitHub issues (`type:dr-drill`, `prio:P1` for gaps).

### 26.5 Roles and contacts

| Role | Holder | Backup |
|---|---|---|
| Incident commander | Founder | None (solo); pre-authorize contractor on-call after hire (Assumption) |
| AWS support | Plan tier owner decision (Business plan has a monthly minimum, Assumption) | AWS Partner later |
| Cloudflare support | Pro plan email | Community |
| Toss, SOLAPI, juso | Vendor support channels | Vendor status pages |

---

## Challenges to ADRs

- **Challenge to ADR-038 and ADR-040:** Brief asks for region failover. ADR-038 defers cross-region DR until a 국외이전 disclosure exists, so region-loss RPO is up to 24 h (daily copy) and RTO 4 h only with a copy. Proposed amendment: disclose and enable an encrypted Tokyo backup copy before first live payment. Owner decision.
- **Challenge to ADR-025 (`web-deploy.yml` to Cloudflare Pages):** ADR-007 uses OpenNext on Workers for `apps/web`, which deploys via `wrangler deploy`, not Pages. Pages is correct for `apps/console` only. Amend the workflow split.
- **Challenge to ADR-027 (PagerDuty not used):** Solo P1 24/7 needs a phone path that reaches the owner. Proposed: SNS SMS as P1 fallback (paid per message, owner approval).
- **Challenge to ADR-040 (single-region RPO 5 min):** Holds only for AZ and DB failure. Document this in the privacy and DR runbooks.

## Open questions (owner decisions)

| # | Question | Blocks |
|---|---|---|
| 1 | 24/7 P1 coverage after launch, or business-hours SLA with a public notice? | 24.5 |
| 2 | Approve SNS SMS and AWS Business Support costs? | 24.4, 26.5 |
| 3 | Confirm Sentry data location and 국외이전 register entry (ADR-038) | 24.1 |
| 4 | Confirm CodeDeploy canary config name and cost, and public-repo runner minutes | 23.3, 22.1 |
| 5 | Cross-account backup copy to `kovil-mgmt`: approve storage cost | 25.2 |
| 6 | Verify PIPA breach notice window and 접속기록 retention period with counsel | 24.5, 25.1 |
