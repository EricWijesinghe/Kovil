# KOVIL 04 · Platform (AWS, Security, Repository)

Status: Draft v1 · Date: 2026-12-07 · Binding input: `00-decisions.md` (ADR-xxx refs below). Owner: founder (solo).
Sources: `[T§n]` = tech research brief section n; `[M§n]` = market brief section n (URLs in those briefs). Cross-refs: `01-business.md`, `02-requirements.md`, `03-architecture.md` (modules, data model), `05-roadmap.md` (epics/milestones), `06-operations.md` (runbooks, on-call, cost review), `07-growth.md`, `08-strategy.md`.
Style: `Assumption:` = unverified; re-check before the dependent ADR is implemented. Prices = AWS/Cloudflare list price in USD, ap-northeast-2, excl. tax; verify with the AWS Pricing Calculator before the `infrastructure` gate is approved.

---

## 12. AWS Architecture

### 12.1 Design principles

| # | Principle | Consequence |
|---|---|---|
| P1 | One region (ap-northeast-2) for everything personal (ADR-038) | No cross-region replica, backup or log copy until a 국외이전 disclosure exists |
| P2 | Lean by default, scale by config (ADR-020, ADR-024) | Same Terraform modules in every env; only `envs/{env}.tfvars` differ |
| P3 | Owner gate on every billable apply (ADR-025, ADR-045) | `infrastructure` GitHub environment with required reviewer |
| P4 | Blast radius per trust level (ADR-023) | Separate accounts for mgmt, nonprod, prod; security account when prod takes live payments |
| P5 | No long-lived AWS credentials | GitHub OIDC for CI; ECS task roles; no IAM users (SCP-enforced) |

### 12.2 Accounts and OUs

| Account | OU | Holds | Created | Notes |
|---|---|---|---|---|
| `kovil-mgmt` | Root (no workloads) | Organizations, consolidated billing, org CloudTrail → S3, Budgets | Before first billable resource (owner gate) | Never runs workloads |
| `kovil-nonprod` | `OU/NonProd` | dev, stg, uat (ephemeral) | P3 start, first deploy (05-roadmap, rev.1) | Shared ALB and NAT (see 12.9) |
| `kovil-prod` | `OU/Prod` | prod | Before first real customer | Separate KMS, RDS, S3 |
| `kovil-security` | `OU/Security` | GuardDuty admin, Security Hub, log archive, audit anchor bucket | When prod has live payments (ADR-023) | Before that, mgmt holds org trail |

Control Tower:
- Assumption: Control Tower is adopted at the same trigger as `kovil-security`, not at bootstrap. Reason: it creates Log Archive and Audit accounts plus AWS Config recording, which is a recurring cost before any workload exists.
- Adoption map: Control Tower Audit ⇒ `kovil-security`; Log Archive ⇒ `kovil-security` (S3 log archive).
- Until then: Organizations + manual SCPs + org trail (mgmt).

Service Control Policies (SCP) baseline:

| SCP | Effect | Note |
|---|---|---|
| Region deny | Deny all actions outside `ap-northeast-2` | Exempt global services: `iam`, `sts`, `organizations`, `budgets`, `ce`, `support`, `route53` (if used) |
| IAM user deny | Deny `iam:CreateUser`, `iam:CreateAccessKey` | ADR-023; OIDC only |
| Root deny | Deny member-account root API use | Root MFA on mgmt (hardware key) |
| Audit protect | Deny stopping/deleting CloudTrail, GuardDuty, Config | Applies to all member accounts |
| Leave-org deny | Deny `organizations:LeaveOrganization` | |
| Encryption | Deny `s3:PutObject` without SSE-KMS on media/audit buckets | Keep media bucket default encryption on too |

### 12.3 VPC layout

| Env | Account | VPC CIDR | AZs | Public subnets /24 | App (private) /22 | Data /24 | NAT |
|---|---|---|---|---|---|---|---|
| dev | nonprod | 10.40.0.0/16 | 2a, 2c | 10.40.0.0/24, 10.40.1.0/24 | 10.40.4.0/22, 10.40.8.0/22 | 10.40.12.0/24, 10.40.13.0/24 | fck-nat (see 12.9) |
| stg | nonprod | 10.30.0.0/16 | 2a, 2c | 10.30.0.0/24, 10.30.1.0/24 | 10.30.4.0/22, 10.30.8.0/22 | 10.30.12.0/24, 10.30.13.0/24 | fck-nat |
| uat | nonprod | 10.50.0.0/16 | 2a | 10.50.0.0/24 | 10.50.4.0/22 | 10.50.12.0/24 | fck-nat |
| prod | prod | 10.20.0.0/16 | 2a, 2c | 10.20.0.0/24, 10.20.1.0/24 | 10.20.4.0/22, 10.20.8.0/22 | 10.20.12.0/24, 10.20.13.0/24 | Managed NAT per AZ (ADR-020) |
| local | none | docker bridge | n/a | n/a | n/a | n/a | n/a |

Rules:
- Non-overlapping CIDRs reserved for future VPC peering or Transit Gateway (not used at launch).
- ALB in public subnets; ECS tasks and RDS never public. Tasks have no public IP.
- Data subnet group spans 2 AZs even in single-AZ dev/stg (RDS requires it for Multi-AZ later).
- S3 Gateway endpoint (free) in all VPCs. Interface endpoints (Secrets Manager, ECR API/DKR, SQS, CloudWatch Logs, KMS) only in prod; each ≈ $7–8/AZ/mo (calc, list price). Assumption: prod interface endpoints pay off at ~10 tasks or when NAT data processing > $30/mo.
- Security groups: ALB SG = Cloudflare IP ranges on 443 only (ADR-021); API SG = ALB SG on 8080; RDS SG = API+worker SG on 5432; Valkey SG = API+worker SG on 6379; no SSH, no bastion. Break-glass DB access via ECS Exec on a dedicated task role, logged to CloudWatch (Assumption: acceptable to owner).

### 12.4 Compute

| Component | Service | Sizing (prod launch) | Scaling | Notes |
|---|---|---|---|---|
| API | ECS Fargate ARM64, service `kovil-{env}-api` | 1 vCPU / 2 GB, min 2 tasks across 2 AZs | Target tracking CPU 60 %; max from tfvars (prod start 10) | Image: distroless Java 21 JRE, non-root, read-only root FS |
| Worker | ECS Fargate ARM64, service `kovil-{env}-worker` | 0.5 vCPU / 1 GB, min 1 task (prod: 2 once outbox volume > 1M/day, Assumption) | Queue depth (SQS `ApproximateNumberOfMessagesVisible`) step scaling | Same image, `SPRING_PROFILES_ACTIVE=worker`; runs outbox relay, SQS consumers, schedulers |
| Scheduler | Worker role, leader-elected via `ShedLock` on RDS | — | — | No EventBridge Scheduler at launch (one fewer billable thing); revisit at >3 schedules that must run when no task is up |
| Console / Web / Customer | Cloudflare Pages + OpenNext Workers (ADR-007/-006); Expo EAS for apps | — | Cloudflare-managed | No ECS for frontends |

Runtime settings:
- JVM: `-XX:MaxRAMPercentage=75 -XX:+UseZGC` (Assumption: ZGC suits 2 GB tasks; benchmark G1 as alternative); `-XX:+ExitOnOutOfMemoryError`.
- Health: liveness `/actuator/health/liveness`, readiness `/actuator/health/readiness` (ADR-025 smoke test). Readiness depends on DB and Valkey only, not on Toss/SOLAPI (external failures must not drain the fleet).
- Graceful shutdown 30 s; `stopTimeout` 60 s on ECS; SIGTERM stops SQS consumers first.
- Deploy: ECS rolling, `minimumHealthyPercent=100`, `maximumPercent=200`, circuit breaker with auto-rollback (ADR-025).

### 12.5 Data

| Store | Service | dev | stg | uat | prod (launch) | Upgrade trigger |
|---|---|---|---|---|---|---|
| OLTP | RDS PostgreSQL 17 (gp3) | db.t4g.micro, single-AZ, 20 GB, stop nightly | db.t4g.small, single-AZ, 50 GB | db.t4g.small, created per RC, destroyed after sign-off | db.t4g.medium, Multi-AZ, 100 GB gp3, 35-day PITR | Aurora PostgreSQL when read-replica lag or failover <30 s is needed (ADR-003); Limitless: no (single-writer model) |
| Cache / shared limits | ElastiCache Valkey | none (in-process Caffeine) | none | none | cache.t4g.micro, 1 node, Multi-AZ not needed at launch | Assumption: prod needs shared limiter at launch (see 12.12 challenge) |
| Search | PG FTS + pg_trgm + pgvector (in RDS) | same | same | same | same | OpenSearch managed domain (smallest node) at >100k live SKUs or p95 >300 ms (ADR-003) |
| Object | S3 `kovil-{env}-media-{suffix}` (SSE-KMS, versioning) | yes | yes | yes | yes + Object Lock (governance) | none planned |
| Audit anchor | S3 `kovil-security-audit-anchor-{suffix}` (Object Lock compliance) | — | — | — | yes (security account) | — |
| Analytics | `events` table, monthly partitions, MVs on read replica (ADR-008 phase 1) | — | — | — | yes | S3 Parquet + Athena at >100M rows (ADR-003) |
| Ledger | `ledger_entry` in same RDS, deferred constraint trigger | yes | yes | yes | yes | — |

RDS rules:
- `rds.force_ssl=1`; app uses `sslmode=verify-full` with RDS CA bundle.
- Password: RDS-managed secret in Secrets Manager with managed rotation (30 d) (Assumption: managed rotation works with the Flyway/Hikari user model; verify).
- Parameter group: `log_min_duration_statement=500`, `idle_in_transaction_session_timeout=30s`, `statement_timeout=5s` default for API role (long jobs set their own).
- Monthly partitions for `events`, `audit_log` from V1 (ADR-003); `ledger_entry` unpartitioned (rev.1).
- No RDS Proxy at launch. Assumption: pool sizes (API 10, worker 5 per task) keep connections < `max_connections` up to ~20 tasks; add RDS Proxy (≈ $0.015/vCPU-h, calc ≈ $22/mo for 2 vCPU) when connection count is the bottleneck.

Sizing check (calc, list price): db.t4g.medium Multi-AZ ≈ $0.13/h × 730 ≈ $98 + 100 GB gp3 ×2 ≈ $46 ⇒ ≈ $145/mo, inside ADR-045 prod band $150–250 (lower edge; Assumption: pick r7g.large only after load test).

### 12.6 Edge, CDN, WAF, DDoS

| Layer | Service | Config | Notes |
|---|---|---|---|
| DNS | Cloudflare (proxied records; DNS TTL ≤300 s on cutover-critical records, ADR-021) | `api.`, `console.`, `www.`, `ads-usercontent.`, `media.`, `kovil.` | Cutover runbook in `06-operations.md` |
| WAF | Cloudflare Pro managed rules | OWASP core + managed rules, block on high score | Assumption: Pro entitlement covers the rule set; Enterprise not needed (ADR-021) |
| Rate limits | Cloudflare rate-limiting rules | login, OTP send, checkout, signup, search (see 13.7) | Edge is first line; app limits are second |
| Bot | Turnstile on signup, OTP send, login after 3 failures; Bot Fight Mode | | ADR-009 |
| Origin lock | ALB SG = Cloudflare IP ranges; listener rule requires `X-Origin-Secret` (Secrets Manager); default action 403 | Recommended addition: Cloudflare Authenticated Origin Pulls + ALB mutual TLS | Assumption: ALB mTLS supports the Cloudflare origin-pull CA; verify before adopting. Header secret remains the fallback |
| TLS | Cloudflare → origin: Full (strict); TLS 1.2 minimum; ACM cert on ALB | HSTS on all Cloudflare zones with `includeSubDomains`, preload after 6 months |
| Cache | Media via Cloudflare cache (immutable keys with content hash); public pages ISR (ADR-007) | Never cache `/v1/*` authenticated responses |
| Pages / Workers | Console (Pages), `apps/web` (OpenNext on Workers) | Preview deploys per PR, no billing beyond Pages free tier (Assumption) |
| Shield | AWS Shield Standard (free, default) | Shield Advanced rejected (~$3k/mo floor, ADR-021) |
| Ads sandbox | `ads-usercontent.<domain>` separate eTLD+1, no cookies (ADR-035, 13.12) | |

CDN/edge not used for: AWS CloudFront (rejected, ADR-021); AWS WAF (only if ALB-level rules are needed later; per-rule cost).

### 12.7 Messaging and async

| Item | Design |
|---|---|
| Outbox | `event_publication` (Spring Modulith registry) written in the same transaction as the domain change (ADR-007/ADR-001) |
| Relay | Worker publishes outbox rows to SQS standard queues (at-least-once; consumers idempotent by `eventId`) |
| Queues | One queue per consumer group, not per event: `notify-sms`, `notify-email`, `notify-push`, `ledger-projector`, `search-index`, `ads-events`, `ai-jobs`, `webhook-retry`, `seo-purge` (ISR revalidation) |
| DLQ | One DLQ per queue; `maxReceiveCount=6` (aligns with ADR-034 six tries); DLQ alarm > 0 pages owner via Slack/Discord |
| Visibility timeout | 60 s default; `ai-jobs` 300 s; `notify-*` 30 s |
| Delay / ordering | No FIFO at launch (ordering enforced by version numbers in events) |
| EventBridge | Only when a single event has >3 consumers (ADR-003); routing rules then live in `infra/terraform/modules/sqs-queue` consumers |
| Kafka / MSK | Rejected (MSK Serverless floor fee, [T§5]) |
| Scheduling | ShedLock-guarded `@Scheduled` in worker (12.4) |
| Webhook intake | Toss/SOLAPI webhooks hit API directly (ADR-004): verify signature → persist raw payload to `webhook_inbox` → 200 within 10 s → process async |

Cost (calc, list price, Assumption): SQS standard ≈ $0.40 per million requests after the free tier; launch volume (≤5M/mo) ≈ $0–2/mo.

### 12.8 Per-environment sizing and idle cost

| Item | local | dev | stg | uat | prod (launch) |
|---|---|---|---|---|---|
| Account | none | nonprod | nonprod | nonprod | prod |
| API tasks | compose 1 | 1 × 0.5 vCPU/1 GB | 1 × 0.5/1 GB | 1 × 0.5/1 GB | 2 × 1/2 GB (2 AZ) |
| Worker tasks | compose | 1 × 0.25/0.5 GB | 1 × 0.25/0.5 GB | 1 × 0.25/0.5 GB | 1 × 0.5/1 GB (2 at scale) |
| RDS | Postgres 17 container | micro, single-AZ, nightly stop | small, single-AZ | small, ephemeral | medium, Multi-AZ |
| Valkey | container | none | none | none | cache.t4g.micro |
| SQS | ElasticMQ container | yes (queues only) | yes | yes | yes |
| S3 | MinIO container | yes | yes (masked data) | yes | yes + Object Lock |
| ALB | none | shared nonprod ALB (host rules) | shared | shared | dedicated |
| NAT | none | fck-nat t4g.nano | fck-nat | fck-nat | 2 × managed NAT |
| Toss / SOLAPI | mocks | Toss test keys | Toss test keys | Toss test keys | live keys (owner gate) |
| Idle $/mo (calc, Assumption) | $0 | ≈ $40 | ≈ $70 | $0 when destroyed | ≈ $400–500 (rev.1; alarm $550) |
| Deploy source | `docker compose up` | merge to `main` | release tag | RC tag + owner sign-off | release tag + owner approval |

Local stack (`compose/`): Postgres 17, MinIO (S3 API), Valkey, ElasticMQ (SQS API), Toss mock server, SOLAPI mock, Mailpit (SES stand-in), juso fixture server. Parity rule: same env var names as AWS; differences only in endpoint URLs.

Dev schedule: RDS stop 19:00–08:00 KST weekdays; ECS desired count 0 outside working hours via scheduled Lambda or GitHub Actions cron with OIDC (Assumption: GitHub cron cheaper than a Lambda; both ≈ $0). RDS auto-restarts after 7 days; re-stop job handles it.

### 12.9 Cost-reduction levers (before launch)

| Lever | Saves (calc, Assumption) | Risk | Decision |
|---|---|---|---|
| fck-nat (self-managed NAT instance) instead of managed NAT in nonprod | ≈ $30/mo per nonprod VPC | Ops patching; single point (acceptable nonprod) | Adopt in nonprod |
| Shared nonprod ALB with host-header rules | ≈ $15–20/mo | Shared blast radius inside nonprod | Adopt |
| Stop dev RDS nightly | ≈ $15/mo | 7-day auto-restart | Adopt |
| Graviton (ARM64) Fargate and RDS | ≈ 20 % vs x86 | Build matrix (multi-arch build not needed; ARM only) | Adopt |
| Fargate Spot for worker in nonprod | ≈ 70 % on worker | Interruptions | Nonprod only, later |
| Savings Plans / RIs | 20–30 % steady state | 1-year commitment = owner purchase | Defer until 6 months of stable prod bill |

### 12.10 Observability and ops plumbing

| Item | Service |
|---|---|
| Logs | CloudWatch Logs, JSON, `traceId`, hashed `userId`, PII scrubbed in logback (ADR-039). Retention prod 30 d, nonprod 7 d (ADR-027) |
| Traces | OTel Java agent → ADOT collector (sidecar in api task) → X-Ray; sampling 10 %, 100 % on errors |
| Metrics | Micrometer → OTel → CloudWatch EMF; business KPIs from `events` MVs |
| Alarms | CloudWatch alarms → SNS → Slack/Discord webhook (secret) (ADR-027) |
| Cost | AWS Budgets per account at 50/80/100 % (ADR-045); Cost Anomaly Detection (free) |
| ALB access logs | S3 `kovil-{env}-logs-{suffix}`, 90 d prod (security, see 13.6) |

### 12.11 Mermaid diagrams

```mermaid
flowchart TB
  ORG[AWS Organizations root] --> MGMT[kovil-mgmt<br/>billing · org trail · Budgets]
  ORG --> OUN[OU NonProd]
  ORG --> OUP[OU Prod]
  ORG --> OUS[OU Security<br/>when prod takes payments]
  OUN --> NP[kovil-nonprod<br/>dev · stg · uat]
  OUP --> PR[kovil-prod]
  OUS --> SEC[kovil-security<br/>GuardDuty · Security Hub · audit anchor]
```

```mermaid
flowchart LR
  subgraph Clients
    APP[Customer + seller app<br/>Expo]
    CON[Console PWA]
    WEB[Public web<br/>Next.js]
  end
  APP & CON & WEB --> CF[Cloudflare<br/>DNS · WAF · rate rules · Turnstile]
  CF -->|allowlisted IPs + origin secret| ALB[ALB 443 · ACM]
  subgraph VPC [VPC private subnets]
    ALB --> API[ECS api · ARM64]
    WK[ECS worker · ARM64]
    API --> RDS[(RDS PG 17 · Multi-AZ prod)]
    WK --> RDS
    API --> VK[(Valkey)]
    API --> Q[[SQS queues + DLQ]]
    WK --> Q
    API & WK --> S3[(S3 media · KMS)]
    API & WK --> NAT[NAT]
  end
  NAT --> EXT[Toss · SOLAPI · juso · SES · Expo Push]
  CF -->|ads-usercontent sandbox| ADS[Marketing HTML<br/>separate domain]
```

### 12.12 Challenges to ADRs (Architecture)

- **Challenge to ADR-006 (Valkey trigger):** ADR-024 runs prod with 2 API tasks from day 1, so the ADR-006 trigger (">1 API task needs shared rate limits") is already met at launch. Per-task Caffeine limits double effective limits and break OTP attempt caps (ADR-041). Recommendation: add cache.t4g.micro (Assumption ≈ $12–15/mo, verify) to prod at launch; keep Caffeine as L1 cache.
- **Challenge to ADR-024/ADR-045 (cost):** dev target "≈ $40 idle" cannot hold with a managed NAT (≈ $33/mo) plus a dedicated ALB (≈ $20/mo). Fix with fck-nat + shared nonprod ALB (12.9) or raise the dev target to ≈ $90 (calc).
- **Internal inconsistency (ADR-045):** at-a-glance row 45 says "≤ $450 prod at launch" but the ADR-045 table sums to $400–550 (before any Valkey). Pick one number; this doc uses $350–450 with Valkey and cheaper NAT options unused.
- **Challenge to ADR-020 (NAT per AZ in prod):** two managed NATs ≈ $70/mo idle is the largest fixed prod line after RDS. Keep for prod (availability), but note the cost is driven by AZ count, not traffic.
- **Control Tower timing:** ADR-023 creates `kovil-security` later; Control Tower would create its own Audit/Log Archive accounts. Decide at the trigger, not at bootstrap (12.2).
- **Open question:** does Toss 지급대행 or PG contract require the payout IP/egress to be fixed? If yes, NAT EIPs become a contract item (affects 12.3).

---

## 13. Security Architecture

### 13.1 Scope and trust boundaries

| Zone | Contents | Trust | Crossing rule |
|---|---|---|---|
| Z0 Internet | Customers, sellers, bots, attackers | Untrusted | Only through Cloudflare |
| Z1 Edge | Cloudflare WAF, Pages, Workers, ads-usercontent | Semi-trusted (vendor) | No PII at rest; signed origin requests only |
| Z2 App (ECS private) | API, worker | Trusted (our code) | Authn on every request; deny-by-default |
| Z3 Data (RDS, Valkey, S3) | PII, money, audit | Highest | Only app task roles; TLS; KMS |
| Z4 Vendors | Toss, SOLAPI, juso, SES, Expo Push, Sentry, Cloudflare | Third party | Outbound only through NAT; PII minimized; 국외이전 register (ADR-038) |
| Z5 Staff/Dev | Console users, GitHub, AWS console (break-glass) | High-privilege humans | Passkey/TOTP MFA, step-up for critical, audit everything |
| Z6 Ads sandbox | Partner/staff HTML | Hostile | iframe + separate origin + CSP (13.12) |

### 13.2 Threat model (STRIDE)

| Component | S | T | R | I | D | E | Primary controls | ADR |
|---|---|---|---|---|---|---|---|---|
| Login / passkey | Credential stuffing, phishing | Session tampering | Denies login | Account enumeration | Brute force | Role escalation via token claims | Argon2id, HIBP check, Turnstile, passkeys, ES256 short JWT, server-side role check | 009, 010 |
| Customer API | Forged user ID | Price/amount tamper | Dispute w/o log | IDOR (other user's orders) | Scraping, DoS | Seller endpoints from customer | Server-authoritative amounts, ownership checks in service layer, rate limits, role guards | 004, 018, 031 |
| Payments | Fake webhook | Amount mismatch | Charge disputes | Card data (out of scope) | Webhook floods | Refund abuse | Signature verify, re-fetch by orderId, SAQ-A, idempotency keys, ledger | 031 |
| Payouts | Fake seller bank account | Payout amount | Irreversible payout | Bank account leak | — | Payout approval bypass | Two-step create/approve, step-up >₩5M, 24 h hold on new accounts | 032, 041 |
| Console | Stolen staff session | Config change | Denied changes | Bulk PII export | Job-runner abuse | Self-grant ADMIN | Passkey/TOTP, 8 h/1 h session, critical = DEVELOPER + cooldown, audit | 010, 012, 019 |
| Ads HTML | Partner spoofing another brand | XSS, script injection | Click fraud | Session theft via script | Heavy CSS | Escape from iframe | Sanitizer, sandbox, separate origin, CSP | 035 |
| Media upload | Malicious file | Re-encode bypass | — | EXIF GPS leak | Huge uploads | Polyglot file | Presigned PUT with size/type cap, server re-encode, EXIF strip | 009-table, 008 |
| Vendors | Compromised vendor API | Forged vendor response | — | Vendor breach | Vendor outage | — | Least-data sharing, timeouts, circuit breaker, circuit state in logs | 038 |
| Supply chain | Malicious dependency | Tampered image | Unsigned release | Secrets in build | Build outage | Actions token abuse | Pinned SHAs, Cosign, SBOM, OIDC, gitleaks | 026 |
| Audit log | — | Log edit | Hidden actions | — | Log flooding | — | Append-only trigger, hash chain, anchored checkpoints (13.5) | 041 |

### 13.3 Authentication

| Actor | Primary | Second factor | Session / token | Recovery |
|---|---|---|---|---|
| Customer (KR phone) | SOLAPI OTP (6 digits, 5 min, 5 attempts, HMAC-hashed) | Optional passkey | Access JWT ES256 15 min; refresh opaque 30 d rotating; reuse ⇒ family revoke | OTP to phone; no security questions |
| Customer (foreigner, no KR phone) | Email + password or passkey; email OTP | Passkey | As above | Email OTP; ARC/passport eKYC for L2 (ADR-017) |
| Customer (social, E24) | OIDC: Kakao, Naver, Google, Apple (Sign in with Apple when others offered on iOS) | — | Same token model; social ID bound to account; no auto-merge on email match without re-auth | Re-auth with primary factor |
| Seller | Customer login | Step-up passkey for payout destination change and settlement views | Seller grant is a capability, not a login | Support via L2 KYC |
| Staff (STAFF/ADMIN) | Passkey first | TOTP fallback; mandatory MFA | 8 h absolute / 1 h idle (ADR-010) | Two-admin recovery is impossible (solo owner): recovery codes in offline vault + DEVELOPER break-glass |
| Developer | Passkey (hardware key only for one account, ADR-019) | TOTP | 8 h / 1 h, step-up for critical | Break-glass account kept offline |
| Service ↔ service | IAM role (ECS task role) | — | Short-lived STS creds | — |
| Vendor webhooks | HMAC/signature verification per vendor | — | — | Re-fetch from vendor API |
| CI/CD | GitHub OIDC → AWS role per env | Environment approval for prod/infra | 1 h STS | — |

Passkeys: WebAuthn RP ID = `api.<domain>` for customer; `console.<domain>` for staff. Assumption: Spring Security passkey support is available on the Boot 4.2 baseline; otherwise use a vetted WebAuthn library (e.g. Yubico java-webauthn-server, Assumption: license Apache-2.0, verify).

Password policy: min 10 chars, no composition rules, HIBP k-anonymity check (Assumption: free), Argon2id m=19 MiB t=2 p=1 (ADR-039).

### 13.4 Authorization: RBAC + ABAC

Decision: RBAC for coarse roles; ABAC attributes for row-level and amount-level checks. No OPA at launch (ADR-018 rejected it: ops cost).

Role hierarchy rule (binding):
1. Hierarchy `DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER` governs **management actions only** (grant, revoke, edit, approve-on-behalf). Actor may manage a target only if `rank(actor) > rank(target)`, plus the explicit exceptions below.
2. Permissions are **explicit per role** in `role_permission`. No implicit inheritance: a permission never flows down the hierarchy by itself. Reason: prevents accidental grants when a role is added.
3. Exceptions: nobody edits own roles; ADMIN cannot grant ADMIN or DEVELOPER; `setting:critical:write` = DEVELOPER only (ADR-019).
4. SELLER is an additive grant on a CUSTOMER account; a seller can also be STAFF (separate account, not the same login).

ABAC attribute set (checked in service layer, not controller):

| Attribute | Example rule |
|---|---|
| Resource owner | `seller:product:write` only where `product.seller_id` = actor's seller grant |
| Amount | `payout:approve` ADMIN ≤ ₩5M (A11); above needs step-up |
| Step-up freshness | `setting:critical:*`, payout approve > ₩5M, refund over limit: passkey auth ≤ 5 min |
| Environment | Critical writes allowed only from console origin + passkey |
| IP allowlist | Optional per staff role (ADR-010), stored in `staff_ip_allowlist` |
| Tenant/partner | Partner campaigns see only their `campaign.partner_id` |

Implementation: `@PreAuthorize("hasPermission(#id, 'order', 'read')")` backed by one `PermissionEvaluator`; deny by default in Spring Security filter chain; route-level role guards in console (UX only). Tests: ArchUnit rule that every controller method has an authorization annotation; integration test matrix role × endpoint (Testcontainers).

### 13.5 Audit log design

| Property | Design |
|---|---|
| Scope | Every privileged write (ADR-012), every auth event (login, MFA change, role change, critical setting), every payout/refund action, every audit read |
| Schema | `audit_log(seq bigint identity, id uuidv7, occurred_at timestamptz, actor_id, actor_role, action, target_type, target_id, request_id, ip_hash, ip_truncated, ua_hash, before_json, after_json, prev_hash bytea, row_hash bytea)` partitioned monthly |
| Content | `before/after` store changed fields only; PII fields masked or as field-level ciphertext ids; no secrets |
| Append-only | App role has `INSERT` only. Trigger rejects `UPDATE`/`DELETE`, except one-time fill of `prev_hash`/`row_hash` when both are NULL |
| Hash chain | Chainer job (worker, ≤5 min lag) sets `prev_hash = row_hash(seq-1)` and `row_hash = SHA-256(canonical_json(row) ‖ prev_hash)`. Chain is by `seq` order, so no inline serialization point on hot writes |
| Anchor | Daily at 00:10 KST: `audit_checkpoint(day, last_seq, chain_hash)` signed with KMS asymmetric key (ECDSA P-256), exported to S3 anchor bucket in `kovil-security` with Object Lock compliance mode (Assumption: 5-year retention; legal review) |
| Verify | Nightly verifier recomputes last 7 days from the anchor; mismatch ⇒ SEV-1 alert |
| Retention | Hot: 13 months in PG; then detach partition → Parquet in anchor-adjacent bucket (Assumption) |
| Access | `audit:read` (ADMIN read, DEVELOPER full, ADR-012); audit reads are themselves audited |
| Alerts | Critical actions publish `CriticalSettingChanged`, `PayoutApproved`, `RoleGranted` events to Slack/Discord (ADR-019) |

Assumption: 1 monthly partition ≈ 1–5 M rows at launch volumes (calc: 10k staff/admin actions/mo + auth events 50k/mo); size fine.

### 13.6 IP monitoring

| Signal | Source | Use | Retention |
|---|---|---|---|
| Client IP per request | Cloudflare `CF-Connecting-IP`; ALB access logs | Rate limits, impossible travel, IP reputation | ALB logs 90 d (prod), app: IP stored as keyed HMAC after 30 d |
| Country | Cloudflare `CF-IPCountry` | Risk score, SMS country allowlist | Aggregated |
| Threat score | Cloudflare bot/threat score header | Block/challenge at high score | Not stored beyond request |
| Auth events | `audit_log` (ip_hash, ip_truncated) | ATO detection | 13 months |
| Anomaly | Worker job: impossible travel (500 km/10 min, ADR-041), new ASN for account, >N accounts/IP/day | Step-up or session revoke | Alerts retained 1 year |

Assumption: full raw IP is personal data under PIPA; store truncated (/24 IPv4, /48 IPv6) in app DB, raw only in ALB/Cloudflare logs with 90-day retention. Legal basis: legitimate interest for security; verify with adviser. Cloudflare Logpush plan entitlement is UNVERIFIED on Pro; fallback = ALB logs + app logs.

### 13.7 Rate limiting layers

| Layer | Mechanism | Key | Example limits (Assumption, tune with data) |
|---|---|---|---|
| L1 Edge | Cloudflare rate rules | IP + path | Login 30/min/IP; signup 5/h/IP; search 120/min/IP; `/v1/**` 600/min/IP |
| L2 App | Bucket4j, Caffeine L1 → Valkey shared (12.12) | IP, account, phone, endpoint | Login 10 fails/15 min/account → 15 min lock; OTP send 3/10 min/phone, 10/h/IP; verify 5 attempts/code |
| L3 App business | Counters in DB (idempotent) | Account/seller | Order create 20/min/account; payment confirm 5/min/orderId; payout create 5/day/account; ADMIN payout approve 50/day |
| L4 Autoscale | ECS max task count, AWS Budgets | Account | Caps billing-DoS exposure; alert at 80 % of budget |
| Webhook | Signature gate (no rate limit), body ≤64 KB | Source | 200 ack ≤10 s (T§1) |

Responses: 429 with `Retry-After`; RFC 9457 body with code `RATE_LIMITED`; no account existence leak on login/OTP.

### 13.8 Encryption

| Scope | Mechanism | Key |
|---|---|---|
| At rest — RDS, EBS (Fargate ephemeral), backups, S3 media/logs/audit | KMS CMK per env (`kovil/{env}` alias); AWS Backup vault encrypted | KMS CMK, annual rotation |
| In transit — client ↔ Cloudflare | TLS 1.2+ (1.3 preferred) | Cloudflare-managed cert |
| In transit — Cloudflare ↔ ALB | TLS Full (strict), ACM cert | ACM |
| In transit — ALB ↔ ECS, ECS ↔ RDS/Valkey/SQS | TLS for RDS (`verify-full`), Valkey TLS, SQS/S3 over TLS endpoints; ALB→ECS HTTP inside private subnets (Assumption: acceptable; upgrade to TLS if ALB mTLS adopted) | RDS CA |
| Field-level PII | AES-256-GCM envelope: per-record DEK wrapped by KMS CMK; AAD = table + column + row id; DEK cache 5 min in memory | KMS CMK per env |
| Lookup | Blind index HMAC-SHA256 for phone, email (ADR-039) | Separate HMAC key in Secrets Manager |
| Passwords | Argon2id | n/a |

Field-level scope (encrypted): name, phone, email, address lines, bank account, seller tax IDs (사업자등록번호), foreign registration no. (only if vendor requires). Never stored: card data, RRN (ADR-017, ADR-039).

Key rotation: KMS auto-rotate yearly; envelope re-wrap job when DEK versions change; HMAC key rotation requires dual-index window (Assumption: 30 days).

Cost (calc): each KMS CMK ≈ $1/mo; Secrets Manager ≈ $0.40/secret/mo (list); ~20 secrets/env ⇒ ≈ $8/env/mo.

### 13.9 Secrets management

| Item | Rule |
|---|---|
| Store | AWS Secrets Manager `kovil/{env}/{name}` (ADR-026) |
| Read | Once at startup into typed config; validated (format, prefix); app refuses to start if missing |
| Environment guard | Toss key prefix must match env: `test_sk`/`test_gsk` for local/dev/stg/uat, live for prod only; mismatch ⇒ start failure (T§1: mixing keys ⇒ INVALID_API_KEY) |
| Rotation | RDS managed (30 d); Toss/SOLAPI/juso manual with calendar in `06-operations.md`; rotation of compromised secret bypasses 24 h cooldown (ADR-019) |
| CI secrets | GitHub Secrets only for non-AWS items; AWS via OIDC (no keys) |
| Local | `.env.example` only; `.env` gitignored; local secrets are fakes |
| Scanning | gitleaks pre-commit (lefthook) + CI + GitHub push protection |
| Logging | Logback PII/secret scrubber; Sentry `beforeSend` scrubber |

### 13.10 Fraud, abuse, account takeover (ATO)

| Scenario | Signal | Control | Stage |
|---|---|---|---|
| Credential stuffing | Many accounts from one IP/ASN; failure spike | Turnstile after 3 fails; per-IP limits; HIBP check | Launch |
| SMS OTP pumping (toll fraud) | OTP send to many new numbers, foreign prefixes | Send limits per phone/IP; country allowlist; Turnstile; daily SOLAPI spend cap | Launch (critical: cost + abuse) |
| ATO via phone change | Phone change then payout destination change | Phone change needs passkey/OTP on old phone; 24 h hold on payout destination; notify old email | Launch |
| Password reset abuse | Reset bursts | Reset token 15 min, one-time, same response shape | Launch |
| Card testing | Many small orders, failed payments per card BIN | Velocity per account/IP/device; Toss results; manual review queue | Launch |
| Referral fraud (E-epic) | Self-referral, device farms | Device fingerprint (Assumption: first-party only), payout hold | Growth |
| Seller fraud | Fake identity, fake products | L2 eKYC before payout; product review; brand claims check | Launch (L2 blocked on vendor contract) |
| Payout fraud | New account payout, bank change | 24 h hold + ADMIN approval (ADR-041); step-up >₩5M | Launch |
| Return/refund abuse | Repeated refunds per account | Refund rules table; threshold → manual review | Launch |
| Promo abuse | Multi-accounts on coupons | One-per-account, one-per-phone-hash | Growth |
| Ad click fraud | Click bursts, bot UA | Cloudflare bot score; click dedupe per user/day | Ads epic |

Fraud rules live in `fraud_rule` table (no ML until data exists, ADR-041). Each rule has an owner, an expiry, and a kill switch (ADR-028).

### 13.11 Payment security

| Item | Control |
|---|---|
| PCI scope | SAQ-A: card data entered only in Toss SDK/hosted page; server never receives PAN (ADR-031) |
| Amount integrity | Amount from DB; client amount ignored; confirm compares to DB before calling Toss |
| Webhook | Verify `tosspayments-webhook-signature`; re-fetch by orderId before any state change; dedupe key UNVERIFIED (fallback `paymentKey+status+timestamp`, ADR-004) |
| Idempotency | `Idempotency-Key` on order/payment/payout/refund POST, stored ≥15 days (ADR-004, rev.1); Toss `Idempotency-Key` UUID v4 up to 300 chars, 15 days (T§1) |
| Ledger | Double-entry, balanced per `journal_id` (deferred constraint trigger, ADR-003) |
| Payouts | Irreversible: two-step create/approve; batch ≤100; idempotent per seller-period |
| Logs | Never log payment key, billing key, card fields |
| Billing (subscriptions) | Domestic cards only (T§1); out of MVP |
| Refunds | Partial refunds recorded as new ledger entries; over-limit requires step-up |

### 13.12 Sandboxing marketing HTML (ads and campaign pages)

Threat: partner or staff HTML = hostile code (ADR-035). Layered controls (extends ADR-035):

| Layer | Control | Detail |
|---|---|---|
| Ingest | Parse with a vetted allowlist sanitizer (Assumption: OWASP Java HTML Sanitizer, Apache-2.0, verify) | Tags, attributes, CSS properties allowlist; strip `on*`, `javascript:`, `data:` except image MIME allowlist |
| Ingest | CSS check | Reject `url()` to hosts other than `media.<domain>`; reject `@import`, `expression()`, `behavior`, `-moz-binding` |
| Ingest | Size and shape | ≤200 KB; ≤2,000 elements; no `<form>`, `<iframe>`, `<object>`, `<embed>`, `<meta refresh>`, `<base>` |
| Ingest | Link safety | `target=_blank` gets `rel="noopener noreferrer"`; links only to allowlisted domains or flagged for review |
| Review | Staff review queue | Automated scan report attached; publish requires a second reviewer account. Solo owner: self-review is the only option; record each self-approved publish as an audit event (Assumption: accepted limitation, see 14.7) |
| Storage | Immutable versions | `ad_creative` versioned; published version is content-hashed |
| Serve | Origin | `ads-usercontent.<domain>`, separate eTLD+1, no cookies, no localStorage |
| Serve | iframe | `<iframe sandbox="allow-popups allow-popups-to-escape-sandbox">` (no `allow-scripts`, no `allow-same-origin`) |
| Serve | CSP | `default-src 'none'; img-src https://media.<domain>; style-src 'unsafe-inline'; font-src https://fonts.<domain>; frame-ancestors https://<domain>` |
| Serve | Headers | `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `Permissions-Policy` all off |
| Bridge | postMessage | Host accepts only `{impression, click, height}`; checks `event.origin` against the creative's frame origin |
| Tracking | Pixel endpoint | First-party, PII-free, rate-limited |
| Tests | CI | XSS corpus (OWASP cheat-sheet payloads) fed to sanitizer; Playwright test that a sandboxed creative cannot read parent cookies, `localStorage`, or DOM |

Addition beyond ADR-035: `frame-ancestors` (without it any origin can frame the creative; main site must be allowed explicitly). Rejected per ADR-035: scripts, Shadow DOM.

Preferred path (ADR-007): campaign landings as structured blocks (no raw HTML); raw HTML only for partner banners that cannot be expressed as blocks.

### 13.13 DDoS and abuse at the edge

| Threat | Layer | Control |
|---|---|---|
| L3/L4 volumetric | Cloudflare (unmetered mitigation on Pro, Assumption); Shield Standard | Origin hidden behind allowlisted IPs |
| L7 HTTP flood | Cloudflare WAF + rate rules + Bot Fight Mode | Challenge then block |
| Origin bypass | ALB SG + origin secret / mTLS (12.6) | Direct-to-ALB requests dropped |
| Billing DoS (autoscale) | ECS max task count, AWS Budgets 80 % alarm | Cost circuit breaker (owner action to raise) |
| Cache busting | Cache rules ignore query strings on public pages except allowlist | |
| Runbook | `06-operations.md` | Enable "I'm under attack" mode, raise Turnstile, freeze signup |

### 13.14 Public repo hygiene

| Item | Rule |
|---|---|
| Secrets | None in repo, history, issues, PRs, Actions logs; gitleaks + GitHub secret scanning with push protection |
| Config | `.env.example` only; tfvars contain non-secret values; account IDs not hardcoded in public docs (Assumption: acceptable but avoid) |
| Data | Fixtures are synthetic; no real customer, seller or staff data in issues or fixtures; staging data masked (ADR-024) |
| Security reports | `SECURITY.md` with private advisory link; no public issues for vulnerabilities |
| Forks and PRs | Actions: `pull_request` (not `pull_request_target`) for untrusted code; no secrets in fork PR workflows |
| Leaks | Rotate first, then purge history with `git filter-repo`, then notify; runbook in `06-operations.md` |
| Licensing | Repo license decided by owner (open issue) |
| Public Actions minutes | Assumption: standard GitHub-hosted runners are free for public repos; verify before relying on it |

### 13.15 Supply chain

| Control | Tool | Gate |
|---|---|---|
| Pinned actions | SHA-pinned; Dependabot updates | CI check |
| Dependency review | `actions/dependency-review-action` | PR blocks on high/critical |
| SAST | CodeQL (java, js/ts, actions) | PR |
| Secrets | gitleaks | Pre-commit + CI |
| Container scan | Trivy on image + ECR scan | Build fails on critical with fix |
| Image signing | Cosign keyless with GitHub OIDC; verify in deploy | Deploy refuses unsigned digest |
| SBOM | CycloneDX (Gradle plugin + pnpm) | Attached on release |
| Provenance | GitHub build provenance attestations (Assumption: SLSA L2 achievable; verify) | Release |
| Base image | Distroless Java 21 pinned by digest | Dependabot for base digest |
| Lockfiles | Gradle dependency locking; `pnpm-lock.yaml` | CI `--frozen-lockfile` |
| Mobile | EAS builds; native module review (ADR-042) | Release |

### 13.16 Compliance map

| Requirement | Source | Control | ADR | Status |
|---|---|---|---|---|
| No RRN storage; non-RRN signup | PIPA art. 24-2 | No RRN field; L0–L2 tiers | 017, 039 | Designed |
| Cross-border transfer (remote access counts) | PIPA art. 28-8 (effective 2026-09-11) | Single region; vendor register; disclosure | 038 | Designed; register `docs/compliance/` future |
| Safeguards (access control, encryption, logs) | PIPA art. 29 + enforcement decree | RBAC, KMS, audit, 13-month log retention | 012, 039, 041 | Designed |
| Breach notification | PIPA art. 34 | Runbook; notify subjects and PIPC (Assumption: 72 h window per current decree, verify) | — | Runbook pending (`06-operations.md`) |
| Privacy policy / consent | PIPA art. 30, 15 | Consent registry | 034 | Designed |
| Ad-message night limit | 정보통신망법 | Quiet hours 21:00–08:00 | 034 | Assumption: window to verify (A8) |
| Seller identity display pre-checkout | E-commerce Act art. 20 (effective 2026-07-21) | `seller_identity` block | 033 | Required now |
| Platform fairness (공정화법) | Proposed, not confirmed | 15/7/30-day notice clauses in seller contract template | 033 | Watch |
| Payout timing | E-commerce amendment (2026-09-17 passed) | D+20 design for intermediary flows | 032 | Designed |
| Electronic financial transactions | 전자금융거래법 | Assumption: not triggered while PG holds funds and KOVIL does not hold e-money; adviser to confirm for the ledger and payout model | 032 | Adviser review |
| Cash receipt / tax invoice | 소득세법/부가세법 | Agency model via PG | 033 | Adviser review (blocker) |
| ISMS-P | KISA | Below mandatory threshold at launch (Assumption); voluntary later for enterprise sales; control mapping: 3 domains (management system, protection measures, personal-data lifecycle) | 033 | Re-check at thresholds |

### 13.17 Security milestones

| Gate | Blocks | Owner action |
|---|---|---|
| Passkey + MFA for staff | Console launch | None |
| Audit hash chain + anchor | Prod with payouts | Security account (ADR-023) |
| Pen test (external, paid) | Prod launch with live payments | Owner purchase; Assumption: after M-launch, budget decision in `05-roadmap.md` |
| Tax adviser sign-off | Settlement launch | Owner engages adviser |

### 13.18 Challenges to ADRs (Security)

- **Challenge to ADR-041 (hash chain "nice to have"):** a tamper-evident audit log is cheap (chainer job + anchor object); promote to required for payouts, role changes and critical settings. Otherwise ADR-019 "alert on every change" is only as trustworthy as the DB.
- **Challenge to ADR-035 (CSP):** missing `frame-ancestors`; add explicitly (13.12).
- **Challenge to ADR-019 (solo break-glass):** a second DEVELOPER account held by the same person is not an independent approver. Accept as a mitigation, not a control; the 24 h cooldown plus alerts is the real control.
- **Open question:** Toss webhook dedupe header and retry-proof behavior (T§1 UNVERIFIED). Confirm before the payment module is built.
- **Open question:** whether Cloudflare Pro includes Logpush and unmetered DDoS mitigation as assumed (13.6, 13.13).

---

## 14. Repository Structure

### 14.1 Principles

| Rule | Reason |
|---|---|
| One repo, one `main`, trunk-based with short branches (ADR-008, ADR-025) | Solo founder; cross-cutting API + app changes land atomically |
| Each top-level dir has one owner area (CODEOWNERS) and one README | Navigation for future contributors |
| Generated code is committed only when consumers need it offline (`packages/api`) and is verified in CI (`git diff --exit-code`) | Drift control |
| No `apps/*` imports from another app; shared code only via `packages/*` | Keeps app builds independent |
| Backend module boundaries = Spring Modulith packages (ADR-001) | Enforced by tests, not folders alone |

### 14.2 Top-level tree

```
kovil/
├── README.md                    Product + quickstart (links to docs/)
├── CONTRIBUTING.md              Branch, commit, PR rules (this doc, section 14.6)
├── SECURITY.md                  Private vuln reporting; supported versions
├── LICENSE                      Owner decision (open item, 13.14)
├── CODEOWNERS                   Also in .github/ (GitHub reads either)
├── package.json                 pnpm root scripts (turbo, format, lint)
├── pnpm-workspace.yaml          apps/*, packages/*
├── pnpm-lock.yaml               Committed
├── turbo.json                   Pipeline graph, cache inputs
├── tsconfig.base.json           Shared TS strict config (or in packages/config)
├── lefthook.yml                 Pre-commit: gitleaks, spotless, prettier, commitlint
├── commitlint.config.cjs        Conventional commits
├── .node-version                Node 22 LTS (Assumption)
├── .nvmrc                       Same value
├── .editorconfig
├── .gitignore                   Includes .env, *.tfstate, build outputs
├── .env.example                 Variable names only, fake values
├── .gitattributes               LF normalization; binary media
│
├── backend/                     Java 21, Spring Boot 4.2, Gradle Kotlin DSL (ADR-002, ADR-008)
│   ├── settings.gradle.kts
│   ├── build.gradle.kts         Root: toolchain 21, Spotless, JaCoCo, Error Prone
│   ├── gradle/libs.versions.toml  Version catalog (single pin point)
│   ├── gradlew, gradlew.bat
│   ├── kovil-app/               The one deployable (api + worker profiles)
│   │   └── src/main/java/com/kovil/
│   │       ├── KovilApplication.java
│   │       ├── auth/{api,internal}/
│   │       ├── user/  seller/  catalog/  search/  cart/  order/
│   │       ├── payment/  settlement/  address/  review/  promo/
│   │       ├── ads/  notify/  content/  ai/  audit/  admin/  system/
│   │       ├── integration/{toss,solapi,juso}/
│   │       └── shared/          Ids (UUIDv7), money (KRW long), errors, crypto, web filters (no business logic)
│   │   └── src/main/resources/
│   │       ├── application.yml  application-{dev,stg,uat,prod,worker}.yml
│   │       └── db/migration/    V1__…V6__ (copied from prior art), V7+ new (ADR-003)
│   │   └── src/test/java/com/kovil/
│   │       ├── ModulithTest.java        Modulith verify()
│   │       ├── ArchitectureTest.java    ArchUnit (module boundaries, controllers must authorize)
│   │       └── <module>/…               Unit + slice tests
│   ├── kovil-testing/           Testcontainers base classes, fixtures builders, WebAuthn/OTP test helpers
│   ├── openapi/                 springdoc output (committed) for oasdiff only (see 14.5 note)
│   └── Dockerfile               Multi-stage → distroless, ARM64 (ADR-020)
│
├── apps/
│   ├── customer/                Expo SDK 58, Expo Router (ADR-005, ADR-011)
│   │   ├── app.config.ts       Bundle IDs, deep link schemes, EAS profiles
│   │   ├── eas.json            dev / preview / production profiles
│   │   ├── app/                Expo Router routes
│   │   │   ├── (shop)/         Public + customer routes
│   │   │   ├── (seller)/       Route group, requires SELLER; lazy-imported chunks
│   │   │   └── _layout.tsx
│   │   ├── src/                Feature folders: auth, cart, orders, seller-*, i18n glue
│   │   ├── modules/            Expo Modules API native code (Swift/Kotlin; Java only if vendor SDK needs it) (ADR-042)
│   │   │   └── kyc-android/    Example slot for eKYC SDK (not built until vendor contract)
│   │   └── assets/             Icons, splash (generated from one master)
│   ├── console/                Vite + React 19 SPA, TanStack Router/Query, PWA (ADR-006)
│   │   ├── index.html
│   │   ├── vite.config.ts      PWA plugin, manifest
│   │   └── src/                routes/ (role-guarded), features/, api/ (from packages/api)
│   └── web/                    Next.js App Router public site, OpenNext on Cloudflare (ADR-007)
│       ├── app/[locale]/       blog, news, landing, product, category
│       ├── public/             apple-app-site-association, assetlinks.json (ADR-043), robots.txt
│       └── open-next.config.ts
│
├── packages/
│   ├── ui/                     "Kovil Glass" primitives (GlassCard, GlassSheet, GlassTile, Price, Button, Chip); web + RN
│   │   ├── tokens.json         Single source of design tokens (ADR-030)
│   │   └── style-dictionary.config.mjs  → CSS vars + RN theme
│   ├── i18n/                   21 locales (ADR-029)
│   │   ├── locales/{ko,en,zh-Hans,…}.json
│   │   └── src/                ICU helpers, KRW/date formatters, RTL utils
│   ├── api/                    Generated TS client from OpenAPI (ADR-004)
│   │   ├── openapi.yaml        Contract source of truth (OpenAPI 3.1, contract-first)
│   │   └── src/                Generated; CI verifies no drift
│   └── config/                 Shared ESLint (flat), Prettier, tsconfig presets
│
├── infra/
│   └── terraform/
│       ├── modules/            network, ecs-service, rds-postgres, s3-bucket, sqs-queue, edge-cloudflare, ci-oidc, budgets (ADR-022)
│       ├── bootstrap/          Mgmt-account state bucket, OIDC provider (run once, owner gate)
│       └── envs/
│           ├── dev/            main.tf, backend.tf, dev.tfvars
│           ├── stg/
│           ├── uat/            Workspace-based, created per RC
│           └── prod/
│
├── compose/                    Local stack: compose.yaml (Postgres 17, MinIO, Valkey, ElasticMQ, mocks, Mailpit)
├── mocks/                      Toss, SOLAPI, juso fixture servers (local + contract tests)
├── e2e/                        Playwright cross-app flows (console, web, sandbox escape tests)
├── scripts/                    Repo-level helper scripts (bash/pwsh-neutral where possible); no business logic
├── docs/                       00-decisions.md (binding), 01–08 series, ops runbooks (06), compliance register (future)
│
└── .github/
    ├── workflows/
    │   ├── ci.yml              PR: lint, unit, ArchUnit, Testcontainers, OpenAPI diff, CodeQL, gitleaks, dep-review
    │   ├── build.yml           main: image, Trivy, Cosign, ECR push, SBOM
    │   ├── deploy-dev.yml      on main
    │   ├── deploy-stg.yml      on release tag
    │   ├── deploy-prod.yml     release tag + `prod` env approval
    │   ├── infra-plan.yml      terraform plan on PR, posted as comment
    │   ├── infra-apply.yml     `infrastructure` env approval
    │   ├── web-deploy.yml      Cloudflare Pages / Workers
    │   ├── mobile-release.yml  EAS build/submit (manual dispatch)
    │   ├── dr-restore-drill.yml  Quarterly (ADR-040)
    │   └── scheduled-hygiene.yml  Stop/start dev, stale branch sweep, secret expiry reminders
    ├── ISSUE_TEMPLATE/         bug, feature, seller-request, partner-campaign, incident, security (redirects to SECURITY.md)
    ├── PULL_REQUEST_TEMPLATE.md
    ├── CODEOWNERS
    ├── dependabot.yml          gradle, npm/pnpm, github-actions, docker, terraform
    └── labels.yml              Synced by workflow (see 14.7)
```

### 14.3 Tooling

| Area | Tool | Version rule | Note |
|---|---|---|---|
| Java | JDK 21 LTS (Temurin/Corretto, Assumption) | Toolchain in build | Java 25 evaluated after Boot 4.2 baseline (ADR-002) |
| Build (Java) | Gradle Kotlin DSL, version catalog | Wrapper committed | |
| Java quality | Spotless (google-java-format), Error Prone, JaCoCo (≥80 % on order, payment, settlement, auth; ADR-002), ArchUnit, Modulith verify | CI | |
| API contract | springdoc (dev-time export) + `packages/api/openapi.yaml` contract | oasdiff in CI blocks breaking `/v1` changes (ADR-004) | See note 14.5 |
| DB | Flyway, Testcontainers PostgreSQL 17 | Migrations forward-only | |
| JS package manager | pnpm (Assumption: pnpm 10) | `packageManager` field pinned | ADR-008 |
| JS orchestration | Turborepo | Remote cache = GitHub Actions cache + local at MVP (ADR-008) | Vercel remote cache = third party, deferred |
| TS | TypeScript strict, `noUncheckedIndexedAccess` | Shared config | |
| Lint/format | ESLint flat config, Prettier | `packages/config` | |
| Tests (JS) | Vitest (unit), Testing Library (components), Playwright (e2e) | | |
| Mobile | Expo SDK 58, EAS Build/Submit/Update | `npx expo install expo@^58.0.0 --fix` (T§6) | |
| Design tokens | Style Dictionary | | ADR-030 |
| Git hooks | lefthook (Assumption: no Node dependency needed for Go binary) | | gitleaks, spotless, prettier, commitlint |
| Commits | commitlint, conventional commits | `<type>: <description>` (rules/00-core) | |
| Infra | Terraform ≥1.10 (S3 native lock), tflint, checkov (Assumption) | | ADR-022 |
| Containers | Docker Buildx, ARM64 | | ADR-020 |
| Security scanners | CodeQL, gitleaks, Trivy, Dependabot, dependency-review, Cosign | | ADR-026 |

Per-directory rules:
- `backend/` owns `com.kovil.*` only; `payment/`, `settlement/`, `auth/` require security review in PR (ADR-041).
- `apps/*` depends on `packages/*` and `packages/api` only.
- `infra/terraform/envs/*` may not contain resources not in a module (no ad-hoc resources).
- `docs/` is text only; no generated binaries.

### 14.4 Build and pipeline graph (Turborepo)

| Task | Depends on | Outputs cached | Runs on |
|---|---|---|---|
| `packages/ui#build` | — | `dist/` (tokens) | All |
| `packages/api#gen` | `openapi.yaml` | `src/` | All |
| `packages/i18n#check` | locales | — | All (missing keys fail) |
| `apps/customer#build` | `ui`, `i18n`, `api` | Expo export | PR affected |
| `apps/console#build` | `ui`, `i18n`, `api` | `dist/` | PR affected |
| `apps/web#build` | `ui`, `i18n` | `.open-next/` | PR affected |
| `backend` | Gradle task graph (separate, invoked by `ci.yml`) | Gradle build cache | PR path filter `backend/**` |

Affected builds: Turborepo `--filter=...[origin/main]`. Gradle runs separately because Turborepo caching is not needed for Java with Gradle's own build cache.

### 14.5 Note: contract-first vs code-first (ADR-004 vs ADR-002)

Conflict: ADR at-a-glance row 10 and ADR-004 say OpenAPI 3.1 contract-first (spec in repo, client generated). ADR-002 says springdoc generates the spec from code. Both cannot be the source of truth. Resolution in this layout: `packages/api/openapi.yaml` is authored first and is the source of truth; backend implements it (contract tests against the spec); springdoc output is generated only for dev and diffed against the contract in CI to catch drift. Record as Challenge to ADR-002 (see 14.9).

### 14.6 Conventions

| Thing | Rule | Example (ADR naming table) |
|---|---|---|
| Branch | `feat/`, `fix/`, `chore/`, `docs/`, `ci/` + kebab | `feat/seller-payouts` |
| Commit | Conventional commits, subject ≤72 chars, body for why | `feat(order): reserve stock on create` |
| PR | Squash merge; title = conventional commit; diff vs full base range (rules/00-core) | |
| Release tag | `v{major}.{minor}.{patch}` for backend+web; mobile versioned by EAS build number | `v1.4.0` |
| Migration | `V{n}__{snake}.sql`, never edit applied | `V7__ledger_entries.sql` |
| Java | Packages `com.kovil.{module}`, suffixes `*Controller`, `*Service`, `*Repository` (JdbcClient), `*Event` | `OrderCreatedEvent` |
| TS | kebab-case files, PascalCase components | `glass-card.tsx` → `GlassCard` |
| i18n key | dot namespace, camel segments | `checkout.payButton` |
| Feature flag | `area.feature` | `ads.sponsored_labels` |
| Permission | `domain:action[:scope]` | `setting:critical:write` |
| Env | `dev`, `stg`, `uat`, `prod` | `kovil-prod` |
| Terraform | `kovil-{env}-{component}` resources; module per concern | `kovil-prod-api` |
| Secrets | `kovil/{env}/{name}` | `kovil/prod/toss-secret` |
| Issues | Labels `area:*`, `type:*`, `prio:P0–P3`, `owner-gate` | `owner-gate` for paid/legal blockers |
| Milestones | `M{n}-{theme}` | `M1-commerce-mvp` |

### 14.7 GitHub setup (ops center)

| Item | Setting |
|---|---|
| Visibility | Public (owner decision recorded; secret hygiene in 13.14) |
| Default branch | `main`, linear history, squash merge only |
| Branch protection / ruleset `main` | Require PR; required checks: `ci`, `codeql`, `gitleaks`, `dependency-review`, `openapi-diff`; block force push and deletion; require branch up to date |
| Required approvals | Set to 0 for owner (GitHub does not count self-approval). Assumption: owner accepts that the CI + gate model replaces second-person review; recorded as a known limitation |
| Tag ruleset `v*` | Only maintainers create; no deletion |
| Environments | `dev` (none), `stg` (none), `uat` (none), `prod` (required reviewer = owner, self-review allowed, Assumption), `infrastructure` (required reviewer = owner) |
| Environment secrets | Non-secret config only (env names, role ARNs); runtime secrets stay in AWS |
| Actions | Permissions default `contents: read`; OIDC per job; pinned SHAs; `pull_request` for forks |
| Dependabot | Weekly for gradle, npm, github-actions, docker, terraform; grouped minor/patch |
| Code scanning | CodeQL default + custom queries later |
| Projects | One GitHub Project (`KOVIL`); fields: Milestone, Area, Priority, Owner-gate; views by milestone and by area (details in `05-roadmap.md`) |
| Labels | Synced from `.github/labels.yml` (no manual drift) |
| Discussions | Off at launch |
| Wiki | Off (docs live in `docs/`) |

### 14.8 CODEOWNERS

```
*                     @founder
/backend/**/payment/  @founder
/backend/**/settlement/ @founder
/backend/**/auth/     @founder
/infra/**             @founder
/.github/**           @founder
/packages/api/**      @founder
/apps/customer/modules/** @founder
```
Assumption: `@founder` is the owner's GitHub login placeholder; replace at bootstrap. Review requirement is advisory for the solo owner (14.7); the CODEOWNERS file mainly documents review scope for future contributors and triggers notifications.

### 14.9 Challenges to ADRs (Repository)

- **Challenge to ADR-002 (code-first vs contract-first OpenAPI):** see 14.5. Pick contract-first; springdoc only as drift check.
- **Challenge to ADR-008 (Turborepo + Gradle split):** keeping Java outside Turborepo is correct; the ADR's "pnpm + Turborepo" covers JS only. State this explicitly in `docs/` to avoid a future Turbo-for-Gradle attempt.
- **Challenge to ADR-006/ADR-005 (repo layout):** `apps/customer/modules/` (Expo native modules, ADR-042) is not in ADR-008's tree; added here.
- **Prior art migration:** `kv-merge` migrations V1–V6 are copied unchanged as the baseline (never edit applied migrations); new work starts at V7. Assumption: prior V1–V6 are compatible with the new Modulith package layout (no class references).
- **Open question:** repo license (13.14). Open question: public visibility and the Actions minutes assumption (13.14).

---

## Challenges and open items (cross-section summary)

| # | Item | Type | Ref |
|---|---|---|---|
| C1 | Valkey needed in prod at launch (2 tasks) | Challenge ADR-006 | 12.12 |
| C2 | Dev idle cost ≈ $40 infeasible with managed NAT + ALB | Challenge ADR-024/045 | 12.9, 12.12 |
| C3 | Prod cost target $450 vs $400–550 table | Inconsistency ADR-045 | 12.12 |
| C4 | Audit hash chain required, not optional | Challenge ADR-041 | 13.18 |
| C5 | CSP missing `frame-ancestors` | Challenge ADR-035 | 13.12 |
| C6 | Contract-first vs springdoc code-first | Challenge ADR-002/004 | 14.5 |
| C7 | Toss webhook dedupe header unverified | Open question | 13.11 |
| C8 | Cloudflare Pro entitlements (Logpush, DDoS) | Open question | 13.6 |
| C9 | 전자금융거래법 applicability to ledger/payout | Adviser question | 13.16 |
| C10 | Solo owner cannot satisfy required approvals | Known limitation | 14.7 |
