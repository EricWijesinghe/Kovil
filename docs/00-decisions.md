# KOVIL 00 · Decision Spine (binding)

Status: Accepted (draft v1, rev.1 applied 2026-12-07) · Date: 2026-12-07 · Owner: founder (solo) · Scope: every other KOVIL doc must follow this file. Change = new ADR that supersedes the old one.
Sources: research briefs (market, tech, as of 2026-12-07); prior art read-only: `G:/kv-merge/docs/PLAN.md`, `DEPLOY.md`, `SECURITY.md`, `FEATURES.md` (headings), `db/migration` V1–V6, `infra/prod`.
Style: `Assumption:` = unverified, must be re-checked before the dependent ADR is implemented.

## Decisions at a glance

| Row (index only; ADR ID = heading number, rev.1) | Area | Decision | Rejected alternatives | Why |
|---|---|---|---|---|
| 1 | Architecture style | Modular monolith, one deployable API, Spring Modulith boundaries, extract a service only on measured need | Microservices day 1; serverless-functions-per-domain | Solo founder; ops cost; in-process transactions for order/payment/stock |
| 2 | Backend | Java 21 LTS, Spring Boot 4.2.x (4.1.x fallback), Spring Modulith 2.2.x, Gradle Kotlin DSL | Boot 4.0 (OSS EOL 2026-12-31); Boot 3.5 (OSS ended 2026-06-30); Kotlin/Node backend; Quarkus | Supported line; prior art on Java; Assumption: Boot 4.2 supports Java 21 (verify spring.io) |
| 3 | Data access | JdbcClient + Flyway, no JPA/Hibernate | JPA/Hibernate; jOOQ (licence cost not needed); MyBatis | Explicit SQL, predictable locking for stock/payments; prior art decision kept |
| 4 | OLTP DB | PostgreSQL 17 on RDS (dev/stg single-AZ, prod Multi-AZ); Aurora PostgreSQL when read replicas or <30 s failover needed | DynamoDB; MySQL; CockroachDB; Aurora on day 1 | Relational commerce + ledger; cheapest correct start; prior art. Assumption: PG 18 evaluated at upgrade window |
| 5 | Search | PostgreSQL FTS + `pg_trgm` + `pgvector` in MVP. OpenSearch managed domain (smallest node) at E08 search epic. OpenSearch Serverless rejected for MVP | Algolia/Elastic Cloud from day 1; OpenSearch Serverless (min OCU cost) | Zero extra bill until catalog >~100k live SKUs. Assumption: threshold to validate with load test |
| 6 | Cache / rate-limit store | Caffeine in local/dev/stg; ElastiCache Valkey (cache.t4g.micro) in prod from launch (2+ tasks, rev.1) | Redis (licence change); DB-only limits from day 1 | Valkey is BSD-licensed; Valkey Seoul availability UNVERIFIED, re-check |
| 7 | Async / events | Transactional outbox in Postgres (Spring Modulith event publication registry) → SQS standard queues per consumer group, DLQ per queue. EventBridge when fan-out >3 consumers | Kafka / MSK Serverless (MSK Serverless is GA in Seoul but costs floor fee); RabbitMQ; Kinesis | Outbox gives exactly-once-ish side effects with the DB tx; SQS is zero-idle-cost |
| 8 | Analytics | Phase 1: `events` table (partitioned by month) + materialized views on a read replica. Phase 2: events → S3 (Parquet) → Athena. Redshift/Snowflake rejected | Redshift Serverless day 1; BigQuery (cross-border residency issue) | Data stays in ap-northeast-2; pay per query |
| 9 | Object storage | S3 `kovil-media-{env}` (ap-northeast-2), presigned PUT, server re-encode + EXIF strip; served through Cloudflare cache | Public bucket; Cloudflare R2 (data-residency + egress reasons, Korean PIPA cross-border review) | Residency; prior art |
| 10 | API style | REST+JSON, `/v1`, OpenAPI 3.1 contract-first (spec in repo, generated TS client in `packages/api`), RFC 9457 Problem Details, cursor pagination, `Idempotency-Key` on POST money/order routes. Webhooks inbound only from Toss/Solapi | GraphQL (cache/complexity cost, no gain for solo); gRPC (browser cost); tRPC (locks TS backend) | Mobile + web + partner integrations need stable public contract |
| 11 | Customer + seller app | ONE Expo SDK 58 app (Expo Router, `apps/customer`). Seller area = route group `(seller)` gated by server role `SELLER`; code split so non-sellers never download it. Seller is a capability on a CUSTOMER account, not a second login | Separate seller app (prior art; now merged); seller web only | Matches owner requirement; one store listing; prior decision superseded |
| 12 | Admin/staff/developer console | ONE web SPA: Vite + React 19 + TanStack Router/Query + Tailwind, deployed on Cloudflare Pages at `console.<domain>`, installable as PWA (owner's Android = PWA install). Role-gated routes | Expo for console (poor for dense tables); Next.js SSR for console (no SEO need); separate admin/ops apps (prior art: 3 apps) | Data-dense tables; no SEO; cheapest hosting; one codebase |
| 13 | Public website | Next.js (App Router) on Cloudflare (OpenNext/Workers), SSR + ISR for product/category pages, static for blog/landing/campaigns; `sitemap.xml`, JSON-LD, hreflang only for locales with published content (rev.1). Assumption: OpenNext on Workers handles ISR; fallback = Pages static + on-demand revalidation | Astro (split stack later); CSR SPA (fails SEO); WordPress | SEO-critical; one React stack shared with `packages/ui` where possible |
| 14 | Monorepo | pnpm workspaces + Turborepo (JS); Gradle multi-project (Java) under `backend/`; Dependabot for all ecosystems. Replaces prior npm workspaces | Nx (heavier); Bazel (overkill); two repos | Remote cache + affected builds; prior art migrated |
| 15 | Auth – customers | Email+password or passkey (WebAuthn) primary; phone OTP (SOLAPI) for KR numbers; email OTP for foreigners without KR phone; social login (Kakao, Naver, Google, Apple) via OIDC client in later epic. Tokens: ES256 access JWT 15 min (customers) / 5 min (STAFF and above, rev.1) + opaque rotating refresh (reuse ⇒ family revoke) | Session cookies only (mobile cost); HS256 shared secret (prior SECURITY.md; superseded: needs shared secret across services) | Foreigners without KR phone; JWKS allows future services to verify without secret |
| 16 | Auth – staff | Separate staff login, passkey or TOTP mandatory (MFA), IP allowlist optional per role, session 8 h idle 1 h | Shared with customer login | Admin blast radius |
| 17 | Identity verification | Tiered: L0 email; L1 phone OTP; L2 eKYC (passport/ARC via vendor, selected at E-epic) required for seller payout and >₩1M/mo sellers. Interim (rev.1, until eKYC contracted): payout at L1 capped ₩1M/mo per seller + manual document check. No RRN ever stored (PIPA art. 24-2). Foreign registration no. stored only if vendor requires and encrypted | Mandatory RRN/ARC for all customers (blocks foreigners); carrier PASS only (fails on passport-registered SIMs) | Brief: PASS unreachable without ARC; onboarding is the moat |
| 18 | RBAC | Roles: `DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER` (SELLER and CUSTOMER stackable: seller = CUSTOMER + SELLER grant). Permission strings `domain:action` (e.g. `product:review`) mapped per role in DB table `role_permission`; server-side `@PreAuthorize` + path rules. ADMIN cannot grant ADMIN/DEVELOPER, cannot edit own role, cannot write `critical` settings | Flat roles only; ABAC engine (OPA) day 1 (ops cost, overkill) | Keeps owner barred from critical changes (prior decision) |
| 19 | Critical changes | `system_settings.critical = true` writable only by DEVELOPER; each change is a `change_request` with 24 h cooldown and audit alert; second DEVELOPER account (offline break-glass) approves where present | Single-actor writes without cooldown; four-eyes by ADMIN | Solo founder: four-eyes impossible, see ADR-019 |
| 20 | AWS compute | ECS Fargate (ARM64/Graviton) for API and workers; one service per env, desired count 1 in dev/stg, 2+ in prod across 2 AZs. Scale by config (desired count, task CPU), not code | EKS (control-plane + ops cost); Lambda for Spring (cold start, JDBC pools); EC2 ASG (patching burden); App Runner (less control over sidecars) | Lowest ops burden for a solo team |
| 21 | Edge / WAF / DDoS | Keep Cloudflare: DNS, WAF managed rules, rate limiting rules, Bot Fight/Turnstile, Pages, cache. AWS Shield Standard (free) behind it on ALB; ALB only accepts Cloudflare IP ranges + origin header secret | CloudFront + WAF + Shield Advanced (Shield Advanced ~$3k/mo: rejected); AWS WAF only (cost per rule + request) | Prior decision kept; cheaper; Cloudflare already in use. Assumption: Cloudflare Pro plan suffices; Enterprise not needed |
| 22 | Infrastructure as code | Terraform (HashiCorp licence accepted; OpenTofu acceptable drop-in), modules per concern, S3 backend with native lockfile (`use_lockfile`), per-env tfvars. Cloudflare provider for edge | CDK; Pulumi; ClickOps | Prior art; Terraform tooling |
| 23 | AWS accounts | AWS Organizations: `kovil-mgmt` (billing only, no workloads), `kovil-nonprod` (dev, staging, UAT ephemeral), `kovil-prod`. Add `kovil-security` (CloudTrail org trail, GuardDuty, Security Hub) when prod has live payments; before that, mgmt holds org trail | Account per env from day 1 (cost + overhead); single account (blast radius) | Blast radius for prod; lean spend |
| 24 | Environments | local (docker compose: Postgres, MinIO, Valkey, Toss/SOLAPI mocks) · dev (shared, nightly scale-to-0) · staging (prod-shaped, smaller, masked data) · UAT (ephemeral RC env, Terraform workspace, destroyed after sign-off) · prod (Multi-AZ, PITR). Config-only differences (ADR-024) | Permanent UAT env (doubles cost) | Keeps idle cost near zero |
| 25 | CI/CD | GitHub Actions only; OIDC to AWS (no static keys); build once → immutable image digest → promote dev→stg→prod; GitHub Environments with required reviewer for `prod` and `infrastructure` (owner gate); Cloudflare Pages deploy from Actions; EAS Build/Submit for mobile; EAS Update channels per env | Jenkins; CircleCI; deploy-from-laptop | Prior art; owner gate on every billable apply |
| 26 | Supply chain | Pinned action SHAs, Dependabot, CodeQL (java, js/ts, actions), gitleaks, Trivy on image, dependency-review, SBOM (CycloneDX) on release, Cosign image signing | Manual review only | Security from day 1 |
| 27 | Observability | OpenTelemetry (Java agent + JS SDK) → ADOT collector → CloudWatch Logs/Metrics + X-Ray in MVP; Grafana Cloud free tier when traces exceed CloudWatch budget; Sentry (free tier) for app/web crashes; structured JSON logs with `traceId`, `userId` hashed, PII scrubbed; PagerDuty not used, alerts to Slack/Discord (later) | Datadog (cost floor); self-hosted ELK (ops) | Cheapest adequate; OTel keeps exit door open |
| 28 | Feature flags | OpenFeature SDK in code; provider = DB table `feature_flag` (cached 30 s) + kill switches in `system_settings`. GrowthBook self-hosted (on ECS, later) for A/B | LaunchDarkly (cost); env-var flags only | Ops-cheap; A/B needed for marketing |
| 29 | i18n | Keys in `packages/i18n` (ICU MessageFormat), canonical `ko` + `en`, 21 locales (prior list), RTL `ar`, `ur` via logical CSS properties; user-generated content stored as jsonb `{locale: text}` with machine-translation fallback; server formats KRW and dates per locale | Per-locale branch files; runtime-only translation | Matches owner 21-language requirement |
| 30 | Design system | "Kovil Glass" tokens in `packages/ui/tokens.json` → Style Dictionary → CSS vars (web) + RN theme. Glass primitives: GlassCard, GlassSheet, GlassTile (curved ad tile), Price, Button, Chip. Native glass: `expo-glass-effect` (iOS) → `expo-blur` (Android) → CSS `backdrop-filter` (web). Reduce-motion and reduce-transparency honored; WCAG AA contrast ≥4.5:1 text on glass | Figma-only tokens (drift); third-party UI kit (no liquid-glass fidelity) | Owner quality bar; single source of tokens |
| 31 | Payments | Toss Payments. Flow: server creates order + `payment_intent` (amount, orderId, idempotency key) → client Toss SDK → server confirm with amount check vs DB → webhook (`tosspayments-webhook-signature` verify) → always re-fetch payment by orderId before state change (Toss trust model). Card billing = domestic cards only (Toss billing); foreign cards via standard card payment | Own card processing (PCI scope); PortOne (unchecked, Assumption: not needed) | Official Toss guidance; PCI SAQ-A scope |
| 32 | Settlement / payouts | Marketplace model: KOVIL = 통신판매중개업자 (intermediary). Money: buyer → Toss (sub-merchant ledger) → on 구매확정 (or D+N after delivery) → seller payout via Toss 지급대행 API (KRW; individual sellers capped <10M KRW/week until PARTIALLY_APPROVED). Internal double-entry `ledger_entry` table = source of truth; Toss settlement lookup reconciles daily (~09:00 D+1). Payout batches ≤100 req; scheduled payouts business days only. Take-rate and fee in `fee_policy` versioned rows | Pay sellers manually; Stripe Connect (not available for KR seller base) | Matches fee positioning (≤5–6% all-in, Assumption); irreversible payouts gated by approval thresholds |
| 33 | Tax / receipts | 현금영수증 and 세금계산서 issued via PG/platform (agency model) — tax adviser sign-off before settlement launch (blocker, see ADR-032). Seller 통신판매업 번호 and 사업자등록번호 displayed pre-checkout (E-commerce Act art. 20, effective 2026-07-21) | Self-issue receipts | Legal blocker, not a tech choice |
| 34 | Notifications | `notify` module: consent registry (광고성 정보 수신 동의 separate from service notices) → outbox → SQS → workers per channel: SMS/알림톡 (SOLAPI), email (SES), push (Expo Push → FCM/APNs), in-app inbox. Ad-type messages blocked 21:00–08:00 unless consented (정보통신망법 night-send limit; Assumption: current window to verify). Templates versioned, per-locale | Direct provider calls from controllers; single channel | Compliance + retries + audit |
| 35 | Marketing HTML sandbox | Marketing HTML/CSS stored as template artifacts, validated server-side (allowlist sanitizer, no `<script>`, no inline event handlers, no `url()` to non-KOVIL hosts, size cap 200 KB). Served from `ads-usercontent.<domain>` (separate registrable domain, no cookies) in `<iframe sandbox="allow-popups allow-popups-to-escape-sandbox">` with CSP `default-src 'none'; img-src https://media.<domain>; style-src 'unsafe-inline'; frame-ancestors https://<domain>` (rev.1). Tracking only via postMessage allowlist + pixel endpoint | Raw HTML injection on main site; Shadow DOM (not a security boundary); scripts allowed | Partner banners (HireVisa, eSIM) cannot touch session or DOM |
| 36 | Ad platform | `ads` module: placements (home banner, category banner, search banner, seller promotion, sponsored product/category, campaign landing), campaigns with budget/schedule, seller-controlled bids and caps (Ably gives no control; Zigzag no cap), impression/click events, A/B via feature flags. Conversion: server-side first-party events + UTM; click ids in `events` | Auto-optimized black box (Ably model) | Brief wedge: seller control |
| 37 | AI platform | `ai` module behind `AiProvider` port. Phase 1 (no personal data sent overseas): embeddings via in-region pgvector + Amazon Titan Text Embeddings v2 in Seoul (Assumption: available in ap-northeast-2, verify). LLM features (support, seller assistant, categorization) behind PII redaction; Claude via Bedrock **Global** cross-region only until in-region Anthropic model confirmed, and only after 국외이전 disclosure and contract clause (PIPA art. 28-8). Per-env token budget cap | Sending raw customer data to Global endpoints without disclosure; self-hosted GPU day 1 (cost) | Bedrock Seoul = Global-only per brief; residency ≠ Global routing |
| 38 | Data residency | All personal data in ap-northeast-2. No cross-border copies (backups, analytics, AI, logs) without an ADR amendment + disclosure. Cross-region DR deferred | DR in Tokyo day 1 (triggers PIPA art. 28-8 transfer rules) | PIPA art. 28-8 effective 2026-09-11; remote access = transfer |
| 39 | Data protection | RDS + S3 encrypted with KMS CMK per env. App-level envelope encryption for PII (phone, email, address, bank account) via KMS data keys, AES-256-GCM; blind-index HMAC for lookup. Passwords Argon2id. Secrets in AWS Secrets Manager (read at startup, validated; app refuses to start if missing) | Column-level only at DB; secrets in env files | Breach exposure (Coupang breach benchmark) |
| 40 | Backups / DR | RDS PITR 35 days prod, 7 days stg; AWS Backup daily snapshots, 35-day vault; S3 versioning + object lock on media bucket prod. Quarterly restore drill (documented in ops runbook). Targets: RPO 5 min, RTO 4 h (single-region, Multi-AZ) | Cross-region backup day 1 (transfer issue, cost) | Cost-bounded; meets MVP needs |
| 41 | Abuse / ATO / fraud | Rate limits at Cloudflare (edge) + app (per IP, per account, per phone, per endpoint; Bucket4j on Caffeine → Valkey). OTP: 5 attempts, 5 min TTL, HMAC-hashed. Device/IP risk score on login and payout. Audit log append-only (DB trigger). Fraud rules table, no ML until data exists | ML fraud day 1 | Brief: ATO prevention from day 1 |
| 42 | Mobile native modules | Expo Modules API (Swift/Kotlin); Java native modules only where Android Java is required (e.g. eKYC SDK) | Bare RN without Expo | Keeps Expo SDK upgrades cheap |
| 43 | Push / deep links | Expo Push + Universal/App Links on `kovil.<domain>` (apple-app-site-association, assetlinks.json) | Firebase Dynamic Links (sunset) | Standards |
| 44 | Store & release | EAS Build/Submit; OTA via EAS Update for JS-only changes; payment-SDK call-path changes need a native release | Manual store uploads | Owner has no Apple/Google accounts yet (blocked) |
| 45 | Cost discipline | No billable resource without owner approval (GitHub `infrastructure` env gate). Budgets + AWS Budgets alarms per account (50/80/100%). Target idle monthly spend ≤ $150 nonprod, ≤ $500 prod at launch incl. Valkey (rev.1), hard alarm $550 (Assumption, see ADR-045) | Auto-provisioned envs per PR | Owner constraint |

---

## ADRs

### ADR-001 · Modular monolith
**Context.** Solo founder. Scale target: thousands of sellers, millions of customers and products, tens of millions of users long-term. Order, payment and stock changes must be transactional.
**Decision.** One Spring Boot deployable. Packages = Spring Modulith modules: `auth`, `user`, `seller`, `catalog`, `search`, `cart`, `order`, `payment`, `settlement`, `address`, `review`, `promo`, `ads`, `notify`, `content`, `ai`, `audit`, `admin`, `system`, `integration.toss`, `integration.solapi`, `integration.juso`. Modules talk through public `api` packages and domain events only; `ArchUnit` + Modulith `verify()` test fails the build on cross-module internals access.
**Consequences.** Single DB, single deploy, transactional outbox works. Extraction candidates (search, ads, notify) when load test or team size proves need; the module boundary is the extraction seam. Cost: one scaling unit until extraction.
**Rejected.** Microservices (ops + distributed tx cost), serverless per domain (cold start, JDBC pooling).

### ADR-002 · Backend stack
**Context.** Prior art: Java 21 + Boot 4 + Flyway + JdbcClient. Brief: Boot 4.0 OSS EOL 2026-12-31; 3.5 ended 2026-06-30 (per research brief).
**Decision.** Java 21 LTS; Spring Boot 4.2.x; Spring Modulith 2.2.x; Spring Security (bundled with Boot 4.2; Assumption: version per BOM); Flyway; JdbcClient; Jakarta Validation; springdoc-openapi used only as drift check against contract-first `openapi.yaml` (rev.1; ADR-004 wins); Testcontainers for PostgreSQL; ArchUnit; JaCoCo ≥80% on `order`, `payment`, `settlement`, `auth` (Assumption: 80% line coverage per rules/00-core).
**Consequences.** Java 25 LTS upgrade evaluated after Boot 4.2 baseline confirmed. Assumption: Boot 4.2 supports Java 21 (verify).
**Rejected.** Boot 4.0 (EOL in 3 weeks), Boot 3.5 (EOL), Kotlin backend (team skill, prior art).

### ADR-003 · Persistence
**Context.** Money, stock, ledger, audit = relational with constraints.
**Decision.** PostgreSQL 17 on RDS. Migrations = Flyway `V{n}__{snake}.sql`, forward-only, expand/contract for breaking changes. Stock decrement via `UPDATE ... WHERE qty >= n RETURNING`. Ledger = append-only `ledger_entry` (debit/credit, sums to zero per `journal_id`, enforced by deferred constraint trigger). Audit = append-only trigger (prior art).
**Stores table (summary):**

| Store | MVP | Trigger to add |
|---|---|---|
| OLTP | RDS PG 17 | Aurora when read replica latency or failover <30 s needed |
| Search | PG FTS + pg_trgm + pgvector | OpenSearch when catalog >100k live SKUs or p95 search >300 ms (Assumption) |
| Cache | Caffeine in-process (local/dev/stg) | Valkey in prod from launch (2+ tasks, rev.1) |
| Queue | outbox table + SQS | EventBridge when >3 consumers per event |
| Analytics | `events` partitioned table + MVs; raw impressions to S3 from launch (rev.1) | S3 + Athena when events >100M rows (Assumption) |
| Object | S3 + Cloudflare cache | none planned |

**Consequences.** Everything in one engine for MVP = minimal ops. Partition `events` and `audit_log` by month from V1 (rev.1). `ledger_entry` is NOT partitioned (FK + balance trigger, rev.1). Raw impression/click events go to S3 (JSON.gz, Parquet later) from launch (rev.1).
**Rejected.** DynamoDB (ad-hoc reporting and ledger constraints), MySQL, CockroachDB.

### ADR-004 · API style
**Decision.** `/v1/...`; resources plural nouns; `GET/POST/PATCH/DELETE`; `Idempotency-Key` header on POST for orders, payments, payouts, refunds (stored ≥15 days, rev.1: matches Toss key life); cursor pagination `?cursor=&limit=` (max 100); errors = RFC 9457 `application/problem+json` with stable `code`, never stack traces (prior art); locale via `Accept-Language` and `?lang=` override; money as integer KRW (`amount_krw` BIGINT, no floats; ADR-029 for display).
**Webhooks.** Toss: verify signature, respond 200 within 10 s, dedupe by `transmissionId` if present (Assumption: header name unverified; fallback: `paymentKey+status+timestamp`), then re-fetch.
**Consequences.** Contract diff in CI (`oasdiff`) blocks breaking changes to `/v1`.

### ADR-005 · Customer + seller app (merged)
**Context.** Prior art had `apps/customer` + `apps/seller` + `apps/ops`. Owner: ONE customer app; seller features unlocked by role; customers never see seller features.
**Decision.** `apps/customer` = Expo SDK 58, Expo Router, New Architecture (mandatory from SDK 55). Route groups: `(shop)` public+customer, `(seller)` requires `SELLER` (server-verified via `/v1/me`), `(staff)` removed (moved to console). Seller bundle code lives in `(seller)` and is lazily imported; a customer session never requests its chunks. Server enforces every seller endpoint; client hiding is UX only.
**Prior decision superseded.** Separate seller app (PLAN.md §2). Reason: one listing, one codebase, role gating on server.
**Consequences.** App-store review of seller screens happens in the customer binary (acceptable). Seller onboarding is a CUSTOMER flow with `SELLER` grant request.

### ADR-006 · Admin / staff / developer console
**Decision.** `apps/console` = Vite + React 19 + TanStack Router (typed, route-level role guards) + TanStack Query + Tailwind + shared `packages/ui` tokens (web build). Hosted on Cloudflare Pages `console.<domain>`, PWA installable. Routes gated by permission strings from `/v1/me/permissions`. DEVELOPER-only routes: system settings, feature flags, role grants, audit viewer, job runner. Owner (ADMIN) sees dashboards, seller verification, payouts approval, refunds over limit.
**Rejected.** Expo for console (tables, keyboard UX); three apps (prior art); Next.js SSR (no SEO need, extra runtime).
**Consequences.** Owner's "admin Android app" = PWA install, not a store app. Assumption: acceptable to owner; re-check if push is needed (use Expo Push via console PWA push is limited on iOS).

### ADR-007 · Public website
**Decision.** `apps/web` = Next.js App Router, deployed to Cloudflare (OpenNext). Rendering: product/category = ISR (revalidate 300 s + on-demand purge from outbox event `ProductChanged`); blog/news/landing/campaign = static; `robots.txt`, `sitemap.xml` generated nightly from DB; JSON-LD `Product`, `Offer`, `BreadcrumbList`; hreflang only for locales with published content (rev.1; sitemap sharded per locale); canonical per locale path `/{locale}/...`. Campaign landing pages with marketing HTML: rendered via ADR-035 sandbox or as structured blocks (preferred).
**Consequences.** Assumption: OpenNext Workers ISR support sufficient; fallback = Pages static export + revalidate API route.
**Rejected.** Astro (2 stacks), CSR SPA (SEO fails), WordPress (second ops surface).

### ADR-008 · Monorepo
**Decision.** Layout:
```
backend/            Gradle multi-project; modules per ADR-001
apps/customer/      Expo (iOS/Android/web/PWA)
apps/console/       Vite SPA
apps/web/           Next.js public site
packages/ui/        tokens, glass primitives
packages/i18n/      locale JSON, ICU helpers, formatters
packages/api/       generated client from openapi.yaml
packages/config/    eslint, tsconfig, prettier presets
infra/terraform/    modules/, envs/{dev,stg,uat,prod}
docs/               this spine + others
.github/            workflows, CODEOWNERS, issue forms
```
pnpm workspaces + Turborepo remote cache (Vercel-hosted cache is a third-party service: use local cache + GitHub Actions cache at MVP; Assumption). Conventional commits per rules/00-core.md.
**Rejected.** Nx (heavier), two repos.

### ADR-009 · Auth — customers
**Decision.**
| Factor | Choice |
|---|---|
| Primary | Email + password (Argon2id, min 10 chars, breached-password check via k-anonymity HIBP API, Assumption: free) or passkey |
| KR phone | SOLAPI OTP (6 digits, 5 min, 5 attempts, HMAC-hashed) |
| Foreigner without KR phone | Email OTP (SES) |
| Social (later epic E24) | OIDC: Kakao, Naver (OAuth2), Google, Apple (Sign in with Apple required when others offered on iOS) |
| Tokens | ES256 access JWT 15 min (`kid` rotates; JWKS at `/.well-known/jwks.json`), opaque refresh 30 d rotating, reuse ⇒ revoke family; mobile refresh in SecureStore; web refresh in HttpOnly SameSite=Strict cookie on `api.<domain>` |
| Bot control | Turnstile on signup, OTP send, login after 3 failures |
**Rejected.** HS256 (prior SECURITY.md): needs shared secret when console and web also verify tokens. Note: prior PLAN.md already said ES256; SECURITY.md said HS256 — conflict resolved here in favour of ES256.

### ADR-010 · Auth — staff and developer
**Decision.** Separate login page on console; passkey first, TOTP fallback; staff access JWT TTL 5 min (rev.1) with permission cache TTL ≤30 s so role revocation takes effect quickly; MFA mandatory for STAFF and above; sessions 8 h absolute / 1 h idle; step-up re-auth (passkey) for refunds over limit, payout approval, any `critical` setting. Admin account created only by DEVELOPER.

### ADR-011 · Identity and foreigners
**Context.** Brief: PASS/carrier verification fails for prepaid passport-registered SIMs; name mismatch rules; Hangul-only fields reported. Brief: passport verify in Naver Map is UNVERIFIED.
**Decision.** Tiers per at-a-glance row 17. Name fields: `family_name`, `given_name` as Latin + optional Hangul; no length cap below 100 chars (Assumption: anecdotal 6-char cap issue); names stored as entered, matched by normalized comparison only for payout KYC. Addresses via juso for KR, free-text + country for foreigners outside KR.
**Consequences.** L2 eKYC vendor choice = separate ADR at E-epic; blocked on owner (contract = paid).
**Rev (2026-12-08, customer web).** Customer Expo web uses `output: "static"` (one HTML per route, route-split chunks). Hosting is unchanged: static files. Seller routes stay lazy-loaded shells (`src/seller/lazyScreen.tsx`); the bundle gate asserts no seller literal is in the script tags of any non-seller page. SSR-unsafe browser APIs (document, Toss SDK) run only in effects or handlers.

### ADR-012 · RBAC and role hierarchy
**Decision.** Role hierarchy `DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER` (prior art). Multi-role: `SELLER` is a grant on a `CUSTOMER` user. STAFF/ADMIN/DEVELOPER are separate accounts (email-domain not enforced). Permission table: `role_permission(role, permission)`; examples: `product:review` (STAFF), `payout:approve` (ADMIN ≤ ₩5M, Assumption threshold), `setting:critical:write` (DEVELOPER only), `role:grant:admin` (DEVELOPER only), `audit:read` (ADMIN read, DEVELOPER full).
**Rules.** Nobody edits own role. ADMIN cannot grant ADMIN/DEVELOPER. Every privileged write → `audit_log` (actor, action, target, before, after, ip, ua, requestId). Deny-by-default in Spring Security.
**Rev (2026-12-08, seller UI in web bundle).** Seller UI may ship in the shared customer web chunk; server-side authz is the boundary (seller APIs answer 403 to non-sellers). Code-splitting is tracked as a perf issue, and the home-route JS budget (`apps/customer/scripts/check-web-bundle-budget.mjs`) guards the cost.
**Rev 2 (2026-12-08, CTO decision, supersedes the rev above on placement).** Seller UI must NOT be in the eager customer web chunk. Seller-only modules load via dynamic import only (`lazyScreen` routes; `OnboardingWizard` lazy-loads `PayoutAccountForm`). `check-web-bundle-budget.mjs` fails the build when an eager chunk contains the `sellerMoney.` marker (#170). Server-side authz remains the security boundary.

### ADR-019 · Critical changes and solo founder
**Context.** Owner is solo; four-eyes impossible with one human. Prior rule: ADMIN cannot change critical settings.
**Decision.** Critical settings writable only by DEVELOPER account. Each critical change creates `change_request` with 24 h cooldown (except rotation of compromised secret). Break-glass: second DEVELOPER account held offline (owner-controlled) can approve; alert on every change to Slack/Discord when added (later). Assumption: founder keeps two DEVELOPER accounts, one hardware-key-only.

### ADR-020 · AWS compute
**Decision.** ECS Fargate, ARM64, Java 21 JRE distroless image, read-only root FS, non-root. ALB (HTTPS, ACM), private subnets, NAT: single NAT gateway nonprod (Assumption: cost), one per AZ prod. Workers = separate ECS service from same image with `SPRING_PROFILES_ACTIVE` role flag (`worker` runs outbox relay, SQS consumers, schedulers). Scale by Terraform variables (`desired_count`, `cpu`, `memory`), no code change.
**Rejected.** EKS, Lambda, App Runner, EC2.
**Cost.** Assumption: 1 task 0.5 vCPU / 1 GB ARM64 ≈ $20–25/mo in ap-northeast-2 (see ADR-045).

### ADR-021 · Edge and WAF
**Decision.** Cloudflare Pro: DNS, proxied records, WAF managed rules, rate-limit rules (login, OTP, checkout), Turnstile, Bot Fight Mode, cache for media and public pages, Pages hosting. ALB accepts only Cloudflare IP ranges (automated list) plus `X-Origin-Secret` header from Secrets Manager. AWS Shield Standard default.
**Rejected.** CloudFront + Shield Advanced (~$3k/mo floor), AWS WAF-only (per-rule and per-request cost at scale; can add later for ALB rules).
**Consequences.** Cloudflare is a supplier concentration risk; mitigation = DNS TTL ≤300 s and documented cutover runbook. Assumption: Cloudflare Pro cost acceptable (owner purchase gate).

### ADR-022 · IaC
**Decision.** Terraform ≥1.10 (S3 native locking), providers: aws, cloudflare, github (for env secrets/vars). Modules: `network`, `ecs-service`, `rds-postgres`, `s3-bucket`, `sqs-queue`, `edge-cloudflare`, `ci-oidc`, `budgets`. State: one bucket per account, key per env. `terraform plan` posted to PR; `apply` only via `infrastructure` GitHub environment with owner approval.

### ADR-023 · AWS accounts
Table:

| Account | Holds | Created when |
|---|---|---|
| kovil-mgmt | Organizations, billing, org CloudTrail (org trail to S3 in mgmt, Assumption) | Before first billable resource (owner gate) |
| kovil-nonprod | dev, stg, uat (ephemeral) | P3 start, first deploy (rev.1; roadmap P0–P2 are local-only) |
| kovil-prod | prod | before first real customer |
| kovil-security | GuardDuty admin, Security Hub, log archive | when prod has live payments |

SCP: deny region outside `ap-northeast-2` (+ `us-east-1` for ACM for CloudFront, if used; Assumption) and deny IAM user creation.

### ADR-024 · Environments
| Env | Account | Compute | DB | Data | Deploy | Idle cost target (Assumption) |
|---|---|---|---|---|---|---|
| local | none | compose | PG container | fixtures | `docker compose up` | $0 |
| dev | nonprod | 1 task | RDS t4g.micro single-AZ, stop nightly (RDS auto-stop 7 d max; schedule via Lambda or manual) | fixtures | every merge to `main` | ~$40 (rev.1: only with fck-nat + shared nonprod ALB; else ≤$70) |
| stg | nonprod | 1 task | RDS t4g.small single-AZ | masked prod-shape subset | release tag | ~$70 |
| uat | nonprod | 1 task | RDS small, created by workspace, destroyed after sign-off | staging copy | RC tag, owner sign-off | $0 when destroyed |
| prod | prod | 2+ tasks, 2 AZ | RDS Multi-AZ | live | release, owner approval | ~$400–500 (rev.1) |
Config differences only via `envs/{env}.tfvars` + SSM/Secrets keys. No env-specific code branches.
**Consequences.** Dev cost controlled by stop/start schedule; never Multi-AZ outside prod.

### ADR-025 · CI/CD
**Decision.** Workflows: `ci.yml` (PR: lint, unit, ArchUnit, Testcontainers integration, OpenAPI diff, CodeQL, gitleaks, dependency-review); `build.yml` (main: build image, Trivy, Cosign sign, push ECR, SBOM); `deploy-{env}.yml` (OIDC role per env, digest-pinned, smoke test `/actuator/health/readiness`, auto-rollback to previous digest on failed smoke); `web-deploy.yml` (apps/web: OpenNext `wrangler deploy` to Workers; `console` only: Cloudflare Pages, rev.1); `mobile-release.yml` (EAS). Protected `main`, required checks, squash merge. Branch naming `feat/`, `fix/`, `chore/`.
**Rejected.** Deploy from laptop; Jenkins.

### ADR-026 · Supply chain and secrets
Pinned Action SHAs (Dependabot updates them), CODEOWNERS for `payment/`, `settlement/`, `auth/`, `infra/`, `.github/`. gitleaks pre-commit + CI. No `.env` in repo; `.env.example` only. Secrets: GitHub secrets for CI only; runtime secrets in AWS Secrets Manager `kovil/{env}/...`. Rotation calendar in ops runbook.

### ADR-027 · Observability
| Signal | Tool (MVP) | Upgrade trigger |
|---|---|---|
| Logs | CloudWatch Logs, JSON, 30 d retention (prod), 7 d nonprod | Athena over S3 when >50 GB/mo (Assumption) |
| Metrics | CloudWatch + Micrometer → OTel | Grafana Cloud free tier |
| Traces | OTel → X-Ray (sampling 10 %, 100 % on errors) | Grafana Tempo |
| Client errors | Sentry free tier (app, web, console) | — |
| Uptime | Cloudflare health check + synthetic checks (free tier, Assumption) | — |
| Dashboards | CloudWatch; business KPIs from `events` MVs | — |
Alarm routing: Slack/Discord webhook (secret); P1 pages to owner via SNS SMS (rev.1, no PagerDuty; owner-gated cost). SLOs (initial): API availability 99.9 % monthly, checkout p95 <800 ms, payment confirm error rate <0.5 %.

### ADR-028 · Feature flags
OpenFeature SDK; provider reads `feature_flag` table (30 s cache). Flags: `key`, `enabled`, `rollout_pct`, `audience` (role/locale/segment), `critical` (DEVELOPER-only). Kill switches for payments, payouts, sms, ads, ai, search-vendor. Remove flags within 60 days of full rollout (lint rule via owner checklist).

### ADR-029 · i18n
| Item | Rule |
|---|---|
| Locales | en, ko (canonical), ne, bn, si, ru, uz, ur (RTL), hi, zh-Hans, vi, th, id, tl, km, my, mn, ja, kk, ky, ar (RTL) = 21 |
| Launch order | ko, en (fully translated), then per research (rev.1: other 19 scaffolded, en fallback; 9 translated by P7): zh-Hans, vi, th, uz, ru, ja, tl (Assumption from nationality mix) |
| Strings | `packages/i18n/{locale}.json`, keys dot-namespaced, ICU MessageFormat, missing key ⇒ fallback en then ko |
| UGC | jsonb `{locale: text}` + `source_locale`; machine translation via `ai` module; original always viewable |
| Money | KRW integer; approx home-currency via FX table (E26), label "approx." |
| RTL | logical CSS properties (`margin-inline-start`), `I18nManager.forceRTL` on RN, `dir` attr on web |
| Fonts | system font + Noto Sans family per script (Assumption: subset size budget per locale) |

### ADR-030 · Design system (Kovil Glass)
Tokens: deep aurora base (indigo `#1B1446` → teal `#0FB5AE`), saffron `#FFB547` for price/CTA (dark-indigo surfaces only, rev.1: ~1.8:1 on white glass), teal for success (prior art palette; Assumption: contrast validated per token pair). Glass: translucent 12–22 % white + 24–40 px blur + 1 px inner highlight. Motion: spring (damping 18, stiffness 180) via Reanimated 4 on native and CSS `linear()` on web. Fallback chain: `expo-glass-effect` (iOS) → `expo-blur` → solid tinted surface when reduce-transparency or low-RAM (<3 GB, Assumption). Perf budget: ≤2 blur layers on screen, 60 fps floor on mid Android (Galaxy A-series, Assumption target device).

**Rev.2 (2026-12-08): colour strategy.** Each colour has one job. Tokens: `packages/ui/tokens.json` (`color.action|urgency|savings|trust|brand|warning|surface.calm`, `color.light.*`), generated to CSS vars and the RN theme. Every text/background pair is declared in `packages/ui/test/contrast.test.mjs`; CI fails below WCAG 2.2 AA (4.5:1 text, 3:1 UI). Audience: budget-conscious shoppers in Korea (Koreans and foreign residents), fashion first.

| Role | Dark (default) | Light | Job | Why (psychology, Korea) |
|---|---|---|---|---|
| brand | fill `#8B70FF`, text `#B6A6FF` | `#5B3FD6` | identity, selection, focus | indigo-violet = trust and premium without the cold of pure blue |
| action | fill `#FFB547`, ink label | fill `#FFB547`, text `#9A5200` | primary CTA | warm amber = optimism and appetite to act; strongest click-through on dark glass |
| urgency | fill `#FF7A59`, ink label; text `#FF8A6E` | fill `#F25C3B`; text `#B8381C` | time deals, countdown, low stock | coral-orange reads as deal (red = sale and luck in Korea) but is not alarm red; max one per card |
| savings | fill `#3DDC97`, ink label; text `#5CE6A8` | fill `#0E7A4B`, white label | "you save", discounted price, price drop, free shipping | green = gain; the reward moment |
| trust | fill `#6CA8FF`, ink label; text `#8FBDFF` | fill `#1F5FBF`, white label | payment, seller verified, Toss, security | blue = calm, safe, banking convention |
| warning | `#FFD166` | text `#8A5A00` | delays, caution | never CTA amber; always icon + label |
| danger | fill `#FF5A6E`, ink label; text `#FF5A6E` | text `#C0152F` | form errors, failed actions | errors never use price colour; red-on-price reads as sale, so errors use icon + text away from prices |
| calm surface | solid `#1C1A40`, no aurora, 14 % white border | `#EEF1F4` | checkout, payment | low saturation and one accent (action) plus trust icon lowers payment anxiety |
| base | ink `#07061A`, night `#14103A`, solidGlass `#221B52` | `#FFFFFF`, paper `#F3F2F8` | backgrounds | reduce-transparency uses solidGlass / paper; roles unchanged |

Rules:
- Semantic use only: urgency for time or scarcity facts, savings for money-back facts, trust for payment or identity facts. No decorative use.
- Colour is never the only signal: pair with icon and label (action and warning are both amber; urgency and danger are both warm).
- Saffron stays off white (rev.1). Light-theme text uses the darkened `text` tokens.
- Category wayfinding reuses `gradient.tiles` (5 hues); not semantic, not contrast-gated as text.
- Checkout uses `Screen calm` (no aurora); one primary CTA; trust icon on the payment title.
- Shortcut: light-theme tokens are tested but no app renders light yet (apps are dark-only); web and console not migrated. Upgrade when light theme ships.

**Rev.3 (2026-12-08): light-first, Apple-level finish. Supersedes the dark-default base and the dark-only shortcut in rev.1 and rev.2.** Owner direction: the UI is white. Benchmark: apple.com, Apple Store app, iOS 26 light.

- Base: white `#FFFFFF` page, grouped `#F5F5F7` surfaces; text ink `#1D1D1F`, secondary `#515157`, tertiary `#6E6E73`. Tertiary moved from the brief's `#86868B` because it is 3.6:1 on white and fails AA 4.5:1 for text; the gate wins.
- Glass: frosted white at 70 / 78 / 86 % by material, 1 px hairline (`rgba(60,60,67,0.16)`), soft card shadow (`elevation.card`), light backdrop blur. Reduce Transparency falls back to opaque white.
- Roles re-tuned for white, all AA-gated: action = saffron fill with ink label, text links `#9A5200`; urgency fill `#C23E1A` with white label (`#D9481F` fails 4.5:1 with white), text `#B8381C`; savings fill and text `#0E7A4B`; trust `#1F5FBF`; brand `#5B3FD6` (identity, selection, focus only); danger fill `#C0152F` with white label; warning fill `#FFD166` with ink label.
- Saffron is a fill only, never text. Brand indigo is the focus rim (3:1).
- Motion: Apple-style springs. snappy (response ~0.35 s, ζ 0.9), smooth (~0.45 s, ζ 0.85), gentle (~0.5 s, ζ 0.9), bouncy (celebration only). Press sinks to 0.97 with an ink highlight. Sheets drag to dismiss past 35 % of height or on a flick. Lists stagger 40 ms per item, capped at 8. Tab switches cross-fade. Large titles collapse from 34 to 17 px over 44 px of scroll. Skeletons shimmer. Card to detail uses shared-element zoom (`cardToDetail`).
- Reduced motion: every spring, slide and stagger collapses to a fade or an instant change. Press keeps colour feedback only.
- Compatibility: exported names are unchanged (`color.*`, `SPRING`, `SPRING_PRESETS`, `Glass`, `GlassSheet`, `Press`, `Aurora` and so on). `color.night` stays dark because the console reduced-transparency panel still reads it.
- Dark mode is optional later. No dark token set ships in rev.3.
- **Rev.3 addendum (2026-12-08, lead decision): no gradients anywhere.** Hero, cards, product art, tiles, glass sheen, icon tiers, skeleton band and the Aurora backdrop are flat fills. The hero is white or `#F5F5F7` with product art on soft-shadowed white cards. The single accent is a flat saffron action fill with ink text on primary CTAs only. Secondary buttons are white glass with ink text. Brand indigo is for the logo and identity only. `gradient.cta` and `gradient.tiles` remain exported for compatibility but are no longer rendered.
- Shortcut: console `apps/console/src/index.css` is synced to the new values only because `check:tokens` gates the names it shares. Its dark body and trust/urgency text need a light console migration to reach AA on the dark body. Upgrade when the console moves to light.

**Rev.4 (2026-12-08): HireVisa-inspired colour and real liquid glass. Supersedes the saffron CTA, the flat-only Aurora and the "no gradients" rule in rev.3 for glass and motion.** Owner feedback: glass does not read as Apple-level glass or watery motion, and the palette is not attractive enough for foreign residents. Reference studied for mood only (airy sky-blue washes, vivid royal-blue brand, glossy blue illustrations, sunny yellow sparkle, navy text). No art, logo or exact copy.

| Role | Token | Value | Job |
|---|---|---|---|
| page | `color.light.bg` | `#FFFFFF` | white base |
| sky wash | `color.sky.wash`, `wash2`, `pill` | `#EEF6FF`, `#E6F3FF`, `#D6EBFF` | bands, selected tab wash (non-text) |
| primary action | `color.action.bg` | `#2563EB` fill, white label (5.2:1); text links `#1D4ED8` | main CTA (replaces saffron) |
| brand | `color.brand.bg` / `text` | `#1D4ED8` / `#1D4ED8` | identity, selection, focus, icons |
| trust | `color.trust.bg` / `text` | `#1E5BD8` | payment, verified seller |
| deals | `color.saffron` | `#F5A524` fill, ink label | deals and warm urgency accent only, never text |
| sparkle | `color.sparkle.bg` / `onBg` | `#FFC93C`, ink `#1B2B44` | highlights and badges |
| savings | `color.savings.*` | `#0E7A4B` | you save |
| urgency | `color.urgency.*` | `#C23E1A` coral-red | time or scarcity facts |
| ink | `color.text`, `textDim`, `textFaint` | `#1B2B44`, `#4A5A72`, `#5A6A82` | navy text, all AA on white and sky wash |
| aurora | `color.blob.sky`, `periwinkle`, `mint`, `sun` | `#7CC4FF`, `#9AA8FF`, `#6EE7C1`, `#FFE27A` | watery backdrop only |

Components:
- `AquaBackdrop` (= `Aurora`): four soft blobs drifting on 20-40 s loops (CSS keyframes on web, Reanimated on native, BlurView over them). `Screen` renders it by default; `calm` surfaces opt out. Reduce motion: static.
- `LiquidGlass` (used by `Glass` off iOS 26): web = `backdrop-filter: blur(px) saturate(180%)`, specular radial highlight, inner rim, slow sheen sweep, and a refraction layer `url(#kovil-liquid)` (SVG turbulence + displacement, baseFrequency animated by SMIL). Native = BlurView + top-left specular LinearGradient. iOS 26 keeps `GlassView`.
- Glass fill lowered to 42 / 54 / 70 % white (thin / regular / thick, `glassMaterial.ts`) so the aurora refracts through; was 70-86 % in rev.3.
- `Press`: jelly squash (snappy down, bouncy spring back), ripple from the touch point (`RIPPLE_MS` 480), ink highlight. Reduced motion: colour only.
- Motion math in `motion.ts` (`jellyScale`, `rippleRadius`, `rippleMaxRadius`, `liquidLevel`, `shimmerOffset`, `aquaDrift`, `aquaPeriodS`), unit tested.

Rules:
- Glass on plain white is invisible. Every glass surface needs coloured, softly moving content behind it (`AquaBackdrop` via `Screen`).
- Text on any surface passes WCAG 2.2 AA (`packages/ui/test/contrast.test.mjs`). Ink label on fills; white label only on blue, savings, urgency, trust, danger.
- Colour-literal guard covers `action`, `sparkle` and `saffron` roles, as well as savings, urgency and trust.
- Glass highlights and the aurora are the only gradients. Data, price and status colour stay flat.
- Shortcut: Liquid edge refraction is a Chrome/Chromium effect (`url()` in backdrop-filter). Safari shows the blur and specular layers only. Upgrade when Safari supports SVG backdrop filters.
- Shortcut: native aurora uses BlurView over four blobs. On low-end Android this is the most expensive surface; measure before adding more.
- Shortcut: liquid fill (`liquidLevel`) is math only, no component uses it yet.

**Rev.5 (2026-12-08): whitest white, colour in icons, maximum-transparency glass. Owner direction (binding); supersedes the rev.4 aurora and glass-fill values and the rev.4 rule that glass needs coloured content behind it.** Owner feedback: the page looked messy. Target: background pure white, colour lives in the icons, glass is highly transparent with crisp edges.

| Role | Token | Value (rev.5) | Job |
|---|---|---|---|
| page | `color.light.bg`, `color.aurora.*` | `#FFFFFF` | pure white, no coloured washes |
| caustic | `color.blob.*` | `#FBFDFF`, `#F7FAFF`, `#FCFEFF`, `#F4F8FD` | white-on-white shimmer only (decorative, never text) |
| glass frost | `glassMaterial.ts` `FILL` | 22 / 32 / 44 % white (thin / regular / thick) | veil only; edges carry the glass |
| glass tokens | `color.glass`, `color.glassStrong` | 40 %, 60 % white | solid-glass fallbacks stay AA (composited over white) |
| tint alpha | `glassMaterial.ts` `TINT_ALPHA` | 8 / 12 / 18 % | coloured glass stays transparent |
| tiles | `gradient.tile1..5` | royal blue, sky, saffron, mint, violet (vivid) | icon colour |
| icon jelly | `GlassIcon` `jelly` | tint at 85 % alpha, white spec, chromatic rim | colourful glossy glyph |
| icon tile | `GlassIcon` `tile` | tint fill, white glyph | colourful squircle (was pearl grey) |

Components:
- `AquaBackdrop`: white base; blobs now near-white. Drift kept (invisible on white, so it reads as ultra-subtle shimmer). Reduce motion: static.
- `LiquidGlass` (web): iridescent 1 px rim (white edge light, faint sky and violet fringe on lower and side edges), stronger specular.
- `GlassIcon`: `tile` and `jelly` take the brand tint; press ripple and squash unchanged.
- `LiquidTabBar`: spring damping 24 to 18 for a watery overshoot on the indicator.
- Reduce motion and Reduce Transparency fallbacks unchanged (opaque white, no drift, no ripple).

Rules:
- Colour lives in icons and rims. Page and text surfaces stay white or navy-ink only.
- Text contrast is unchanged: glass composites over white, so AA gates in `contrast.test.mjs` still hold.
- Gradient and colour-literal guards unchanged: no new literals in apps.
- Shortcut: coral icon tile not added (5 tile slots; adding one needs `rn-theme.mjs` and `GlassTile` update). Upgrade when a sixth category hue is needed.
- Shortcut: with a white page, glass is only visible through its rim and specular. Verify on device for legibility over busy product images before shipping.
- Shortcut: no DB or API change; no Flyway migration.

**Rev.6 (2026-12-08): Kovil Pink, black primary, flat grey. Owner final MVP design (binding); supersedes the blue palette and the rev.4/rev.5 aurora, colour-in-icons and glass-fill values.** Source: the client's final click prototype and design guide v1.3 (English copies in `docs/design/company/`).

| Role | Token | Value (rev.6) | Job |
|---|---|---|---|
| page | `color.light.bg` | `#FFFFFF` | white base, flat |
| grey surface | `color.surface.calm.bg`, `light.paper`, `sky.wash` | `#F4F4F5` | grouped blocks, chips, inputs |
| ink | `color.text` / `light.text` | `#111111` | all primary text and primary buttons |
| dim / faint | `color.textDim`, `textFaint` | `#555555`, `#6B6B6B` | secondary text; `#6B6B6B` replaces the prototype `#888` because `#888` is 3.5:1 on white and fails AA |
| primary action | `color.action.bg` | `#111111` fill, white label | black primary buttons |
| pay | `color.savings.bg` | `#D0185E` fill, white label; text `#C8145E` | pay CTA and discount/coupon, the only pink text |
| brand | `color.brand.bg` | `#FF3E8A` fill, ink label | Kovil Pink: selection, NEW, focus rim, logo (non-text, AA 3:1 UI) |
| tint | `color.sparkle.bg` / `saffron` / `warning.bg` | `#FFC9DD` | pink tint fill for NEW and selection wash, ink label |
| urgency | `color.urgency.bg` | `#C81E16` fill, white label; text `#B42318` | errors, scarcity facts |
| success | `color.success` | `#027A48` | confirmations |
| trust | `color.trust.bg` | `#111111` | verified seller, payment icons |

Rules:
- Pink is used only for discount, coupon, selection, NEW and pay, at most 10 % of any screen. No decorative pink.
- Black is the primary button colour. Pay is the single pink CTA.
- No emoji anywhere. Icons are 1.8 px line icons (original SVG paths), never colour-filled.
- Logo: wordmark `kovil` in Poppins ExtraBold, with `STYLE` in Montserrat Black letter-spaced beneath; inverse variant on black. Supplied as an original SVG component, not a raster.
- Motion stays Apple-smooth springs (rev.3 timings). Frosted glass only on chrome: header, tab bar, bottom sheets, sticky buy bar. Content cards are flat.
- Radii are small (6 px cards, 10 px inputs, 12 px CTA, 99 px pills). Shadows are almost none.
- Type: Pretendard body; dense real-data scale 12 / 14 / 16 / 17 / 20 / 24 / 28 (`tokens.json` `font.*`).
- The English UI is the default in every app (consumer, seller center, admin console). Korean is a selectable language, not the default. Languages offered by the switcher: English, Korean, Nepali, Hindi, Sinhala, Vietnamese, Chinese, Uzbek, Russian, Mongolian, Thai, Indonesian, Filipino, Burmese, Khmer, Bengali, Urdu, Kazakh, Kyrgyz, Japanese, Arabic.
- Contrast gate unchanged (`contrast.test.mjs`, WCAG 2.2 AA). The pink label and pay fill are darkened from `#FF3E8A`/`#E5226F` to pass 4.5:1 with white text.
- Shortcut: the prototype's `#FF3E8A` pink fill with white text is 3.0:1 and is not used for text or labels. Pay uses `#D0185E` instead. Upgrade never; the gate is binding.
- Shortcut: component port to `packages/ui` (product card, sheet, table, PC shell, icon set) is not complete in this slice; prototype screens are a reference until the follow-up slices land.
- Shortcut: `tokens.json` descriptions for rev.4/5 roles are stale; values are authoritative.

**Rev.7 (2026-12-09): always light, white surfaces. Owner rule (binding); supersedes any dark surface in rev.1-rev.6.** Dark mode is never shipped: the system dark setting is ignored everywhere.

- Apps: Expo `userInterfaceStyle: "light"`, splash and root background `#FFFFFF`, status bar `dark-content`, stack content `color.light.bg`. Splash shows the header-variant wordmark (pink `kovil`, black `STYLE`) on white.
- Web and console: `color-scheme: light`, `theme-color` and PWA `theme_color`/`background_color` `#FFFFFF`, no `prefers-color-scheme` rules. Web `viewport` export sets `colorScheme: "light"`.
- Email: always-light template (no `prefers-color-scheme` override), white page.
- Console sidebar: white (`--color-console-side`), hairline dividers `rgb(17 17 17 / 0.08)`, black text and icons, hover `rgb(17 17 17 / 0.05)`, active item the pink selection token `#FF3E8A` with ink label.
- Surfaces: customer hero without a photo is white with ink copy; category placeholder is grey `surface.calm`; web selected chip is pink. Photo heroes keep their scrim for legibility, and the admin chip stays red as a status badge.
- Unchanged: black primary buttons (`action.bg`), pink accents (rev.6 rules), icon-set glyphs, and the store app icon (`adaptiveIcon.backgroundColor` `#14103A`, console `public/icon.svg`), which is store artwork, not UI.
- Shortcut: `color.night` (`#111111`) and `surface.dark` stay as legacy token names; `color.night` only scrims photos and `surface.dark` is unused. Upgrade: rename or delete them in the next token migration.

### ADR-031 · Payments
Sequence (order `CREATED` → `PAID`):
1. `POST /v1/orders` (Idempotency-Key) → server computes totals, reserves stock (TTL 15 min), returns `orderId`, `amount`.
2. Client Toss SDK requestPayment with `orderId`, `amount`.
3. `POST /v1/payments/confirm` → server compares `amount` with DB; calls Toss confirm; writes `payment` + `ledger_entry` (`buyer_receivable` → `pg_clearing`, ADR-032 account names, rev.1) in one tx.
4. Webhook `PAYMENT_STATUS_CHANGED` → verify signature → GET payment by orderId → reconcile.
5. Timeout/failed: release stock, state `FAILED`.
Rules: amounts never trust client; webhook never trusted alone; `test_sk` vs `live` keys never mixed (Toss returns `INVALID_API_KEY`); keys in Secrets Manager; PCI scope SAQ-A (no card data touches server).
Retry facts (brief, verified): webhook retries up to 7 times at 1,4,16,…,4096 min; must 200 within 10 s.
Billing (subscriptions): domestic cards only (Toss billing); not in MVP (E15 later).

### ADR-032 · Settlement and payouts
- Ledger accounts: `buyer_receivable`, `pg_clearing`, `seller_payable:{sellerId}`, `platform_fee_revenue`, `refund_payable`, `payout_clearing`. Journal per event (`payment_confirmed`, `order_confirmed`, `refund_issued`, `payout_sent`).
- Release rule: seller payable becomes withdrawable at 구매확정 or D+N after delivery (N = 7; Assumption) and after return window. Regulation note: amendment passed 2026-09-17 sets payout deadlines 35 days (direct purchase) / 20 days (consignment); brokerage proposal (20 days from 구매확정, 50 % segregation) NOT confirmed enacted. Design must satisfy 20 days for intermediary flows.
- Payouts: Toss 지급대행 API. Individual sellers APPROVAL_REQUIRED → PARTIALLY_APPROVED after phone verification; cap <10M KRW/week until then. Launch sellers = 사업자등록 businesses only (rev.1); individuals after PARTIALLY_APPROVED. Batches ≤100 requests; scheduled payout business days, 09:00 next day, ≤1 year out. Payouts irreversible ⇒ two-step (create → approve in console by ADMIN with step-up re-auth above ₩5M; Assumption threshold).
- Reconciliation: daily job pulls Toss settlement (data ~09:00 D+1, 1,000 per page) and diffs against ledger; mismatch ⇒ `recon_break` row + alert.
- Fees: `fee_policy(version, rate_bp, pg_pass_through, effective_from)`; order stores policy version. Launch target: all-in ≤5–6 % (Assumption; brief), below Ably 7.96 %, Zigzag 9.5 %.
- Tax: 현금영수증 / 세금계산서 via agency model; tax adviser sign-off = launch blocker (ADR-033).

### ADR-033 · Tax, receipts, and legal gates
| Gate | Status | Owner action |
|---|---|---|
| E-commerce Act amendment (law 21312), seller identity display pre-checkout | Effective 2026-07-21 | Implement `seller_identity` block on product/checkout |
| 통신판매업 신고, 사업자등록 for KOVIL | Not confirmed | Owner (blocked) |
| 전자상거래법 art. 20 joint liability | Design rule: collect and verify seller identity at onboarding | Implement KYC |
| PIPA art. 28-8 overseas transfer (effective 2026-09-11) | In force | Map every SaaS/AI call; disclosure |
| Platform fairness act (공정화법) | Proposed, not confirmed | Design seller contract template with 15/7/30-day notice clauses now (cheap) |
| 현금영수증 / 세금계산서 agency model | Adviser review | Owner engages tax adviser |
| ISMS-P | Below threshold at launch (Assumption) | Re-check at 1M DAU or 10B KRW revenue |
| USIM resale (telecom) | Partner-only listings (prior PLAN risk) | Legal review |

### ADR-034 · Notifications
Pipeline: domain event → `notify` consumer → consent check → quiet-hours check (ads) → template render (locale) → channel adapter → delivery receipt → retry (exponential, 6 tries, DLQ). Routing (rev.1): push and in-app inbox first; SMS only for OTP, security and push-undeliverable fallback; ads never SMS by default. Providers: SOLAPI SMS/알림톡 (Basic plan Assumption; per-message price UNVERIFIED, pull console), SES email, Expo Push. Unsubscribe links on all ads. Message size: SMS ≤90 bytes, LMS ≤2,000 bytes EUC-KR (brief). Sender number registration = owner action.

### ADR-035 · Marketing HTML sandboxing
Threat model: partner or staff HTML = untrusted code. Controls:

| Layer | Control |
|---|---|
| Authoring | Upload via console; HTML + CSS only; sanitizer allowlist (tags, attributes, no `on*`, no `javascript:`, no `<script>`, `<iframe>`, `<object>`, `<embed>`, `<form>` action to external) |
| Storage | `ad_creative` row, versioned, immutable after publish |
| Serving | `ads-usercontent.<domain>` (separate eTLD+1 from main site, no cookies, no storage), `<iframe sandbox="allow-popups allow-popups-to-escape-sandbox">` (no same-origin, no scripts), CSP `default-src 'none'; img-src https://media.<domain>; style-src 'unsafe-inline'; font-src https://fonts.<domain>; frame-ancestors https://<domain>` (rev.1) |
| Bridge | postMessage events allowlist `{impression, click, height}`; host verifies origin |
| Review | Staff review queue before publish; automated scan for external URLs |
| Tracking | Pixel endpoint on API, first-party, PII-free |
Rejected: scripts in ads (no vetting possible); Shadow DOM (not a boundary).

**Rev.2 (P1 client alignment).** Partner HTML iframes stay sandboxed WITHOUT `allow-scripts`. The Bridge row above is withdrawn: frame height is set server-side from the campaign template metadata, not reported by the creative. Clicks use plain links with `allow-top-navigation-by-user-activation` (plus `allow-popups allow-popups-to-escape-sandbox`). Impression and click tracking go through the first-party pixel endpoint (Tracking row), not postMessage. Web `CampaignFrame` drops the message listener; `campaign-bridge` is deleted.

### ADR-036 · Ad platform
Entities: `placement` (home_hero, category_strip, search_top, product_detail_inline, campaign_landing), `campaign` (owner: STAFF or SELLER; budget_krw, start, end, bid_cap_krw), `creative` (ADR-035 or structured blocks), `auction_rule` (seller-set bid, cap, daily spend limit). Delivery: first-price with seller cap and per-placement reserve (rev.2: winner pays own bid, reserve floor; no second-price), no black-box AI optimizer in MVP. Frequency cap per user per day. Attribution: click id + 7-day view-through (Assumption). Partner campaigns (HireVisa SIM, eSIM, travel, visa, insurance) = campaign with `partner_id`, revenue share via settlement ledger, mandatory `cpa_cap_krw` (rev.1).
Auction rev.2 (2026-12-07): code reconciled to first-price. Rejected second-price/GSP: payment is not the winner's bid, which breaks seller-set caps and the 07-growth A1.3 "effective CPC" view. Reserve is a platform floor (code constant 10 KRW; shortcut: per-placement `reserve_krw` column, upgrade with F13-01 admin UI).
Sponsored label mandatory (E19 honest labeling). Ad spend reporting per seller in E18 dashboard.

### ADR-037 · AI platform and residency
Gateway `ai` module: `AiProvider` port; adapters: `BedrockEmbeddings` (Titan v2, Seoul; Assumption: availability), `BedrockClaudeGlobal` (disabled by default; flag `ai.claude.enabled`; requires disclosure + consent), `Noop`. PII redaction before any LLM call (phone, email, address, RRN-pattern, card-pattern). Logging: prompt/response hashes only. Budget: `ai_usage` table, monthly cap per env. Roadmap order: categorization (in-region embeddings + rules) → search rerank → recs (pgvector + co-view) → support (LLM, after consent) → seller assistant → fraud (rules first) → ops assistant.
Facts: Bedrock Claude in Seoul = Global cross-region only for current Opus/Sonnet/Haiku per brief; Global ≠ residency; regional endpoint +10 % price (brief).

### ADR-038 · Data residency
All personal data ap-northeast-2. Vendors that receive personal data (Toss, SOLAPI, juso, SES, Expo Push, Sentry, Grafana, Cloudflare) = 국외이전 register (Sentry/Grafana/Cloudflare may process overseas; Assumption: strip PII before send; verify contracts). Register kept in `docs/compliance/` (future). Cross-region DR deferred until disclosure exists.

### ADR-039 · Data protection, identity keys
| Data | Storage |
|---|---|
| Password | Argon2id (m=19 MiB, t=2, p=1 minimum, OWASP) |
| Phone, email, address, bank account | AES-256-GCM envelope, KMS data key per env; blind index HMAC-SHA256 for lookup |
| Card data | never stored (Toss) |
| RRN | never stored (PIPA art. 24-2) |
| Logs | PII scrubber filter in logback; user id hashed |
| Backups | KMS CMK, same region |

### ADR-040 · Backups and DR
Targets: RPO 5 min, RTO 4 h (single-region). Region loss (rev.1): ap-northeast-2 is the only Korean AWS region; RPO up to 24 h for region loss until owner decides on an encrypted Tokyo copy with 국외이전 disclosure, to be decided before first live payment (owner decision). Test: quarterly restore to a temp RDS, row-count and checksum vs prod on 3 tables (`order`, `ledger_entry`, `payment`). Runbook: `docs/ops/dr.md` (future). Cross-region copy after ADR-038 disclosure.

### ADR-041 · Abuse, ATO, fraud
| Control | Where |
|---|---|
| Rate limits | Cloudflare rules (edge), app token bucket per key: IP, account, phone, endpoint (Bucket4j) |
| OTP abuse | attempts ≤5, send ≤3/10 min per phone, Turnstile on send |
| ATO signals | new device, impossible travel (IP geo jump, Assumption threshold 500 km/10 min), password change ⇒ session revoke |
| Payout fraud | payouts to new account require 24 h hold + ADMIN approval |
| Order fraud | velocity rules (orders/card/IP), manual review queue |
| Audit | `audit_log` append-only, daily hash chain REQUIRED (rev.1) |
| DDoS | Cloudflare; Shield Standard |
| Reviewer | security-reviewer agent before merge of `auth/`, `payment/`, `settlement/` |

### ADR-042 · Native modules
Expo Modules API default (Swift/Kotlin). Java-only native module allowed where vendor SDK is Android Java (eKYC candidate). Each native module gets a `modules/{name}` folder, JS fallback where possible, CI build for both platforms.

### ADR-043 · Deep links and push
Universal Links `apple-app-site-association` and Android App Links `assetlinks.json` served by `apps/web` on `kovil.<domain>`. Push via Expo Push (tokens per install). Ad-push requires consent (ADR-034).

### ADR-044 · Store release
EAS Build + Submit; `production` profile for store; JS-only OTA via EAS Update channels `dev`, `stg`, `prod`. OTA may not change payment SDK call paths (native release required). Blocked: Apple Developer and Google Play accounts (owner, paid).

### ADR-045 · Cost discipline
Rules: no billable resource without owner approval (GitHub `infrastructure` env gate); AWS Budgets per account at 50/80/100 % with email; Cloudflare Pro, Sentry free, SOLAPI Basic (Assumption: 29,000 원/mo) and Apple/Google dev accounts = owner purchases.
Launch estimate (Assumption, to verify against AWS pricing calculator):

| Item | Nonprod $/mo | Prod $/mo |
|---|---|---|
| ECS Fargate | 25–50 | 80–150 |
| RDS PostgreSQL | 25–40 | 150–250 |
| ALB | 20 | 25 |
| NAT gateway | 35 | 70 (2 AZ) |
| S3 + CloudWatch + misc | 10 | 30 |
| Cloudflare Pro | shared | 25 (≈ ₩35k) |
| Total | ~$150 | ~$400–550; launch target ≤$500 incl. Valkey (rev.1), alarm $550 |


### ADR-046 · Hosting on DODA-provided AWS facilities (first deploy)
**Context.** The owner's company (DODA) provides AWS facilities: account `007303174696`, ap-northeast-2, already hosting another project (RDS, VPCs, S3, one budget). The KOVIL application IP is licensed to Eric Wijesinghe; hosting on DODA facilities does not transfer it. The owner intends a dedicated member account under DODA's AWS Organization later. No domain yet (owner transferring DNS). Toss live and SOLAPI keys not yet issued.
**Decision.**
- First production deploy runs in the shared account. Every KOVIL resource is named `kovil-*` (or `kovil/prod/*` in Secrets Manager) and tagged `Project=KOVIL` through provider `default_tags`. Other projects' resources are never referenced, imported, or changed.
- Own VPC `10.20.0.0/16` (no overlap with 10.40/16, 10.50/16, 172.31/16). Own KMS CMKs per purpose.
- AWS Budget filtered on the `Project=KOVIL` cost-allocation tag (50/80/100 % of $650). Account-wide billing alarms (`EstimatedCharges`) are removed because they would count other workloads.
- Apply-role permissions are scoped by name prefix or by tag. Where AWS has no such scope (CloudFront, AWS Backup, create-only EC2/KMS calls), the gap is listed in docs/DEPLOY.md.
- Target: dedicated member account under DODA's AWS Organization (ADR-023 `kovil-prod`). Move steps: docs/DEPLOY.md "Moving KOVIL to its own AWS account". Until then, ADR-023 (multi-account) and the per-account budget in ADR-045 are deferred.
- Account id in the state bucket name `kovil-tfstate-007303174696`: accepted by the owner. It is the only tracked place the id appears (ADR-046 rev.1; the repo rule against committing account ids is waived for this name only).
- First-deploy deviations from ADR-020/021/045, recorded in docs/DEPLOY.md: ECS tasks in private subnets with one NAT gateway (not one per AZ); CloudFront default-domain edge through a VPC origin to an internal ALB while no domain exists; `db.t4g.small` Multi-AZ; one SQS consumer (`notify`) because the code defines no others.
- GitHub environment for production deploys is `production` (was `prod` in ADR-025 text). Apply gate stays `infrastructure`.
**Consequences.** Shared account: quotas and IAM admins are shared; cost is attributed by tag only; a DODA admin can see or change KOVIL resources. Moving later means state rebuild, RDS snapshot share and KMS re-encrypt, S3 copy, and secret re-entry (runbook in docs/DEPLOY.md).
**Rejected.** Waiting for a member account (blocks the first deploy); a separate AWS account owned by Eric personally (owner chose DODA facilities).

---

### Revision rev.1 (2026-12-07): challenges from doc writers, resolved

ID rule (rev.1): the ADR heading number is the ID. At-a-glance row numbers are an index only. Rows 5–9 (search, cache, async, analytics, object) have no heading and live in ADR-003's stores table. Row 13 = ADR-007, row 17 = ADR-011, row 18 = ADR-012; writer references to "ADR-006 Valkey" mean ADR-003 cache row; "ADR-017" means ADR-011; "ADR-013" means ADR-007. Each row below: decision taken on writer challenge.

| # | Source | Challenge | Resolution | Effect |
|---|---|---|---|---|
| R1 | 01 | ADR-017 (= row 17 / ADR-011): L2 eKYC gates payout, vendor unchosen and paid | Accepted, interim | L1 payout capped ₩1M/mo + manual document check until eKYC contracted |
| R2 | 01 | ADR-030: saffron on white glass ~1.8:1 | Accepted | Saffron dark-indigo surfaces only |
| R3 | 01 | 1% of ₩0.68조 = ₩68억 (brief said ₩6.8bn) | Accepted | Figure corrected in 01 |
| R4 | 02 C1 / 05 | ADR-023 nonprod at "Phase 6" vs dev needed earlier | Accepted with P3, not P1 | P0–P2 are local-only (05 §15.2); nonprod at P3 first deploy |
| R5 | 02 C2 | ADR-045 ≤$450 prod vs $400–550 table | Accepted | Prod target ≤$500 incl. Valkey, alarm $550 |
| R6 | 02 C3 | ISR and hreflang across SKUs × 21 locales | Accepted | hreflang only for published locales; sitemap sharded per locale; ISR on-demand purge |
| R7 | 02 C4 / 03 C7 / 04 | Idempotency 24 h store vs Toss 15 days | Accepted | Store ≥15 days (ADR-004) |
| R8 | 03 C1 / 04 | ADR-002 springdoc code-first vs ADR-004 contract-first | Accepted: ADR-004 wins | `openapi.yaml` source of truth; springdoc drift check only |
| R9 | 03 C2 / 07 / 08 | Partitioning `ledger_entry` by month breaks balance trigger and FKs | Accepted | Ledger unpartitioned; `events`, `audit_log` partitioned |
| R10 | 03 C3 / 07 C2 / 08 | 100M-row `events` trigger hit in ~2–4 months | Accepted | Raw impressions/clicks to S3 from launch |
| R11 | 03 C5 | 15 min JWT TTL delays role revocation | Accepted | Staff tokens 5 min; permission cache ≤30 s |
| R12 | 03 C6 / 07 | `ads-usercontent` needs separate registrable domain | Accepted, owner-gated | Domain purchase = owner decision (open items) |
| R13 | 03 | Escrow (ADR-031) vs ledger accounts (ADR-032) | Accepted: ADR-032 names | Fixed in ADR-031 |
| R14 | 04 | Valkey trigger met at prod (2 tasks) | Accepted | Valkey in prod from launch (~$25/mo) |
| R15 | 04 / 08 C4 | Dev $40 infeasible with managed NAT + ALB | Accepted with levers | fck-nat + shared nonprod ALB + RDS stop; else ≤$70 |
| R16 | 04 / 06 | Hash chain optional | Accepted | Hash chain required |
| R17 | 04 | CSP lacks `frame-ancestors` | Accepted | Added to ADR-035 |
| R18 | 05 C1 | 21 locales at launch | Accepted | ko+en full; 19 scaffolded with en fallback; 9 translated by P7 |
| R19 | 05 C2 / 01 | Individual sellers capped at 10M KRW/wk | Accepted | Launch with 사업자등록 sellers only |
| R20 | 05 C3 | ADR numbering jumps 012 → 019 | Resolved by ID rule | Row 13–18 are index rows; no ADRs pending; owner confirms no merged content lost |
| R21 | 06 #1 | Region-loss RPO 24 h | Partly: owner decision | Open owner item before first live payment |
| R22 | 06 #2 | `web-deploy.yml` Pages vs OpenNext Workers | Accepted | apps/web on Workers; console on Pages |
| R23 | 06 #3 / 06 | No PagerDuty, solo P1 24/7 | Accepted | SNS SMS to owner for P1 (owner-gated cost) |
| R24 | 07 C1 | Valkey trigger | Same as R14 | — |
| R25 | 07 C4 | Dev NAT cost | Same as R15 | — |
| R26 | 07 C5 | Cloudflare Pro insufficient near 1M MAU | Accepted as trigger | Reassess ADR-021 at 1M MAU or bot-traffic incident |
| R27 | 07 C6 | Ledger sharding by customer vs seller payables | Rejected | No sharding; shard only via future ADR at extraction |
| R28 | 07 C7 | Domestic-only billing blocks foreign-card subscriptions | Rejected for MVP | Subscriptions deferred (E15); alt PG needs own ADR |
| R29 | 07 C8 | No second Korean region | Same as R21 | — |
| R30 | 07 C9 | SMS cost driver | Accepted | Push-first routing (ADR-034) |
| R31 | 07 | Partner CPA has no cap | Accepted | `cpa_cap_krw` mandatory (ADR-036) |
| R32 | 07 | Commission LTV ₩4.4k below CAC ₩8–15k | Accepted as constraint | Ads and partner channels fund acquisition; no mandatory-fee model |
| R33 | 07 | Take rate 5–6% minus PG 3–4% leaves 2–3% net | Open | Owner fee decision; PG rate unverified |
| R34 | 03 / 04 / 07 / 08 | Same number used for at-a-glance row and ADR heading (e.g. row 6 Cache vs ADR-006 console) | Accepted | ID rule above; mapping applied in review, writer text not rewritten |
| R35 | 00 | ADR-045 prod $450 vs table $400–550 (internal) | Accepted | R5 |

## Spec v2 decisions (2026-12-08)

Source: company service plan v2, English translation in `docs/spec/service-plan-v2.md`. Gap table: `docs/spec/gap-analysis.md`. Default rule for every conflict below: the company spec wins on product scope; existing code is reused where it works; security, RBAC and ledger rules are kept. Each ADR lists owner gates (billable or legal steps that need the owner, ADR-045).

### ADR-046 · Spec v2 adoption: scope, phases, reuse

- Decision: the spec is the system requirement for product scope. Inclusion rule: a feature ships in MVP only if it moves transaction volume or net revenue per the spec's revenue formula.
- Phases follow spec §5: MVP, 2nd, 3rd. Code built ahead of its phase (referral, deals, time deals, newcomer, bundle, launch ads, check-in) stays behind a feature flag, default off. Nothing is deleted.
- Telecom (USIM and eSIM listings, CPA commission) is out of spec: frozen, hidden from consumer navigation, no new work, legal review first (ADR-033). Its `telecom_commission` is never reused for seller commission.
- Seller coupon funding is phase 2. Admin UI option `funding=SELLER` stays behind a flag until then (M-49).
- Gaps that appeared in two areas of the analysis are merged into one issue each. The mapping is in `docs/spec/gap-analysis.md`.
- Owner gate: none for the decision itself.

### ADR-047 · Seller surface: one app, PC responsive web

- Context: spec §1 puts the seller center on PC web (responsive) and a seller mobile app in phase 2. ADR-005 and ADR-011 merged seller into the Expo customer app under the `(seller)` route group. ADR-006 keeps the console admin-only.
- Decision: keep ADR-005. The seller center is the `(seller)` route group served on web with a desktop responsive layout (M-41). That meets "PC web" with no second codebase. Phase-2 seller mobile features (2-07) ship in the same Expo app.
- Rejected: separate seller binary for MVP (second store listing, review and auth cost); seller routes in `apps/console` (breaks ADR-006).
- Customers never see seller routes; the SELLER role gate is unchanged.
- Consumer tab bar changes to Home, Categories, Community, Chat, My Page (spec §2.2). Tracked in M-07 and M-17.
- Revisit only if store review or measured usage forces a separate binary (ADR-044).

### ADR-048 · Social sign-in (amends ADR-009)

- Decision: Google and Apple OIDC in MVP (M-01). Kakao and Naver follow later.
- The server verifies the id_token against the provider JWKS and maps it to an existing user. It issues the existing ES256 token pair; no new token type.
- Account linking only on a verified email. Otherwise show the C-10 notice "registered via another method".
- Email and passkey stay primary (ADR-009 unchanged for security).
- Owner gate: Google and Apple developer client registration (no recurring cost).

### ADR-049 · Points model (amends ADR-019 scope only for policy values; resolves C3, C4)

- Purchase-proportional earn is removed from the spec. Flag `loyalty.purchase_earn` is OFF (M-22). `Tier` earn rates are not applied. Daily check-in reward is OFF.
- The ledger stays. Existing `EARN_PURCHASE` lots expire normally, and their reversal path stays.
- Activity earn follows the spec table (M-19): review 100P, photo review 500P, OOTD 1,000P, comment 10P (max 10 per day), once per order item.
- Use rules: 1,000P minimum, 1P units, expiring-30-day indicator (M-21).
- The 50% checkout cap (`MAX_SPEND_BP` 5000) is not in the spec. It stays as the default safety cap until the owner decides.
- Owner gate: decide the 50% cap.

### ADR-050 · Referral economics (resolves C5)

- Spec wins: referrer gets 3,000P when the friend's first purchase is confirmed. The friend gets a first-purchase coupon of KRW 3,000 (minimum order KRW 30,000). Cap is 10 people per month. A 30-day code cookie is set on the PWA landing.
- Code change: `ReferralRules` values (3,000P both sides, KRW 100,000 annual cap, KRW 20,000 minimum) move to system settings. Defaults equal the spec values. Abuse checks in `referral` are kept.
- Phase 3 (3-01). `referral.enabled` stays OFF until then.

### ADR-051 · Payment methods (amends ADR-031; resolves C11 and payment method conflicts)

- MVP: card through Toss, both domestic and overseas (Visa, Mastercard, JCB, UnionPay, 3DS). Overseas card is listed first for overseas-locale users (M-12). Bank transfer (`ACCOUNT_TRANSFER`) through Toss (M-13).
- 2nd: virtual account and KakaoPay, Naver Pay, Toss Pay (2-01, 2-02).
- PayPal (2-03) needs a second PG contract. Owner gate, then an ADR amendment before build. Not in MVP.
- All providers stay behind the `PaymentGateway` port.

### ADR-052 · Data residency for translation, chat and live (resolves C2, C7; amends ADR-037 scope)

- Personal data stays in ap-northeast-2 (ADR-038).
- Chat and UGC text goes to a translation model only after PII masking (phone, address, email, account number). The model must be in-region (Bedrock Seoul) and pass the 100-sample quality test.
- Bedrock Claude Global cross-region stays disabled for chat and UGC (ADR-037).
- If no in-region model passes, chat shows the original text with a "see original" path. No overseas vendor until the owner approves an ADR-038 amendment with PIPA art. 28-8 disclosure.
- Product text (no personal data) may use an approved provider after its quality test (M-04).
- Live shopping (3-02) and its subtitle vendor are blocked by this gate.
- Owner gate: residency and vendor approval.

### ADR-053 · Language scope and default (amends ADR-029; resolves C6 and the default-language conflict)

- Default language is English for every new visitor and for unresolved locale. Korean is shown only when the user selects it. This supersedes ADR-029's "ko canonical, launch order ko then en" for UI defaults. Korean stays the original text of seller-written content.
- MVP: all 20 spec languages are selectable in the switcher (ne, hi, si, vi, zh-Hans, uz, ru, mn, th, id, tl, km, my, bn, ur, kk, ky, ja, ar, ko, en). Missing keys fall back to en per key (M-24). Native review before each language launches (spec 3.5.7).
- Chat and UGC translation in MVP targets en and ko. Other languages are added when their sign-up share exceeds 10% (2-06).

### ADR-054 · Product approval, product translation and cosmetics (resolves auto-approval, translation scope and cosmetics conflicts)

- Auto-approval: spec wins. Submit runs `ProductDraftValidator`, the prohibited-word scan and the cosmetics label check (M-25). On pass the product goes LIVE immediately. Admin reviews the same-day list and takes down with a reason (M-26). In-flight orders are kept.
- PENDING_REVIEW is used only when an automated check flags the item. The REJECTED path stays.
- Product translation in MVP: title and description to en at submit (M-04). Other locales in phase 2 (2-06).
- Cosmetics are in MVP scope (ingredients, expiry, manufacturer, label block). This supersedes "clothing first" for the label gate and ingredient fields only. Clothing still launches first.
- Owner gate: confirm cosmetics scope timing.

### ADR-055 · Commission and PG fee (amends ADR-032; resolves commission rate and payment fee structure)

- Commission: 3% per category at launch (spec 1.5, A-08). `fee_policy` gets a new version row at 300 bp. The seeded 400 bp row stays as history (append-only).
- Increase needs 30 days' notice. Decrease applies immediately.
- PG fee is separate per payment method (overseas card, Korean card, bank transfer; VA and simple pay later). `fee_policy` gains a `payment_method` dimension (M-50). Commission and PG fee are separate lines on the seller statement (M-37). Rate snapshot is stored on the order line.
- ADR-032 all-in target of 5 to 6% is superseded by the spec. Its 1.5% pass-through is the per-method PG fee until the Toss contract confirms it.
- Owner gate: confirm the all-in rate shown to sellers.

### ADR-056 · Admin roles, 2FA and critical flags (amends ADR-010, ADR-019; resolves roles, finance and critical-flag conflicts)

- The four spec roles are permission bundles on the ADR-012 hierarchy. General Manager = ADMIN. Inspection = STAFF with product permissions. CS = STAFF with support permissions. Finance = new FINANCE bundle (M-47). No new top-level role.
- Finance screens are PC-only. Finance step-up accepts TOTP or passkey only; email and SMS OTP fallback is refused for finance (M-48).
- `points.enabled` and `coupons.enabled` stay DEVELOPER-only program switches. Policy values (rates, limits, validity) become admin-editable (M-21, M-49).
- Four-eyes: solo owner (ADR-019). Discretionary refund (M-52) is requested by CS and approved by a Finance-role user with step-up. If the owner is the only finance user, the owner approves and the audit log records the reason. This is a known control gap.
- Owner gate: decide before the first discretionary refund.

### ADR-057 · Seller 2FA and onboarding settlement account (amends ADR-016 scope and ADR-017 timing)

- SELLER sessions require passkey or TOTP step-up (2-08). Customer login is unchanged.
- Settlement account is collected and verified at onboarding (M-40). Payouts stay gated by ADR-017 L2 eKYC and the ADR-032 caps. Onboarding and first payout are decoupled.

### ADR-058 · Shipping fees and return shipping by fault (amends ADR-MRP-1)

- Shipping fee is set per seller (base fee and free threshold in store settings, M-39, M-14). The global KRW 3,000 under KRW 50,000 rule is the default only.
- Return shipping follows fault. Change of mind and size: buyer pays the round trip. Defect and misshipment: seller pays. ADR-MRP-1's "shipping = 0 on refund" is amended to follow this rule.
- Refund auto-issues 3 business days after return delivery when unconfirmed (M-11). Claims open a chat thread with the returns request (M-10).

### ADR-059 · Chat ownership and reply deadline (resolves C9 and chat ownership)

- Translated buyer-seller chat (M-07) replaces the buyer-facing ticket path for orders, claims and product questions. The `support` module keeps internal KOVIL-staff tickets.
- KOVIL has no CS agents in the buyer path (spec 2.10). Admin joins only at deadline or on Request help.
- Reply deadline is 24 business hours in KST with a public-holiday table (new `BusinessHours` util). `SupportSla` (clock hours) is not reused for chat (M-09).
- AI support (ADR-037 roadmap) stays off in MVP.

### ADR-060 · Seller solution channel (amends decisions row 10)

- Inbound webhooks remain from Toss and Solapi only.
- Seller Open API (2-09) uses hashed, scoped API keys and rate limits. Contract-first per ADR-004. No partner inbound webhook until partner review passes.
- Phase 2. Owner gate for partner contracts.

### ADR-061 · Advertising review and settlement netting (amends ADR-036 and ADR-032)

- Ads run without prior review (spec 4.5.1). `ad:review` becomes post-hoc: admins suspend on report or automated check (3-04). ADR-036 pricing (first-price, seller-set bids) is unchanged.
- Ad balance is a ledger account (3-05). Ad charges are deducted from the next payout batch. If ADR-032 caps hold the payout, the balance carries forward; it is never paid out as negative cash.
- Ad label and "why this ad" line are required in feed and search (3-03). Live and ad charges are separate statement lines (3-06).

### ADR-SEC-1 · Fast security patch path

**Decision.** Known-vulnerable dependencies ship without a human review gate. Dependabot runs daily for npm, gradle, github-actions and docker; security updates open as soon as an advisory lands. `dependabot-auto-merge.yml` enables squash auto-merge on a Dependabot PR when it is a security update (GHSA-linked) or a patch/minor bump, once required checks pass. Non-security major bumps stay open for the owner. If a security PR's lockfile is stale, the workflow regenerates `pnpm-lock.yaml` on the PR branch (`--ignore-pnpmfile --ignore-scripts`) and dispatches `ci.yml`, so `ERR_PNPM_OUTDATED_LOCKFILE` cannot block a fix. `main` requires status checks (`ci`, CodeQL `analyze` jobs) and zero approving reviews; force-push and deletion are blocked; auto-merge, secret scanning with push protection, Dependabot security updates and private vulnerability reporting are on. A nightly `security-scan.yml` (Trivy fs and image, OSV-Scanner) opens or refreshes a `security` issue for fixable HIGH/CRITICAL findings that no Dependabot PR has covered.
**Rejected.** Required human approval (solo owner: self-approval does not count, so it would block every fix); weekly-only scheduling (a security fix must not wait for a schedule tick); `pull_request_target` checkout with lifecycle scripts enabled (runs PR-supplied code with a write token); auto-merging non-security majors (breaking changes need the owner).
**Risk.** Auto-merge trusts CI and Dependabot's own verification. A malicious upstream release that passes CI would merge. Mitigations: dependency-review on PRs, gitleaks, CodeQL, and the owner can revert a squash commit. Ruleset `bypass_actors` stays empty.

## Service plan v2 decisions (2026-12-08)

Source: company service plan v2 (docs/spec/service-plan-v2.md) and design guide v1.3 (docs/design/company/). Rule: company spec wins on scope and UX; existing code is reused where it already fits. ADR-055 to ADR-061 (already in this file) resolve commission, admin roles, seller 2FA, shipping fees, chat ownership, solution channel and ads; this block resolves the remaining conflicts from the gap analysis (docs/spec/gap-analysis.md). Items marked Owner gate need the owner's sign-off before the dependent slice merges.

### ADR-064 · Visual system: ADR-030 rev.6 (supersedes ADR-030 rev.2, rev.4, rev.5)

- Brand pink #FF3E8A; small pink text #E5226F; tints #FFC9DD, #FFF0F5. Ink #111111 and greys on white (#FFFFFF page; whitest white).
- Primary buttons black. Pay screen final button pink.
- Pink only for discount %, coupons, selection, NEW and the final pay button, at most 10% of screen area. Blue is removed from all tokens.
- Aurora / AquaBackdrop off on page backgrounds. Migration of packages/ui/tokens.json and apps/console CSS vars: C-MVP-19, ADM-24.
- Owner gate: none (owner ruling). Contrast tests must cover the new pairs.

### ADR-065 · English default UI language (amends ADR-029)

- UI default is English everywhere (customer app, web, console, seller center). Korean is never the default, including on Korean browsers.
- Locale is chosen only by explicit user choice stored in localStorage (device language may pre-select, never Korean by default).
- Switcher lists all 20 languages (en, ne, hi, si, vi, zh, uz, ru, mn, th, id, fil, my, km, bn, ur, kk, ky, ja, ar, ko). Launch order and 'ko canonical' wording in ADR-029 are withdrawn; ko stays a switchable locale with Korean source copy for legal and seller-facing originals.
- Seller center is English UI (ADR-029 seller Korean-only exception rejected).

### ADR-066 · Google and Apple sign-up in MVP (supersedes ADR-009 E24 for these two providers)

- Google and Apple social sign-up and email sign-up are MVP. Kakao and Naver remain in epic E24.
- Token verification uses provider JWKS. Dependency rule: check for an installed JWT/JWKS library first; adding spring-boot oauth2-client changes the Gradle lockfile and needs owner approval.
- Email already registered with another provider returns 409 with provider hint (spec C-10).
- Owner gate: approve Apple developer account and Google OAuth client creation (owner-blocked, no purchases).

### ADR-067 · MVP payment methods (amends ADR-031)

- Toss stays the PG. MVP methods: overseas card, Korean card, bank transfer (TRANSFER with Toss method param).
- Virtual account (VIRTUAL_ACCOUNT), Kakao Pay, Naver Pay, Toss Pay simple pay move to phase 2 behind flag payment_method_setting (ADM-14).
- Owner gate: confirm bank transfer contract with Toss.

### ADR-068 · Points rules (spec 2.14 governs; docs/07-growth.md updated before merge)

- Purchase-proportional accrual (tier rates 100/150/200bp) is switched off behind kovil.loyalty.purchase-accrual=false. Tier code kept.
- Earn only from review (text 100P, photo 500P), OOTD 1,000P, comment 10P (100P per day cap). One reward per order item / per day, keyed by sourceKey.
- Minimum use 1,000P enforced. The 50% order spend cap (MAX_SPEND_BP) is kept as an interim rule not stated in spec; documented here.
- Rates and limits move to versioned loyalty_policy (ADM-12).
- Owner gate: confirm 50% cap and purchase-accrual removal (points policy).

### ADR-069 · Community and buyer-seller chat in MVP (placement in roadmap)

- Spec puts chat and community in MVP step 2. docs/backlog.yaml items for chat, community, comment points, notifications and translation are added in this PR (gap items).
- Roadmap milestone placement (P1 vs P7 newcomer) is decided by the owner; this ADR records the spec scope as binding.

### ADR-070 · Translation, PII masking, residency and OCR vendor (amends ADR-029 UGC rule; resolves ADR-037, ADR-038 conflicts)

- Every UGC translation goes through TranslationPort in the ai module (dormant provider; fake in tests).
- Before any vendor call: phone numbers and addresses are masked (PiiMasker). Numbers, sizes, amounts and dates are replaced with placeholders and restored after the call, so original values survive.
- Original text is always stored; translations cached by content hash and locale.
- Vendor must be in-region (ADR-037 Titan rule) or go through the ADR-038 cross-border consent path with privacy-policy disclosure. Image OCR needs an in-region service (Textract ap-northeast-2 is an assumption to verify).
- Owner gate: choose vendor after the 100-sample cost test (spec 2.11) and approve consent text.

### ADR-071 · Product auto-approval (resolves unread review.autoApprove)

- submit() runs automated checks (ProductDraftValidator, prohibited words, cosmetics labels). If review.autoApprove is on and checks pass, product goes LIVE and ProductApproved is published.
- Failing checks stay PENDING_REVIEW or REJECTED with reason. Manual ProductReviewService becomes a post-hoc sampling queue.
- review.autoApprove is a critical setting: change via DEVELOPER change_request (ADR-019).

### ADR-072 · Seller center placement (amends ADR-005 rev2)

- Seller center is a PC-first responsive shell (220px sidebar) inside the existing customer Expo app lazy (seller) route group. Existing seller screens are reused, not rewritten.
- Phone widths use card lists. Bundle budget guard and lazy boundary stay.
- Phase 2 seller mobile app is a native wrapper of the same APIs (no new backend).
- Owner gate: confirm web shell over separate seller web app.

### ADR-073 · Seller staff membership (amends ADR-018)

- seller_staff(seller_user_id, member_user_id, perms, invited_at). Presets: representative (all), products, orders_cs.
- Settlement and balance are representative-only. Permissions checked in @PreAuthorize with seller context plus perms.

### ADR-074 · Admin sub-roles and finance approval (amends ADR-012, extends ADR-056)

- Four sub-roles (General Manager, Product Inspection, CS, Finance) are grants in admin_role_grant mapped to permission sets; base role stays.
- Finance owns refunds, settlement statements and discretionary refund approval. Payout approval threshold 5M KRW (ADR-012) stays until owner changes it.
- Owner gate: confirm threshold and GM access to fee and point settings (critical flags, ADR-019 amended for 30-day notice).

### ADR-075 · Coupon stacking setting (replaces promo.stack_limit)

- coupon.stacking_mode (ONE_SELLER_ONE_PLATFORM default) read by PromoService.requireStacking through SettingsService.
- promo.stack_limit is deleted (dead setting).

### ADR-076 · Sold-out penalty policy (spec 2.13)

- Sold-out cancellations over 5% of 30-day orders -> WARNING. Third warning -> product exposure blocked for 14 days.
- Sold-out refund completes within 3 business days (E-Commerce Act art. 15).
- Owner gate: sign-off before SC-05 ships (fairness impact on sellers).

### ADR-077 · Settlement hold and release rules (amends ADR-032 release rules)

- Delivered without collection: settlement held (ReleaseSweep skip).
- Return refund auto-executes after 3 business days without seller decision (SC-17).
- Chat reply deadline is 24 business hours (ADR-059, ADR-086).

### ADR-078 · Referral reward rules (spec 4.5.2 replaces annual cap)

- Monthly cap: 10 referred people or 30,000P per month. Qualifying window 30 days.
- Device, payment or shipping match leaves reward HELD in suspicious list; admin Recover is audited.
- Reward reasons: RETURNED, PERIOD_EXCEEDED, MATCHED_FINGERPRINT, CAP_REACHED. Phase 3 placement (backlog E15 moves to phase 3).

### ADR-079 · Notification channel routing (amends ADR-034)

- ALIMTALK and SMS for SERVICE notices are allowed only as ADR-034 defines (OTP, security, push-undeliverable fallback). Code chain changes to match.
- Per-type toggles: order and delivery, chat, community, marketing (spec C-71).
- Seller AlimTalk templates use the seller store phone. Sender number: owner gate.

### ADR-080 · Tab bar and cart placement (design v1.3 governs)

- Five tabs: Home, Category, Community, Chat, My. Cart moves to a header icon with count.
- Guest mode: community read allowed; chat, write and buy show the login sheet.

### ADR-081 · Icons and emoji

- No emoji anywhere in UI, mockups or sample copy. Icons are line-free: category uses product-photo circles; tab bar uses simple filled glyphs from packages/ui only, no emoji.
- Existing line-icon names in seller code are replaced when the screen is touched (SC-21).
- Owner gate: confirm tab bar glyph style.

### ADR-082 · Brand name and copy

- Brand is KOVIL (logo: kovil Poppins ExtraBold pink with small STYLE Montserrat Black). Spec and screen-spec typos 'Coville' and 'Coville Admin' are replaced with KOVIL and Kovil Admin.
- Chat sender label is Kovil Admin.

### ADR-083 · Red and danger colour scope

- Red (design-mvp red family) is used only for destructive confirmation buttons in admin console (ADM-23). It is not a brand colour.
- LIVE badge (#FF2D55 in design-p3) is outside the brand palette; phase 3 uses pink or black with owner ruling.
- Owner gate: confirm red for danger buttons.

### ADR-084 · Shadows and frosted glass scope

- Frosted glass only on chrome: header, tab bar, bottom sheets, sticky buy bar. No glass on content cards.
- Shadows: none in product UI except the phone-frame mockup and brand-board cards.

### ADR-085 · Photo and shape radius

- Product photos radius 0-2px. Banners 6px. Only buttons and chips are rounded. design-screens MVP radius 8 is corrected to 2 where CSS uses 2.

### ADR-086 · Business-day SLA calendar (amends SupportSla)

- Chat deadlines and dispatch deadlines count KST business hours or days, excluding weekends and public holidays from a holiday table.
- SupportSla (tickets) moves from calendar hours to business hours; spec-en-3 2.10 documents the rule.

## Improvement report 2026-12-09 decisions

Source: `docs/spec/improvement-report-2026-12-09.md`. Numbers ADR-088 to ADR-090 are used because ADR-065 to ADR-067 already exist (see ADR-065, ADR-066, ADR-067 above).

### ADR-088 · Ads and live removed from all phases (phase 3 = referral/share rewards only)

- No ads (feed, search, seller ad purchase, admin ad management) and no live (tab, seller broadcast app, live fees) in phase 2 or phase 3.
- Phase 3 keeps only friend referral (share reward) mechanics. Phase 3 revenue is seller commission only.
- Design guide 3rd-phase ad display (1.2) and live screens are removed. Owner decision, improvement report 확-06 to 확-09.

### ADR-089 · Virtual account moved to phase 2 (amends ADR-067)

- Virtual account is not in MVP payment methods. It ships in phase 2 with simple payment and PayPal.
- Virtual account fees are not shown to customers. Plan 1.3 updated (관-11).

### ADR-090 · Language policy: content stored in English, other languages translated on first view (relates to ADR-065, ADR-070)

- User-generated and product content is stored in English as the source of record.
- Other languages are translated on first view. Plan sections 2.6 and 2.11 follow this rule (고-03).
- Translation cost for the current month is shown on the admin home (관-07).

## Glossary

| Term | Meaning |
|---|---|
| 구매확정 | Buyer confirms purchase; starts seller payable clock |
| 결제대금예치 | Escrow for payment (later option) |
| 지급대행 | Toss sub-merchant payout service |
| 통신판매중개업자 | Online intermediary seller under E-commerce Act; KOVIL assumed to be this |
| 통신판매업 신고번호 | Online sales registration number, shown pre-checkout |
| 사업자등록번호 | Business registration number |
| 현금영수증 | Cash receipt (tax) |
| 세금계산서 | Tax invoice (VAT) |
| 본인인증 | Identity verification (PASS, carrier, eKYC) |
| 외국인등록증 / ARC | Alien registration card |
| 외국인등록번호 | Foreign registration number (not RRN) |
| 주민등록번호 / RRN | Resident registration number; not stored |
| 광고성 정보 | Ad-type message; needs separate consent and quiet hours |
| 알림톡 | KakaoTalk business message via SOLAPI |
| ISMS-P | Korean information security certification |
| PIPA | 개인정보보호법 |
| 국외이전 | Cross-border transfer (PIPA art. 28-8) |
| Seller | CUSTOMER with `SELLER` grant |
| Staff | Internal user, console only |
| Outbox | `event_publication` rows written in same tx as domain change |
| Ledger entry | Double-entry money row, append-only |
| L0–L2 | Identity assurance tiers (at-a-glance row 17) |
| ECS task | Running container instance of API or worker |
| RC | Release candidate |
| SAQ-A | PCI self-assessment for hosted card payment |
| ICU | MessageFormat spec for i18n |
| RTL | Right-to-left layout (ar, ur) |
| DLQ | Dead-letter queue |
| Kill switch | Flag that disables a feature in incidents |

## Naming conventions

| Thing | Rule | Example |
|---|---|---|
| Java package | `com.kovil.{module}` lowercase | `com.kovil.order.api` |
| Java class | PascalCase; suffix by layer: `*Controller`, `*Service`, `*Repository` (JdbcClient, not JPA), `*Event` | `OrderCreatedEvent` |
| Java method/field | camelCase | `confirmPayment()` |
| Constants | UPPER_SNAKE | `MAX_PAGE_SIZE` |
| DB table | snake_case, plural nouns | `order_items`, `ledger_entry` (singular for journal-style) |
| DB column | snake_case; money `*_krw` BIGINT; timestamps `*_at` TIMESTAMPTZ; booleans `is_*` | `total_krw`, `created_at` |
| DB PK | `id` UUIDv7 (time-sortable) | — |
| Migration | `V{n}__{snake_description}.sql`, never edit applied | `V7__ledger_entries.sql` |
| REST path | `/v1/{plural-kebab}` | `/v1/seller-payouts` |
| JSON field | camelCase | `orderId`, `amountKrw` |
| Error code | SCREAMING_SNAKE, namespaced | `ORDER_STOCK_INSUFFICIENT` |
| Permission | `domain:action[:scope]` lowercase | `payout:approve`, `setting:critical:write` |
| Event name | `{Aggregate}{PastTense}` | `OrderPaid`, `PayoutSent` |
| Feature flag | `area.feature` lowercase dot | `ads.sponsored_labels` |
| TS file | kebab-case; component PascalCase export | `glass-card.tsx` → `GlassCard` |
| TS var/fn | camelCase; types/classes PascalCase | `formatKrw` |
| i18n key | dot namespace, lower camel segments | `checkout.payButton` |
| Locale code | BCP 47 | `zh-Hans`, `ar`, `ko` |
| Env name | `dev`, `stg`, `uat`, `prod` | `kovil-prod` account |
| AWS resources | `kovil-{env}-{component}` | `kovil-prod-api`, `kovil-stg-rds` |
| Secrets Manager | `kovil/{env}/{name}` | `kovil/prod/toss-secret` |
| S3 buckets | `kovil-{env}-{purpose}` globally unique suffix | `kovil-prod-media-x7k2` |
| Git branch | `feat/`, `fix/`, `chore/`, `docs/` + kebab | `feat/seller-payouts` |
| Commit | Conventional commits | `feat(order): reserve stock on create` |
| GitHub issue labels | `area:*`, `type:*`, `prio:P0-P3`, `owner-gate` | `owner-gate` for paid/legal blockers |
| Milestones | `M{n}-{theme}` | `M1-commerce-mvp` |

## ADR-MRP-1 Money reversal policy (cancel, return, points, coupons, price protection)

Status: accepted 2026-12-08 (lead decision). Applies to every cancel, refund and return path.

1. **Cash refund is never reduced by loyalty.** The buyer's cash refund is the paid amount of the cancelled or returned lines (전자상거래법). Points are reversed separately.
2. **Points.** Points EARNED on the returned lines are reversed pro rata: `earnReversal = pointsEarnedForOrder * returnedLineSubtotal / orderSubtotal`. Points SPENT on those lines are restored by the same share of the order's points redemption. If the reversal exceeds the current balance the balance goes negative; a negative balance blocks spending until restored and never blocks the cash refund.
3. **Coupons.**
   - Full cancel or full return: restore the coupon if it is still within validity and the per-user limit. Implemented for cancel (`PromoRepository.releaseRedemptions`).
   - Partial return: let `R` be the returned eligible subtotal, `S` the order's eligible subtotal, `D` the coupon discount, `Remaining` the eligible subtotal left after the return, and `Min` the coupon's minimum spend.
     - If `Remaining >= Min`, the coupon stays applied: deduction = `D * R / S`, refund = `R - deduction`.
     - If `Remaining < Min`, the coupon is withdrawn and the remaining lines pay full price: deduction = `D` (the whole discount), refund = `R - D`.
   - Worked example: order subtotal 100,000; coupon 10,000 with minimum spend 80,000; lines A 60,000 and B 40,000; return A. Remaining 40,000 is below 80,000, so the coupon is withdrawn. Refund for A = 60,000 - 10,000 = 50,000, and B stays at 40,000. Check: 50,000 + 40,000 = 90,000 = amount paid. (An earlier draft showed 54,000; that under-collects 4,000 from B.) With `Min = 30,000` the coupon would stay: deduction = 10,000 * 60,000 / 100,000 = 6,000, refund = 54,000.
   - rev.1 (partial-return coupon recovery, applied 2026-12-08): `R`, `S` and `D` are cumulative per coupon over every completed return on the order, this one included. A return refunds the change in the cumulative refund, so repeated partial returns sum to the amount paid and never double-count. For one return this is the formula above. Refund is floored at 0; a later return that would need a clawback refunds 0 and the difference stays with the platform (owner decision, no clawback flow yet).
   - rev.1 money: `payment.retained_krw` (V83) accumulates the recovery kept per partial return. The refund journal `refund_issued` debits buyer receivable by the gross, credits PG clearing by the cash, credits platform fee revenue by the platform-funded recovery and seller payable by the seller-funded recovery. The quote `GET /v1/orders/{id}/returns/quote?lines=` and the completion share `RefundCalculator`.
   - rev.1 cancel: a cancel of a paid order refunds captured minus already refunded (payment), and settlement reverses each open seller line by the same `RefundCalculator` split a partial return uses (`SellerOrderCancelled`). Cash, recovery and the seller share therefore agree with the PG refund, and a cancel after a partial return refunds only the remainder.
   - rev.1 clawback floor (owner decision): when a later return would need a clawback larger than what remains refundable, refund floors at 0. KOVIL absorbs the difference and the buyer is never charged. The quote shows it as `couponBenefitAdjustedKrw` ("Coupon benefit adjusted"); the ledger has no extra entry for it.
   - rev.1 known gaps: shipping is 0. A seller-funded discount is still booked against platform revenue at payment (pre-existing shortcut, P5).
4. **Time deals.** Per-user quota and deal stock are restored on cancel (sold and reserved units) and when a deal line is fully returned (`TimeDealApi.releaseLine`). Partial-quantity returns do not restore yet.
5. **Price protection.** A claim credits points through the loyalty ledger and posts a platform marketing expense journal in the settlement ledger. The monthly cap stays. A claim is reversed if the original line is later returned.
6. **Refunds run outside DB transactions.** The refund row is marked REFUND_PENDING in a transaction, the PG call happens after commit, and a second transaction finalizes it. A reconciler retries stuck PENDING rows using the same idempotency key.
7. **Toss payouts.** Each payout item gets our own idempotency key, persisted before dispatch. Status is reconciled before any retry, and an item whose status is unknown is never re-dispatched until polled. Toss batch-key semantics are unverified: see DEPLOY notes.

## Audit 2026-12-08 decisions (short ADR notes)

- **ADR-A-H4 Partial refund clawback is pro rata.** Seller payable and platform fee give back a share of each refund; the fee share is cumulative-rounded (`round(fee * refunded / gross)`), so repeated partials never exceed the split. PENDING lines shrink, RELEASED lines are clawed back at once. Order cancel reverses every open line by its unrefunded gross.
- **ADR-A-M2 Client IP comes from CF-Connecting-IP behind the ALB.** Cloudflare overwrites the header and the ALB admits only Cloudflare ranges (`alb.tf`), so the header is trusted only when the peer is the internal ALB (Tomcat RemoteIp, `forward-headers-strategy: native`).
- **ADR-A-M3 A completed money action is never un-claimed.** `complete()` gets three attempts; if it still fails the real result is returned and an ERROR is logged. A same-key retry gets 409 until expiry, not a second execution.
- **ADR-A-N1 Module-listener publications are resubmitted.** A leader-elected job (`pg_try_advisory_xact_lock`) resubmits publications older than two minutes. Listeners must be idempotent. Modulith's `IncompleteEventPublications` is deprecated in 2.2; migrate when upgrading.
- **ADR-A-Stale payouts are leased.** Redispatch claims rows with `FOR UPDATE SKIP LOCKED` plus a 10-minute lease (V75).

### ADR-062 · Public hostnames on kovilstyle.com
**Decision.** Zone `kovilstyle.com` (Cloudflare, Free plan, owner-authorized; no purchases, no paid add-ons). Hostnames: `kovilstyle.com` and `www` → public SEO site (`apps/web`, OpenNext Worker `kovil-web`, custom domains via `routes` in `apps/web/wrangler.jsonc`); `app.kovilstyle.com` → customer PWA (Expo web export, Pages project `kovil-app`, job `app` in `web-deploy.yml`); `console.kovilstyle.com` → admin console (Pages project `kovil-console`); `api.kovilstyle.com` reserved for the AWS backend (no DNS record until the API is live). The ads-usercontent sandbox stays a separate eTLD+1 (ADR-035), never a subdomain of kovilstyle.com. No MX or email records on this zone. Deploy token `kovil-github-deploy` is scoped to the account (Pages Edit, Workers Scripts Edit, Account Settings Read) and to kovilstyle.com only (DNS Edit, Workers Routes Edit, Zone Read).
**Rejected.** Subdomain for ads sandbox (would share cookies with the main site); a separate Pages project for www (duplicate build).

### ADR-064 · Continuous production deploy (amends DEPLOY.md first-deploy approvals)

Owner decision (financial service, fast patching): production ships without a human gate. Every push to `main` that passes `ci` and `codeql` on the same commit builds the image, verifies its signature and SBOM, and deploys it to ECS prod. Infra changes under `infra/terraform/**` auto-apply to prod on `main` after a guard. The `infrastructure` and `production` GitHub environments have no required reviewers.

Gates that remain: Trivy and gitleaks before push; cosign signature and CycloneDX attestation before any ECS change; ECS deployment circuit breaker with rollback; CloudWatch rollback on the ALB 5xx alarms during rollout; post-deploy readiness plus public catalog smoke test that rolls back on failure; Terraform guard that aborts an apply touching any resource not tagged `Project=KOVIL`.

Trade-off: a bad change reaches prod without review. Rollback is automatic for failed health and alarms, not for logic bugs that pass health checks. Manual rollback: `deploy-prod.yml` dispatch with a prior digest.

**Superseded 2026-12-13 (owner).** The DODA account is deleted and nothing deploys or applies automatically any more. AWS changes happen only with the owner present: `infra-apply.yml` (manual dispatch, `kovil-prod` only, `infrastructure` environment) and `deploy-kovil-account.yml` (manual dispatch, `KOVIL_DEPLOY_ENABLED`, `production` environment). Both environments get the owner as required reviewer, and the apply/deploy OIDC roles trust only jobs in those environments (no `ref:refs/heads/main` subject). `deploy-dev.yml`, `deploy-stg.yml` and `deploy-prod.yml` are removed; `build.yml` builds and signs only. Runbook: `docs/runbooks/deploy-kovil-account.md`.

### ADR-063 · Role naming, console access and DEVELOPER bootstrap (amends ADR-010, ADR-012, ADR-019)
**Decision.** Role hierarchy is DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER. Stored and transmitted enum values are unchanged (`ADMIN` stays in DB, JWT and API). Role ADMIN is shown as **Owner** (en) and **오너** (ko) everywhere user-facing: console labels, role pickers, audit viewer, docs. DEVELOPER is shown as **Developer / Super User** (ko: 개발자 / 슈퍼 유저). Labels live in i18n `roles.*`. Only DEVELOPER may edit critical settings or mint OWNER or DEVELOPER (`Role.mayAssign`, `RoleGuard`).
**Console access.** The admin console is open only to DEVELOPER, OWNER (ADMIN), STAFF (with FINANCE as a permission bundle under them). SELLER and CUSTOMER are refused twice: the console route guards (`SCREEN_MIN_ROLE`, `screenAllowed`) and the backend `/v1/admin/**` request matcher (`SecurityConfig.ADMIN_ROUTES`), before any controller or `@PreAuthorize` runs. Tests: `routeGuard.test.ts`, `SecurityWebTest`.
**DEVELOPER bootstrap.** Armed only when `KOVIL_BOOTSTRAP_DEVELOPER_TOKEN` is set (Secrets Manager; unset in every environment = disabled). Config: `kovil.bootstrap.developer.email` / `display-name` (blank email disables). DEVELOPER is granted once, only when all hold: the sign-in is an email OTP (inbox proof; password, phone and passkey sign-ins never grant), the `X-Developer-Bootstrap-Token` header matches (constant-time compare), the account is the configured email and ACTIVE, the account has TOTP or a passkey, and no DEVELOPER exists. The granting request is refused with a message to sign in again with MFA, because staff-audience sessions require TOTP or passkey (`SessionService.STAFF_METHODS`). Each grant is audited (`role.bootstrap_granted`) and logged at WARN as a security alarm. No password or secret is stored in the repo.
**Licence.** Proprietary, Copyright (c) 2026 Eric Wijesinghe <EricWijesinghe@hotmail.com>. Every package.json carries `"license": "SEE LICENSE IN LICENSE"` and the same author. The backend jar manifest and `info.app` carry the same notice. Web footer, console sidebar and customer legal screen show the copyright line.
**Rejected.** Renaming the enum value to OWNER (breaks DB rows, JWT claims and parallel PRs for a display-only change); a separate developer account type (a role is a grant, ADR-056).
### ADR-087 · Scale architecture: replicas, edge cache, Postgres search, API/worker split

**Decision.** Scale in place on the existing modular monolith (ADR-001). Full plan and evidence: `docs/architecture/scale-plan.md`.
1. DB: one read replica with read-only routing (2 s read-your-writes window; money, stock and auth always read the writer); RDS Proxy; Hikari pools sized to proxy budget; trigram GIN indexes; `product_sales_count` replaces the correlated popularity subquery; time partitioning in order (`event_outbox`, `event_publication`, `notify_inbox`, `chat_message`, `ledger_entry`, then `orders`/`order_lines` with a cut-over window).
2. Cache: `Cache-Control`/`ETag` on public catalog GETs for Cloudflare edge; Valkey read-through for categories and product detail with event-driven eviction; Valkey-backed rate limits with Caffeine fallback.
3. Search: stay on PostgreSQL FTS + trigram + pgvector to 10M SKUs; OpenSearch only when ADR-005's trigger is met (measured p95 or Korean morphology need).
4. Compute: `kovil-api` and `kovil-worker` from one image split by `kovil.http.enabled` / `kovil.jobs.enabled`; ECS autoscaling on request count and SQS depth as well as CPU; side-effects to SQS with `consumed_event` idempotency; bounded integration executors with `503 Retry-After`.

**Rejected.** OpenSearch day 1 (bill floor, ops cost, no measured need); Aurora now (ADR-003 trigger not met); partitioning `orders`/`order_lines` in one migration (PK change, needs staging rehearsal); per-request embedding for every search (latency and cost); CDN-only caching without origin read cache (cold keys and personalised paths).

**Consequences.** Read-only routing means replication lag is visible: reads that feed a user's own just-written data use the writer for 2 s. Infra parts depend on PR #169. Every capacity figure is an assumption until `load/` passes at Phase B target.


### ADR-091 · Period discount unit price floored to 10 KRW

**Decision.** A seller period discount's selling price is `pre - floor(pre × percent / 100)`, then floored to a 10 KRW step (원 단위 절사 at the 10-won level), never below 1 KRW. The one shared path is `PeriodDiscountRules.discountedPrice`; the stored product price, seller preview, catalog, cart, checkout, buy-now and settlement all read that value. Coupon math (`DiscountCalculator`) is unchanged.

**Why.** The prototype shows 52,800 for 18 percent off 64,400, while the raw math gives 52,808. Displayed price must equal charged price, and no written rule existed, so the Korean commerce norm the prototype implies was used.

**Consequences.** Discounts are slightly larger than the raw percent (up to 9 KRW per unit). Coupon amounts are not rounded this way; a future change to coupon rounding needs its own ADR.

## Open items (owner-blocked, no purchases)

| Item | Blocks |
|---|---|
| Domain + Cloudflare zone | ADR-021, console/web |
| AWS mgmt account bootstrap | ADR-023, ADR-022 |
| Toss test keys (free) and live keys (contract) | ADR-031 |
| SOLAPI account, sender number ID check, Basic plan | ADR-034 |
| juso.go.kr approval key (free; eligibility UNVERIFIED) | address module |
| 통신판매업 신고 / 사업자등록 | ADR-033, live payments |
| Tax adviser (agency model) | ADR-032 |
| Apple Developer, Google Play accounts (paid) | ADR-044 |
| eKYC vendor contract (paid) | ADR-011 L2 |

## Assumptions register (re-verify before implementing dependent ADR)

| ID | Assumption | ADR |
|---|---|---|
| A1 | Boot 4.2 supports Java 21 | 002 |
| A2 | OpenNext Workers ISR is sufficient for product pages | 007 |
| A3 | Valkey available in Seoul | 006 |
| A4 | Titan Text Embeddings v2 in ap-northeast-2 | 037 |
| A5 | PG FTS sufficient to ~100k SKUs | 005 |
| A6 | SOLAPI Basic 29,000원/mo; per-message price | 034 |
| A7 | Cloudflare Pro sufficient | 021 |
| A8 | Ad-push night window 21:00–08:00 current | 034 |
| A9 | Founder holds two DEVELOPER accounts | 019 |
| A10 | Monthly cost targets | 045 |
| A11 | Payout threshold ₩5M for step-up | 032 |
| A12 | Seller auto-release N = 7 days after delivery | 032 |

## Conflicts resolved vs prior art

| Topic | Prior art | This spine | Reason |
|---|---|---|---|
| JWT | PLAN: ES256; SECURITY: HS256 | ES256 + JWKS | Multi-consumer verification |
| Apps | customer + seller + ops (3) | customer (merged seller) + console (1) | Owner requirement |
| Spring Boot | 4.1 | 4.2.x | Owner-current line; 4.0 EOL |
| Seller admin | role-gated in ops app | console SPA | Data-dense UI |
| Package manager | npm workspaces | pnpm + Turborepo | Strict deps, remote cache |
| Languages | 21 list | same 21, launch order from research | Consistent |
| Edge | Cloudflare | Cloudflare (kept) | Cheaper than CloudFront+Shield |
| Infra | single AWS | 3 accounts (mgmt, nonprod, prod) | Blast radius |

## Out of scope for this doc
Feature list (see `kv-merge/docs/FEATURES.md` epics E00–E29, to be rebased), schemas (next doc), UX flows, pricing for sellers (policy doc), legal text.
