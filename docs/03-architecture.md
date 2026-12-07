# 03 · Architecture (KOVIL)

Status: Draft v1 · Date: 2026-12-07 · Owner: founder (solo)
Binding input: `00-decisions.md` (ADR-001…045). Where this file disagrees with it, the spine wins and a `Challenge` row is logged in §8.9.
Cross-refs (not duplicated here): `01-business.md` (market, wedge), `02-requirements.md` (epics E00–E29), `04-platform.md` (infra detail, runbooks), `05-roadmap.md` (phases, milestones), `06-operations.md` (on-call, SLO, DR drills), `07-growth.md` (ads/marketing features), `08-strategy.md` (positioning, fee policy).
Style: `Assumption:` = unverified; re-check before the dependent ADR is implemented. Sources cited inline as brief tags (`tech-brief §n`, `market-brief §n`).

---

## 8. Complete System Architecture

### 8.1 Context (C4 level 1)

```mermaid
flowchart LR
  subgraph Users
    CUS["Customer (KR + foreign residents)"]
    SEL["Seller (CUSTOMER + SELLER grant)"]
    STF["Staff / Admin / Developer"]
    MKT["Marketing / partner author"]
  end
  subgraph KOVIL["KOVIL platform (ap-northeast-2)"]
    PLAT["KOVIL system\nshop · seller · console · web · API · workers"]
  end
  subgraph Ext["External services (personal data flows marked *)"]
    TOSS["Toss Payments *\npayment, billing(domestic), 지급대행"]
    SOLAPI["SOLAPI *\nSMS / 알림톡"]
    JUSO["juso.go.kr\n주소 검색 (server-side key)"]
    SES["AWS SES *\nemail OTP / notices"]
    EXPO["Expo Push *\n(overseas relay)"]
    BEDR["Bedrock\nTitan embeddings (Seoul)\nClaude Global (off by default)"]
    CF["Cloudflare *\nDNS · WAF · Turnstile · Pages · cache"]
    OBS["Sentry · Grafana Cloud (later) *\nerror/PII-scrubbed"]
    KYC["eKYC vendor (L2, later, owner-blocked)"]
    SOC["Kakao · Naver · Google · Apple login (E24)"]
    CHAT["Slack / Discord alerts (later)"]
  end
  CUS --> CF
  SEL --> CF
  STF --> CF
  MKT --> CF
  CF --> PLAT
  PLAT --> TOSS
  PLAT --> SOLAPI
  PLAT --> JUSO
  PLAT --> SES
  PLAT --> EXPO
  PLAT --> BEDR
  PLAT --> OBS
  PLAT --> KYC
  PLAT --> SOC
  PLAT --> CHAT
```

Trust boundaries: internet → Cloudflare (edge) → ALB (accepts Cloudflare IPs + `X-Origin-Secret` only, ADR-021) → private subnets (API, workers, RDS). Third parties are called outbound only, from private subnets via NAT (ADR-020).

### 8.2 Containers (C4 level 2)

```mermaid
flowchart TB
  subgraph Clients
    APP["apps/customer\nExpo SDK 58 (iOS/Android/web/PWA)\n(shop) (seller)=SELLER gated"]
    CON["apps/console\nVite + React 19 SPA (PWA)\nstaff/admin/developer"]
    WEB["apps/web\nNext.js App Router on Cloudflare (OpenNext)\nSSR/ISR/static, SEO"]
    ADS["ads-usercontent.<domain>\nsandboxed partner HTML (no cookies)"]
  end
  subgraph Edge
    CFE["Cloudflare: DNS, WAF, rate rules, Turnstile, cache"]
  end
  subgraph AWS["AWS ap-northeast-2 (kovil-{env})"]
    ALB["ALB (HTTPS, ACM)"]
    API["ECS Fargate: kovil-{env}-api\nSpring Boot 4.2 modular monolith\nrole=api"]
    WRK["ECS Fargate: kovil-{env}-worker\nsame image, role=worker\noutbox relay · SQS consumers · schedulers"]
    RDS[("RDS PostgreSQL 17\nprod Multi-AZ")]
    S3M[("S3 kovil-{env}-media\nversioned, object lock prod")]
    SQS["SQS standard queues + DLQ\nper consumer group"]
    SM["Secrets Manager kovil/{env}/*"]
    KMS["KMS CMK per env\n(envelope keys, ES256 signing key)"]
    CW["CloudWatch Logs/Metrics · X-Ray (ADOT)"]
    BKP["AWS Backup (35-day vault)"]
    VAL["Valkey (ElastiCache) — trigger only (ADR-006)"]
  end
  APP -->|REST /v1 + ES256 JWT| CFE
  CON -->|REST /v1 + staff session| CFE
  WEB -->|REST (server-side, no secrets)| CFE
  ADS -->|pixel + postMessage bridge| CFE
  CFE --> ALB --> API
  API --> RDS
  API --> S3M
  API --> SM
  API --> KMS
  WRK --> RDS
  WRK --> SQS
  API -.-> VAL
  WRK -.-> VAL
  API --> CW
  WRK --> CW
  RDS --> BKP
  WRK --> SQS
  APP -->|presigned PUT| S3M
  WEB -->|ISR revalidate (outbox → webhook)| CFE
```

Container inventory:

| Container | Tech | Replicas (prod / nonprod) | Owns | Notes |
|---|---|---|---|---|
| api | Java 21, Boot 4.2.x, JdbcClient, Flyway | 2+ across 2 AZ / 1 | all `/v1` routes, JWKS, webhooks in | Same image as worker (ADR-020) |
| worker | same image, `role=worker` | 2 / 1 | outbox relay, SQS consumers, schedulers (settlement, expiry, recon) | Separate ECS service so API scaling never starves jobs |
| customer app | Expo SDK 58, Expo Router | store builds + EAS Update | shop + seller (lazy `(seller)` chunk) | Seller bundle never fetched by non-sellers (ADR-005) |
| console | Vite + React 19, TanStack Router/Query | CF Pages | admin UI | DEVELOPER-only routes server-enforced |
| web | Next.js App Router (OpenNext) | CF Workers | SEO pages, sitemap, JSON-LD | Assumption: OpenNext ISR suffices (A2) |
| ads-usercontent | static host behind CF | CF | sandboxed creatives | Separate origin, no cookies (ADR-035) |
| RDS | PostgreSQL 17 | Multi-AZ prod / single-AZ nonprod | all OLTP, outbox, audit, ledger | ADR-003/024 |
| S3 media | S3 | — | product images, creatives (re-encoded) | Presigned PUT; Cloudflare caches reads |
| SQS | standard + DLQ | — | async fan-out per consumer group | EventBridge only when >3 consumers (ADR-007 row) |
| Valkey | ElastiCache | 0 at MVP | shared rate limits / sessions | Trigger: >1 API task needs shared limiter (ADR-006) |

### 8.3 Deployment view and environments

```mermaid
flowchart LR
  subgraph mgmt["kovil-mgmt (billing, org CloudTrail)"]
    ORG["Organizations + SCP\n(deny regions ≠ ap-northeast-2, deny IAM users)"]
  end
  subgraph nonprod["kovil-nonprod"]
    DEV["dev: 1 task, RDS t4g.micro, nightly stop"]
    STG["stg: 1 task, RDS t4g.small, masked subset"]
    UAT["uat: ephemeral workspace, destroyed after sign-off"]
  end
  subgraph prod["kovil-prod"]
    PRD["prod: 2+ tasks x 2 AZ, RDS Multi-AZ, PITR 35 d"]
  end
  subgraph sec["kovil-security (when live payments)"]
    GD["GuardDuty · Security Hub · log archive"]
  end
  GH["GitHub Actions (OIDC, no static keys)\nenvironments: production / infrastructure gate"] --> DEV
  GH --> STG
  GH --> UAT
  GH --> PRD
```

Environment rules (from ADR-024, restated for architecture): same image digest promoted dev → stg → prod; only `envs/{env}.tfvars` and Secrets Manager keys differ; no env-specific code branches; non-prod never Multi-AZ.

Network (per account, Assumption: one VPC per env):

| Layer | Design |
|---|---|
| VPC | 2 AZ minimum; public subnets (ALB, NAT); private app subnets (ECS); private data subnets (RDS) |
| Egress | single NAT nonprod, one NAT per AZ prod (ADR-020, cost tradeoff) |
| Ingress | ALB SG = Cloudflare IP ranges (automated list) only; ECS SG = ALB SG only; RDS SG = ECS SG only |
| VPC endpoints | S3 gateway endpoint (free); Secrets Manager/KMS/SQS interface endpoints only if NAT cost > endpoint cost (Assumption, measure at launch) |
| DNS | Cloudflare authoritative; TTL ≤300 s (ADR-021 cutover runbook) |

### 8.4 Launch topology and scale tiers

Launch (Tier 0) = ADR-020/024 defaults. Triggers are config-only changes (ADR-020: scale by Terraform variables).

| Tier | Trigger (any) | Compute | DB | Other changes |
|---|---|---|---|---|
| T0 launch | <20k DAU, <5k live SKUs (Assumption) | 1 API + 1 worker, 0.5 vCPU / 1 GB ARM64 each | RDS t4g.medium-class prod Multi-AZ | Caffeine cache; PG FTS |
| T1 | >50k DAU or p95 API >300 ms for 3 days | API 2–4 tasks | +1 RDS read replica; read-only routing | Valkey for shared limiter; CDN cache tuned |
| T2 | >300k live SKUs or p95 search >300 ms (ADR-003) | unchanged | optional Aurora PG if failover <30 s needed | OpenSearch managed domain (smallest node) for search |
| T3 | >1M DAU, >10M users, peak >2,000 rps (Assumption) | API 8–16 tasks, worker autoscale on SQS depth | Aurora PG + replicas; partitioned `analytics_event` | S3 + Athena for analytics; EventBridge when >3 consumers |

Capacity planning inputs (Assumption, validate in load test before T1):

| Input | Launch | Long-term |
|---|---|---|
| Registered users | 50k | 10M |
| DAU / peak multiplier | 5k / ×5 | 1M / ×5 |
| Live SKUs | 50k | 5M (1M products × ~5 SKUs) |
| Orders/day | 500 | 50k |
| Analytics events | ~10/DAU/day → 50k/day | ~50/DAU/day → 50M/day |
| Ad impressions | ~30/DAU/day | ~30M/day |

### 8.5 Request and money-flow sequences

Checkout + payment (ADR-031, with trust rules):

```mermaid
sequenceDiagram
  autonumber
  participant C as Customer app
  participant A as API (order/payment)
  participant DB as RDS
  participant T as Toss
  C->>A: POST /v1/orders (Idempotency-Key)
  A->>DB: tx1: order CREATED + stock_reservation (TTL 15 min) + outbox OrderPlaced
  A-->>C: orderId, amountKrw (server-computed)
  C->>T: Toss SDK requestPayment(orderId, amount)
  C->>A: POST /v1/payments/confirm (paymentKey, orderId, amount)
  A->>DB: tx2 (short): verify amount == DB total, state CREATED
  A->>T: confirm API (no DB tx open)
  A->>DB: tx3: payment PAID + ledger journal (payment_confirmed) + outbox OrderPaid
  A-->>C: 200 order PAID
  T->>A: webhook PAYMENT_STATUS_CHANGED (signed)
  A->>T: GET payment by orderId (trust model)
  A->>DB: reconcile; dedupe by webhook inbox key
```

Rules enforced in code: no DB transaction held across the Toss HTTP call; amount never taken from client; webhook never trusted alone; failed/timeout → stock released by worker and state `FAILED` (ADR-031 step 5).

Payout (ADR-032): `payout_request` (create, business-day schedule) → step-up approval (ADMIN, ₩5M+ per A11) → worker submits ≤100 per batch → Toss status via webhook + poll → `PayoutSent` or `PayoutFailed` (failure returns funds to `seller_payable`, no money moved).

### 8.6 Security architecture (controls map)

| Layer | Control | Source |
|---|---|---|
| Edge | WAF managed rules, rate rules (login, OTP, checkout), Turnstile, Bot Fight | ADR-021, ADR-041 |
| Origin | ALB only from Cloudflare IPs + origin secret; Shield Standard | ADR-021 |
| App authn | ES256 JWT 15 min (JWKS), opaque refresh rotation, reuse ⇒ family revoke | ADR-009 |
| App authz | deny-by-default, permission strings, `@PreAuthorize`, path rules | ADR-012 |
| Staff | passkey/TOTP, MFA mandatory, 8 h abs / 1 h idle, step-up for critical | ADR-010 |
| Critical settings | DEVELOPER-only, change_request, 24 h cooldown | ADR-019 |
| Data | KMS CMK per env, envelope AES-256-GCM for PII, Argon2id passwords, blind index | ADR-039 |
| Secrets | Secrets Manager read at startup; app refuses to start if missing | ADR-039 |
| Audit | append-only `audit_log` (DB trigger), request id, before/after | ADR-012 |
| Supply chain | pinned SHAs, CodeQL, Trivy, Cosign, SBOM, gitleaks | ADR-026 |
| Sandbox | ads-usercontent origin, CSP `default-src 'none'`, iframe sandbox w/o scripts | ADR-035 |
| Residency | all personal data ap-northeast-2; overseas vendors listed in 국외이전 register | ADR-038 |

Architecture consequence: each vendor that receives personal data (Cloudflare, Sentry, Expo Push, SES if overseas routing, Bedrock Global) needs a row in the transfer register. Cloudflare sees every client IP and cookie at the edge; treat it as a transfer and disclose (see §8.9).

### 8.7 Client architecture

| Client | Structure | Auth | Offline / perf | Native |
|---|---|---|---|---|
| customer app | Expo Router route groups `(shop)`, `(seller)`, `(account)`; lazy import for `(seller)` | ES256 access in memory; refresh in SecureStore (mobile), HttpOnly cookie (web) | TanStack Query persisted cache for catalog; no offline checkout | Expo Modules (Swift/Kotlin); Java module only for Android-only SDK (ADR-042) |
| console | TanStack Router typed routes with role guards; permissions from `/v1/me/permissions` | staff session + step-up | desktop-first tables, keyboard nav | none (PWA) |
| web | Next.js; ISR product/category (300 s + purge on `ProductChanged`); static blog/landing | anonymous; no account state in HTML | SEO first; JSON-LD, hreflang ×21 | none |

Design-system contract: tokens in `packages/ui/tokens.json` → Style Dictionary → CSS vars + RN theme (ADR-030). Glass primitives must degrade to solid surface under reduce-transparency (ADR-030).

### 8.8 Non-functional requirements

| NFR | Target | Measured by |
|---|---|---|
| API availability | 99.9 % monthly (ADR-027) | ALB 5xx + synthetic `/actuator/health/readiness` |
| Checkout p95 | <800 ms (ADR-027) | X-Ray on `POST /v1/orders` + confirm |
| Payment confirm error rate | <0.5 % (ADR-027) | Toss response codes, excluding user cancels |
| Search p95 | <300 ms (T2 trigger) | API histogram |
| RPO / RTO | 5 min / 4 h single-region (ADR-040) | quarterly restore drill |
| Webhook ack | <10 s (Toss) | respond-then-process (§10.7) |
| Mobile cold start | Assumption: <2.5 s on mid Android (Galaxy A-series) | Sentry performance |
| Client bundle | Assumption: customer JS non-seller path under budget; seller chunk not fetched | bundle analyzer in CI |

### 8.9 Challenges to ADRs and open questions (consolidated)

| # | Item | Type | Detail | Proposed resolution |
|---|---|---|---|---|
| C1 | ADR-002 vs at-a-glance row 10 / ADR-004 | Challenge to ADR-002 | ADR-002 generates OpenAPI from code (springdoc); row 10 says contract-first, spec in repo | Spec `openapi.yaml` is source of truth (§10.1); springdoc only for dev UI and a diff-only check. Owner to confirm |
| C2 | ADR-003 consequence "partition `ledger_entry` by month from V1" | Challenge to ADR-003 | Deferred balance trigger spans rows of one journal; FKs to partitioned tables are constrained; PK must include partition key | Partition `audit_log` and `analytics_event` only; `ledger_entry` stays unpartitioned until volume forces a yearly partition design |
| C3 | ADR-003 analytics trigger (`events` >100M rows → S3) | Challenge to ADR-003 | calc: 50M events/day at 1M DAU ⇒ 100M rows in ~2 days. Phase-1 Postgres `events` cannot hold raw volume | Raw impressions/clicks go to S3 (batched JSON.gz every 5 min) from launch; PG keeps daily aggregates + conversion events. Trigger reset to 10M rows/month retained |
| C4 | ADR-031 vs ADR-032 ledger naming | Consistency | ADR-031 writes `buyer→escrow`; ADR-032 accounts are `buyer_receivable`, `pg_clearing` | Use ADR-032 account names everywhere; ADR-031 wording to be updated |
| C5 | ADR-009 JWT 15 min vs ADR-010/012 revocation | Challenge to ADR-009 for staff/seller | A revoked role stays valid up to 15 min in JWT | Permission-sensitive routes re-check `role_permission` via 30 s cache; staff access TTL 5 min. Assumption: acceptable |
| C6 | ADR-035 "separate registrable domain" | Owner gate | A second domain is a purchase (owner gate). Subdomain is same-site | Subdomain acceptable only if cookies host-only, no scripts, no storage; otherwise buy domain. Owner decides |
| C7 | ADR-004 idempotency retention 24 h vs Toss key 15 days | Clarification | Toss-side idempotency outlives our 24 h store | Use `payment_intent.id` (UUID) as Toss key for payments; keep it on the payment row forever |
| C8 | Cloudflare / Expo Push / Sentry = transfers | Compliance | Overseas processing of IP, device token, cookie | Register in 국외이전 register (ADR-038); strip PII before send where possible |
| C9 | ADR-024 dev "1 task" | Cost | Worker is a second task | Assumption: +$10–15/mo; or run worker role inside API task in dev only (config flag) |
| C10 | Brief: Bedrock Claude Global-only in Seoul | Constraint | Global routing ≠ residency | ADR-037 holds: disabled by default; Titan in Seoul for embeddings (A4 verify) |

Open questions (owner): O1 domain for `ads-usercontent` (C6); O2 eKYC vendor (paid, ADR-011); O3 juso key eligibility (tech-brief §3, UNVERIFIED); O4 Valkey Seoul availability (A3, verify before T1).

---

## 9. Database Architecture

### 9.1 Store per purpose

| Purpose | Store (MVP) | Data | Retention | Trigger to change | Source |
|---|---|---|---|---|---|
| OLTP | RDS PostgreSQL 17 | identity, catalog, inventory, cart, orders, payments, ledger, promo, reviews, ads, content, audit | live rows, PITR 35 d prod | Aurora: read latency or failover <30 s | ADR-003 |
| Search | PG FTS + `pg_trgm` + `pgvector` | product text, embeddings | live | >100k live SKUs or p95 >300 ms (OpenSearch managed, smallest node) | ADR-003/005 |
| Cache | Caffeine (in-process) | catalog hot reads, permissions (30 s), flags (30 s) | ≤ TTL | >1 API task needs shared state ⇒ Valkey | ADR-006 |
| Rate-limit state | Bucket4j on Caffeine ⇒ Valkey | counters | TTL | same as cache | ADR-041 |
| Events (async) | `event_publication` (Modulith outbox) + SQS | domain events | outbox rows archived after 7 d | >3 consumers ⇒ EventBridge | ADR-001/007 |
| Analytics raw | S3 (Parquet later; JSON.gz Phase 1) | impressions, clicks, page events | 13 months hot (Assumption), then Glacier IR | Athena from day 1 of raw landing | ADR-003/C3 |
| Analytics aggregates | PG `analytics_daily_*` MVs | daily KPIs per seller/campaign | 36 months | — | ADR-003 |
| Object | S3 `kovil-{env}-media` | images, creatives | versioned, object lock prod | none planned | ADR-009 (brief) |
| Audit | PG `audit_log` (monthly partitions) | privileged writes | 5 y (Assumption: 전자상거래법 records; verify) | archive to S3 Object Lock after 13 months | ADR-012 |
| Sessions / OTP | PG `refresh_token`, `otp_challenge` (HMAC-hashed) | auth | refresh 30 d; OTP 5 min | Valkey when shared sessions needed | ADR-009/041 |

Rule: each store has exactly one owning module (§11). Other modules read via the owner's `api` package, never its tables.

### 9.2 Core schema: identity, RBAC, seller

```mermaid
erDiagram
  USER ||--o{ USER_ROLE : "granted"
  USER ||--o{ IDENTITY : "login methods"
  USER ||--o| SELLER_PROFILE : "SELLER grant"
  USER ||--o{ ADDRESS : "owns"
  USER ||--o{ REFRESH_TOKEN : "sessions"
  USER ||--o{ CONSENT : "marketing/service"
  ROLE ||--o{ USER_ROLE : "assigned"
  ROLE ||--o{ ROLE_PERMISSION : "grants"
  PERMISSION ||--o{ ROLE_PERMISSION : "in"
  SELLER_PROFILE ||--o{ SELLER_IDENTITY_DOC : "verification"
  USER {
    uuid id PK
    text email_bidx UK "blind index HMAC"
    bytea email_enc "AES-GCM envelope"
    text family_name
    text given_name
    text given_name_hangul
    text preferred_locale
    text country_code
    text status "ACTIVE|LOCKED|DELETED"
    timestamptz created_at
  }
  IDENTITY {
    uuid id PK
    uuid user_id FK
    text provider "PASSWORD|PASSKEY|SMS_OTP|EMAIL_OTP|KAKAO|NAVER|GOOGLE|APPLE"
    text provider_subject UK
    bytea secret_hash "Argon2id, passkey pubkey"
  }
  USER_ROLE {
    uuid user_id FK
    text role "DEVELOPER|ADMIN|STAFF|SELLER|CUSTOMER"
    uuid granted_by FK
    timestamptz granted_at
  }
  ROLE_PERMISSION {
    text role PK
    text permission PK "domain:action[:scope]"
  }
  PERMISSION {
    text code PK
  }
  SELLER_PROFILE {
    uuid id PK
    uuid user_id FK
    text business_type "INDIVIDUAL|CORP"
    text display_name_i18n "jsonb locale map"
    text reg_no_enc "사업자등록번호 encrypted"
    text sales_reg_no_enc "통신판매업 신고번호"
    text kyc_status
    text payout_status "APPROVAL_REQUIRED|PARTIALLY_APPROVED|APPROVED"
    text tier "L0|L1|L2"
  }
  SELLER_IDENTITY_DOC {
    uuid id PK
    uuid seller_id FK
    text doc_type
    text s3_key_enc
    timestamptz verified_at
  }
  REFRESH_TOKEN {
    uuid id PK
    uuid user_id FK
    uuid family_id
    bytea token_hash UK
    timestamptz expires_at
    timestamptz revoked_at
  }
  ADDRESS {
    uuid id PK
    uuid user_id FK
    text country_code
    text juso_road_addr_enc "KR only"
    text detail_enc
    text postal_code
    bool is_default
  }
  CONSENT {
    uuid id PK
    uuid user_id FK
    text purpose "SERVICE|ADS|NIGHT_ADS"
    text channel "SMS|EMAIL|PUSH"
    bool granted
    timestamptz at
  }
```

Notes: `reg_no_enc` holds business numbers only; RRN is never a column (ADR-039). `email_bidx` lets login look up without decrypting. Passwords live in `identity.secret_hash`.

### 9.3 Core schema: catalog (variants and SKUs), inventory, cart

```mermaid
erDiagram
  SELLER_PROFILE ||--o{ PRODUCT : "sells"
  CATEGORY ||--o{ PRODUCT : "classifies"
  CATEGORY ||--o{ CATEGORY : "parent"
  PRODUCT ||--|{ PRODUCT_VARIANT : "options (color, size)"
  PRODUCT_VARIANT ||--|{ SKU : "sellable unit"
  PRODUCT ||--o{ PRODUCT_MEDIA : "images"
  PRODUCT ||--o{ PRODUCT_TRANSLATION : "i18n"
  SKU ||--o{ INVENTORY_LEVEL : "per location"
  SKU ||--o{ PRICE : "price history"
  SKU ||--o{ STOCK_RESERVATION : "held"
  CART ||--o{ CART_ITEM : "lines"
  CART_ITEM }o--|| SKU : "refers"
  PRODUCT {
    uuid id PK
    uuid seller_id FK
    uuid category_id FK
    text status "DRAFT|ACTIVE|PAUSED|ARCHIVED"
    text source_locale
    text brand
    tsvector search_doc "FTS, generated"
    vector embedding "pgvector, nullable"
    timestamptz updated_at
  }
  PRODUCT_TRANSLATION {
    uuid product_id PK
    text locale PK "BCP 47"
    text title
    text description
    bool is_machine
  }
  PRODUCT_VARIANT {
    uuid id PK
    uuid product_id FK
    text option_values "jsonb e.g. color,size"
  }
  SKU {
    uuid id PK
    uuid variant_id FK
    text seller_sku_code UK "per seller"
    bigint price_krw "integer KRW"
    bigint compare_at_krw
    text barcode
    bool is_active
  }
  PRODUCT_MEDIA {
    uuid id PK
    uuid product_id FK
    text s3_key
    int sort_order
  }
  PRICE {
    uuid id PK
    uuid sku_id FK
    bigint price_krw
    timestamptz valid_from
    timestamptz valid_to
  }
  INVENTORY_LEVEL {
    uuid sku_id PK
    uuid location_id PK
    int on_hand
    int reserved "on_hand - reserved >= 0"
    int version "optimistic bump on edits"
  }
  STOCK_RESERVATION {
    uuid id PK
    uuid sku_id FK
    uuid order_id FK
    int qty
    text status "HELD|COMMITTED|RELEASED"
    timestamptz expires_at
  }
  CART {
    uuid id PK
    uuid user_id FK "null for guest"
    text guest_token_hash
    timestamptz updated_at
  }
  CART_ITEM {
    uuid cart_id PK
    uuid sku_id PK
    int qty
  }
```

Stock algorithm (ADR-003 `UPDATE … RETURNING`, extended with reservation):
`UPDATE inventory_level SET reserved = reserved + :n WHERE sku_id = :s AND location_id = :l AND on_hand - reserved >= :n RETURNING reserved` — zero rows ⇒ `ORDER_STOCK_INSUFFICIENT`. Commit: `on_hand -= n, reserved -= n`. Expiry worker releases `HELD` rows past `expires_at` (15 min, ADR-031). Single-row hot SKUs (flash sales, Assumption ≥50 writes/s) need a sharded counter: out of MVP scope, trigger = lock wait p95 >50 ms.

Price: `sku.price_krw` is the current price; `price` table is history for order-time snapshot and promo audit. Orders copy price, never reference live price.

### 9.4 Core schema: orders, per-seller split, payments, ledger, settlement

```mermaid
erDiagram
  ORDER ||--|{ SELLER_ORDER : "split per seller"
  SELLER_ORDER ||--|{ ORDER_ITEM : "lines"
  ORDER ||--o{ PAYMENT_INTENT : "attempts"
  PAYMENT_INTENT ||--o| PAYMENT : "confirmed"
  PAYMENT ||--o{ PAYMENT_REFUND : "partial refunds"
  SELLER_ORDER ||--o{ SHIPMENT : "fulfilment"
  SELLER_ORDER ||--o{ RETURN_REQUEST : "returns"
  SELLER_ORDER }o--|| FEE_POLICY : "policy version snapshot"
  LEDGER_ACCOUNT ||--o{ LEDGER_ENTRY : "posts"
  JOURNAL ||--|{ LEDGER_ENTRY : "balanced per journal_id"
  SELLER_ORDER ||--o{ JOURNAL : "source event"
  SELLER_PROFILE ||--o{ PAYOUT : "receives"
  PAYOUT ||--|{ PAYOUT_ITEM : "batch <=100"
  PAYOUT_ITEM }o--|| LEDGER_ENTRY : "settles"
  PAYMENT ||--o{ SETTLEMENT_LINE : "Toss settlement"
  SETTLEMENT_LINE }o--o| RECON_BREAK : "mismatch"
  ORDER {
    uuid id PK
    uuid buyer_id FK
    text order_no UK "KV-YYYYMMDD-seq, support-facing"
    bigint total_krw
    bigint discount_krw
    bigint shipping_krw
    text status "CREATED|PAID|PARTIAL|CANCELLED|FAILED"
    text currency "KRW only (fixed)"
    timestamptz created_at
  }
  SELLER_ORDER {
    uuid id PK
    uuid order_id FK
    uuid seller_id FK
    bigint subtotal_krw
    bigint fee_krw
    bigint payable_krw
    uuid fee_policy_id FK
    text status "PENDING|PAID|SHIPPED|DELIVERED|CONFIRMED|RETURNED|SETTLED"
    timestamptz confirmed_at "구매확정"
    timestamptz release_at "payable opens"
  }
  ORDER_ITEM {
    uuid id PK
    uuid seller_order_id FK
    uuid sku_id FK
    text product_title_snapshot
    int qty
    bigint unit_price_krw
    bigint line_total_krw
  }
  PAYMENT_INTENT {
    uuid id PK "also Toss Idempotency-Key"
    uuid order_id FK
    bigint amount_krw
    text state "CREATED|CONFIRMING|CONFIRMED|FAILED|EXPIRED"
    text toss_payment_key UK
    timestamptz expires_at
  }
  PAYMENT {
    uuid id PK
    uuid intent_id FK
    bigint amount_krw
    text method "CARD|EASY_PAY|VBANK"
    bool is_domestic_card
    text status
    timestamptz approved_at
  }
  PAYMENT_REFUND {
    uuid id PK
    uuid payment_id FK
    bigint amount_krw
    text reason_code
    text toss_cancel_key UK
  }
  SHIPMENT {
    uuid id PK
    uuid seller_order_id FK
    text carrier
    text tracking_no
    text status
  }
  RETURN_REQUEST {
    uuid id PK
    uuid seller_order_id FK
    text reason_code
    text status
  }
  FEE_POLICY {
    uuid id PK
    int version UK
    int rate_bp "basis points"
    int pg_pass_through_bp
    timestamptz effective_from
  }
  LEDGER_ACCOUNT {
    text code PK "buyer_receivable|pg_clearing|seller_payable:{id}|platform_fee_revenue|refund_payable|payout_clearing"
    text normal_side "DR|CR"
  }
  JOURNAL {
    uuid id PK
    text event_type "payment_confirmed|order_confirmed|refund_issued|payout_sent"
    uuid source_id
    timestamptz posted_at
  }
  LEDGER_ENTRY {
    uuid id PK
    uuid journal_id FK
    text account_code FK
    bigint amount_krw "signed; SUM=0 per journal"
    timestamptz posted_at
  }
  PAYOUT {
    uuid id PK
    uuid seller_id FK
    bigint amount_krw
    text status "REQUESTED|APPROVED|SUBMITTED|SENT|FAILED"
    text toss_payout_key UK
    date scheduled_for "business day"
    uuid approved_by FK
  }
  PAYOUT_ITEM {
    uuid payout_id PK
    uuid ledger_entry_id PK
  }
  SETTLEMENT_LINE {
    uuid id PK
    uuid payment_id FK
    text toss_settlement_ref
    bigint settled_krw
    date settle_date
  }
  RECON_BREAK {
    uuid id PK
    uuid settlement_line_id FK
    text kind "AMOUNT|MISSING|DUPLICATE"
    text state "OPEN|RESOLVED"
    timestamptz detected_at
  }
```

Money invariants (DB-enforced where possible): all amounts `bigint` KRW (no decimals; ADR-004/029); `ledger_entry` sums to zero per `journal_id` via deferred constraint trigger (ADR-003); `payment.amount_krw` must equal `payment_intent.amount_krw` (trigger); `payable_krw = subtotal - fee` (check constraint); `fee_policy` row immutable after `effective_from` passes.

### 9.5 Core schema: reviews, promotions and coupons, ads, content, audit, platform config

```mermaid
erDiagram
  PRODUCT ||--o{ REVIEW : "receives"
  USER ||--o{ REVIEW : "writes"
  REVIEW }o--o| ORDER_ITEM : "verified purchase (§9.4)"
  PROMOTION ||--o{ COUPON : "issues"
  COUPON ||--o{ COUPON_WALLET : "held by"
  COUPON_WALLET }o--|| USER : "owned by"
  PROMOTION ||--o{ PROMOTION_RULE : "conditions"
  PLACEMENT ||--o{ CAMPAIGN_SLOT : "slots"
  CAMPAIGN ||--o{ CAMPAIGN_SLOT : "fills"
  CAMPAIGN ||--|{ CREATIVE : "versions"
  CAMPAIGN ||--|| AUCTION_RULE : "bid, cap, daily limit"
  CAMPAIGN }o--|| SELLER_PROFILE : "owner (seller)"
  CAMPAIGN }o--o| PARTNER : "partner_id"
  CONTENT_PAGE ||--o{ CONTENT_BLOCK : "structured blocks"
  CONTENT_PAGE ||--o{ CONTENT_TRANSLATION : "i18n"
  CREATIVE }o--o| AD_HTML_ARTIFACT : "sandboxed HTML (ADR-035)"
  AUDIT_LOG {
    uuid id PK
    timestamptz at PK "partition key"
    uuid actor_id
    text actor_role
    text action
    text target_type
    text target_id
    jsonb before
    jsonb after
    inet ip
    text user_agent
    text request_id
  }
  SYSTEM_SETTING {
    text key PK
    jsonb value
    bool critical
    timestamptz updated_at
  }
  CHANGE_REQUEST {
    uuid id PK
    text setting_key FK
    jsonb proposed
    text state "PENDING|APPLIED|REJECTED|CANCELLED"
    timestamptz apply_after "now + 24 h"
    uuid requested_by
    uuid approved_by
  }
  FEATURE_FLAG {
    text key PK
    bool enabled
    int rollout_pct
    text audience
    bool critical
  }
  REVIEW {
    uuid id PK
    uuid product_id FK
    uuid user_id FK
    int rating
    jsonb body_i18n "source_locale + map"
    text status "PUBLISHED|HIDDEN"
    timestamptz created_at
  }
  PROMOTION {
    uuid id PK
    text kind "PERCENT|FIXED|FREE_SHIP"
    bigint value
    bool seller_funded
    timestamptz starts_at
    timestamptz ends_at
  }
  COUPON {
    uuid id PK
    uuid promotion_id FK
    text code_hash UK
    int max_uses
  }
  COUPON_WALLET {
    uuid id PK
    uuid coupon_id FK
    uuid user_id FK
    timestamptz used_at
  }
  PROMOTION_RULE {
    uuid id PK
    uuid promotion_id FK
    text rule_type
    jsonb params
  }
  PLACEMENT {
    text code PK "home_hero|category_strip|search_top|product_detail_inline|campaign_landing"
    int max_slots
  }
  CAMPAIGN {
    uuid id PK
    uuid owner_seller_id FK
    text partner_id
    bigint budget_krw
    bigint spent_krw
    text status
    timestamptz starts_at
    timestamptz ends_at
  }
  CAMPAIGN_SLOT {
    uuid id PK
    text placement_code FK
    uuid campaign_id FK
    int priority
  }
  AUCTION_RULE {
    uuid campaign_id PK
    bigint bid_krw
    bigint bid_cap_krw
    bigint daily_limit_krw
    int freq_cap_per_user_day
  }
  CREATIVE {
    uuid id PK
    uuid campaign_id FK
    int version
    text kind "STRUCTURED|HTML"
    bool published
    timestamptz published_at
  }
  AD_HTML_ARTIFACT {
    uuid id PK
    text s3_key
    text sha256
    int size_bytes "cap 200 KB"
    text review_state
  }
  CONTENT_PAGE {
    uuid id PK
    text slug
    text kind "BLOG|NEWS|LANDING|CAMPAIGN"
    text status
    timestamptz publish_at
  }
  CONTENT_BLOCK {
    uuid id PK
    uuid page_id FK
    text block_type
    jsonb props
    int sort_order
  }
  CONTENT_TRANSLATION {
    uuid page_id PK
    text locale PK
    text title
  }
  PARTNER {
    text id PK
    text name
    text category "SIM|ESIM|TRAVEL|VISA|INSURANCE|DELIVERY|STUDENT"
  }
  USER {
    uuid id PK
  }
  PRODUCT {
    uuid id PK
  }
  SELLER_PROFILE {
    uuid id PK
  }
```

Notes: `USER`, `PRODUCT`, `SELLER_PROFILE`, `ORDER_ITEM` stubs above only show FK targets; canonical definitions are in §9.2–9.4. `AUDIT_LOG` PK includes `at` because partitions need it. `SYSTEM_SETTING.critical` rows are writable only through `CHANGE_REQUEST` (ADR-019). Review verification uses `ORDER_ITEM` (completed delivery) to mark verified purchase.

### 9.6 Partitioning

| Table | Scheme | Key | Why | Source/Challenge |
|---|---|---|---|---|
| `audit_log` | monthly RANGE on `at` | PK (id, at) | append-only, time-queried | ADR-003 keeps |
| `analytics_event` (renamed from `events` to avoid name clash with Modulith `event_publication`) | monthly RANGE on `occurred_at`; hot 13 months | PK (id, occurred_at) | volume (C3) | ADR-003 keeps, volume challenged |
| `ledger_entry` | none at MVP; revisit yearly partitions at >50M rows (Assumption) | — | balance trigger and FKs | Challenge C2 |
| `order`, `seller_order`, `order_item` | none; index on `(buyer_id, created_at)`, `(seller_id, status, created_at)` | — | Assumption: <50M rows in 3 years | — |
| `stock_reservation` | none; partial index `WHERE status='HELD'` | — | small hot set | — |
| `refresh_token` | none; expiry job | — | — | — |

Maintenance: a worker job creates partitions 3 months ahead; a detach+archive job moves partitions older than retention to S3 Parquet (`analytics_event`) or S3 Object Lock (`audit_log`). Partition-pruning test in CI: query plan must show pruning for `occurred_at` range.

### 9.7 Multi-tenant seller isolation

| Layer | Control |
|---|---|
| Model | Shared schema; every seller-owned row has `seller_id` (not null). Schema-per-seller rejected: millions of objects, migration fan-out |
| Application | `sellerId` taken only from the authenticated principal, never from request body; repository methods require `sellerId` parameter (ArchUnit rule: no seller-table query without it) |
| Database | Row-level security on seller-owned tables: policy `seller_id = current_setting('app.seller_id')::uuid`; API sets it with `set_config(..., true)` inside each transaction. Staff/ADMIN use a `BYPASSRLS`-free role that sets `app.seller_id` to a per-request allowlist or uses a separate read role. Assumption: RLS overhead <5 % on hot paths; measure |
| Storage | S3 keys prefixed `sellers/{seller_id}/`; presigned URLs scoped to that prefix |
| Search | `seller_id` in every index filter; cross-seller search only through `search` module query builder |
| Tests | Integration test per seller-owned table: seller A cannot read/update seller B row via API or SQL with RLS role |

Note: connection pooling with `set_config(..., true)` (transaction-local) is mandatory; session-level `SET` leaks between pooled requests.

### 9.8 ID strategy

| Item | Rule |
|---|---|
| Internal PK | UUIDv7, generated in application (PG 17 has no `uuidv7()`; PG 18 adds it, ADR-003 evaluates upgrade). Assumption: `com.github.f4b6a3:uuid-creator` or 20-line in-house generator; verify license and maintenance before adopting |
| Public ID | same UUID in API; no sequential ids exposed (enumeration) |
| Human IDs | `order_no` = `KV-YYYYMMDD-` + 6-digit sequence from `order_no_seq` (support, bank transfers); unique, not used as PK |
| Payment refs | `payment_intent.id` = Toss `Idempotency-Key`; `toss_payment_key` stored UNIQUE |
| Money idempotency | `idempotency_key(key, principal_id, route, request_hash, status, body, created_at)` UNIQUE (key, principal_id), 24 h (ADR-004) |
| Size tradeoff | UUID 16 B vs bigint 8 B; accepted. Assumption: index bloat fine at 50M rows |

### 9.9 Migration strategy (Flyway)

| Rule | Detail |
|---|---|
| Naming | `V{n}__{snake}.sql`, never edit an applied migration (ADR-003, naming table) |
| Direction | forward-only; rollback = new forward migration |
| Expand / contract | 1) add nullable column or new table, 2) dual-write (app), 3) backfill in batches of 10k with sleep, 4) switch reads, 5) drop in a later release (≥1 release gap) |
| Locking | every migration starts `SET lock_timeout = '3s'`; indexes `CREATE INDEX CONCURRENTLY` in a non-transactional migration (Flyway: `-- flyway:executeInTransaction=false`; Assumption: supported by the Flyway version pinned) |
| Ordering in deploy | migration runs as one-off ECS task before new API tasks start; old and new code must both work with the expanded schema |
| Environments | dev applies on merge; stg/uat/prod on promotion; prod requires owner approval (`prod` environment) |
| Rehearsal | each prod migration rehearsed on a restored PITR copy in stg, timed, recorded in PR |
| Seed data | reference data (categories, roles, permissions, fee_policy v1) as repeatable migrations `R__` only for idempotent seeds; no test data in prod |
| Testing | Testcontainers PostgreSQL 17 runs all migrations on empty DB and on V1–V6 snapshot (prior art) |

### 9.10 Read replicas and read routing

| Stage | Setup | Routing rule |
|---|---|---|
| T0 | none | single writer |
| T1 | 1 RDS read replica (same region, Assumption: nonprod none) | `@Transactional(readOnly = true)` on catalog listings, seller dashboards, reports; route via dedicated DataSource |
| T3 | Aurora cluster + replicas | same rules |

Never read from replica: checkout, payment confirm, stock, ledger, anything within a user's write-then-read (read-your-writes). Replica lag budget: <2 s (Assumption), exposed in `/actuator` metrics; if lag >5 s, route dashboards to primary and alarm.

### 9.11 Backup and retention summary

| Data | Mechanism | Retention (Assumption unless noted) |
|---|---|---|
| RDS | PITR (prod 35 d, stg 7 d) + AWS Backup daily, 35-day vault (ADR-040) | as stated |
| Media | S3 versioning + object lock (prod) | 90 d noncurrent versions |
| Orders, payments, ledger, settlement records | RDS | 5 y (전자상거래법 record duties; verify, §9.12) |
| Audit | RDS monthly partitions → S3 Object Lock after 13 months | 5 y |
| Analytics raw | S3 | 13 months hot, then Glacier IR |
| Logs | CloudWatch | 30 d prod, 7 d nonprod (ADR-027) |

### 9.12 Open items (DB)

| Item | Owner | Note |
|---|---|---|
| Confirm record retention periods for orders/payments/complaints/ads | owner + tax adviser | Assumption: 5 y / 3 y / 6 mo; verify statute text |
| Valkey Seoul availability | architect | A3, before T1 |
| PG 18 upgrade window | architect | ADR-003 Assumption; gives native `uuidv7()` |
| Choose UUIDv7 library | architect | license check |

---

## 10. API Architecture

### 10.1 Contract-first workflow

| Step | Artifact | Tool | Gate |
|---|---|---|---|
| 1 | `backend/api/openapi.yaml` (OpenAPI 3.1), reviewed as code | editor | PR review; CODEOWNERS on `payment/`, `settlement/`, `auth/` paths |
| 2 | `oasdiff breaking` vs `main` | CI (ADR-004) | any breaking change under `/v1` fails |
| 3 | Java server interfaces generated from spec (openapi-generator, Spring, delegate pattern) | Gradle task | controllers implement generated interfaces; hand-written `@RequestMapping` disallowed by ArchUnit |
| 4 | TypeScript client in `packages/api` (generated, typed) | openapi-typescript + thin fetch wrapper | consumed by app, console, web |
| 5 | Contract tests against running API | Testcontainers + spec validator | fail on undocumented response/field |
| 6 | Swagger UI | springdoc in dev/stg only | disabled in prod |

Challenge C1 (see §8.9): ADR-002 says springdoc generates the spec from code. This section uses the spec-first reading of at-a-glance row 10 and ADR-004. Owner to confirm.

### 10.2 Resource model and paths

| Domain | Base path | Examples |
|---|---|---|
| Auth | `/v1/auth/*` | `POST /v1/auth/otp/send`, `POST /v1/auth/otp/verify`, `POST /v1/auth/login`, `POST /v1/auth/refresh`, `POST /v1/auth/passkeys` |
| Me | `/v1/me` | `GET /v1/me`, `GET /v1/me/permissions`, `PATCH /v1/me` |
| Catalog | `/v1/products` | `GET /v1/products?categoryId=&cursor=`, `GET /v1/products/{id}` |
| Search | `/v1/search` | `GET /v1/search/products?q=&locale=` |
| Cart | `/v1/cart` | `PUT /v1/cart/items/{skuId}` |
| Orders | `/v1/orders` | `POST /v1/orders` (Idempotency-Key), `GET /v1/orders/{id}`, `POST /v1/orders/{id}/cancel` |
| Payments | `/v1/payments` | `POST /v1/payments/confirm`, `POST /v1/payments/{id}/refunds` |
| Seller | `/v1/seller/*` | `POST /v1/seller/products`, `GET /v1/seller/orders`, `GET /v1/seller/payouts`, `GET /v1/seller/settlements` |
| Seller onboarding | `/v1/seller-applications` | `POST /v1/seller-applications` (grants SELLER after review) |
| Payouts (admin) | `/v1/seller-payouts` | `POST /v1/seller-payouts/{id}/approve` (step-up) |
| Ads | `/v1/ads` | `GET /v1/ads/placements/{code}`, `POST /v1/ads/campaigns`, `POST /v1/ads/impressions` (batched) |
| Content | `/v1/content` | `GET /v1/content/pages/{slug}?locale=` |
| Notifications | `/v1/notifications` | `GET /v1/notifications`, `PUT /v1/consents` |
| Console | `/v1/admin/*` | `GET /v1/admin/audit-logs`, `POST /v1/admin/change-requests`, `POST /v1/admin/feature-flags/{key}` |
| System | `/v1/system` | `GET /v1/system/health` (public minimal), readiness at `/actuator/health/readiness` (internal) |

Rules: plural kebab nouns (ADR naming table); actions as sub-resource `POST …/{id}/{verb}` only when no CRUD fits; no verbs in collection paths.

### 10.3 Versioning and deprecation

| Rule | Detail |
|---|---|
| Path | `/v1` only; `/v2` created only for breaking change |
| Non-breaking (allowed in v1) | new optional request fields, new response fields, new endpoints, new enum values documented as open enums (clients must ignore unknown) |
| Breaking (needs `/v2`) | removing/renaming field, type change, stricter validation, changed semantics |
| Deprecation | `Deprecation` (RFC 9745) and `Sunset` (RFC 8594) headers; min 12 months overlap because store binaries pin old clients (Assumption) |
| Mobile | JS-only OTA cannot fix old native binaries; minimum supported app version exposed in `/v1/system` and enforced by `X-App-Version` check for critical routes |

### 10.4 Authentication and authorization

| Aspect | Rule |
|---|---|
| Transport | HTTPS only; HSTS at Cloudflare; TLS 1.2+ |
| Access token | `Authorization: Bearer <JWT>`, ES256, 15 min (staff 5 min per C5), `kid` header, JWKS `/.well-known/jwks.json` |
| Claims | `sub`, `sid` (session family), `roles` (informational), `iat`, `exp`, `aud=kovil-api`, `iss` |
| Permissions | not in JWT; `/v1/me/permissions` + server check via 30 s cache of `role_permission` |
| Refresh | opaque, 30 d, rotating; reuse ⇒ family revoke; mobile SecureStore; web HttpOnly SameSite=Strict on `api.<domain>` |
| Unauthenticated | `401` problem+json; `WWW-Authenticate: Bearer` |
| Authorization failure | `403` with code `AUTH_FORBIDDEN`; never reveal existence of other users' resources (use `404`) |
| Deny by default | Spring Security `anyRequest().denyAll()` baseline; each controller declares permission |
| Seller routes | require `SELLER` grant on every request (server check); client gating is UX only (ADR-005) |
| Staff routes | separate issuer/audience `kovil-console`, passkey/TOTP session (ADR-010); cannot call `/v1/seller/*` unless also SELLER |
| Service-to-service | none at MVP (single deployable); worker uses IAM task role, no HTTP calls to API |

### 10.5 Pagination, filtering, sorting

| Rule | Detail |
|---|---|
| Style | cursor: `?cursor=&limit=` (ADR-004); `limit` default 20, max 100 |
| Cursor | opaque base64url of `(sort_value, id)`; signed (HMAC) to prevent tampering; expires 24 h |
| Response | `{ "items": [...], "nextCursor": "…" \| null }` |
| Sorting | whitelisted fields per endpoint; `sort=-created_at` style; unknown sort ⇒ `400 VALIDATION_FAILED` |
| Filtering | explicit query params per endpoint (no generic filter DSL at MVP) |
| Offset | not supported on public APIs (deep-page cost); admin tables may use offset up to 10k |

### 10.6 Idempotency

| Aspect | Rule (ADR-004 + C7) |
|---|---|
| Header | `Idempotency-Key: <UUID>` (required) on `POST /v1/orders`, `POST /v1/payments/confirm`, `POST /v1/payments/{id}/refunds`, `POST /v1/seller-payouts/*`, `POST /v1/seller/*` money routes |
| Storage | `idempotency_key` table (§9.8), keyed by `(key, principal_id)`, 24 h |
| Same key, same body | return stored response (status + body), add `Idempotent-Replayed: true` |
| Same key, different body | `422 IDEMPOTENCY_KEY_REUSED` |
| Same key, in flight | `409 IDEMPOTENCY_IN_PROGRESS` with `Retry-After: 1` |
| Toss calls | our `payment_intent.id` is the Toss `Idempotency-Key` (UUID v4 recommended by Toss; tech-brief §1: up to 300 chars, valid 15 days) |
| Webhooks | inbound dedupe (§10.7), not Idempotency-Key |

### 10.7 Webhooks

| Direction | Source/target | Rule |
|---|---|---|
| Inbound | Toss `PAYMENT_STATUS_CHANGED` and other payment/payout events | verify `tosspayments-webhook-signature` against raw body; store raw in `webhook_inbox` (unique `provider, dedupe_key`); return `200` within 1 s target (hard limit 10 s); process asynchronously in worker; re-fetch by `paymentKey`/`orderId` before any state change |
| Inbound | SOLAPI delivery reports | same pattern; dedupe by message id |
| Dedupe key | `transmissionId` if the header is confirmed; else `paymentKey + status + timestamp` (ADR-004 fallback). Tech-brief header claims UNVERIFIED: verify against live docs before implementing |
| Retry | Toss retries up to 7 times at 1,4,16,…,4096 min; our handler must be idempotent |
| Outbound (sellers, third parties) | not in MVP. Later: signed `HMAC-SHA256` with per-subscription secret, exponential retry 6 tries, DLQ (Assumption; same pattern as notify) |
| Replay | `webhook_inbox` rows kept 90 d |

### 10.8 Errors (RFC 9457)

Response: `Content-Type: application/problem+json`.

| Field | Rule |
|---|---|
| `type` | `https://api.<domain>/problems/{code-lowercase}` (stable URI) |
| `title` | short English, not localized |
| `status` | HTTP status |
| `detail` | localized per `Accept-Language` (ICU, ADR-029) |
| `instance` | request path |
| `code` | SCREAMING_SNAKE namespaced, e.g. `ORDER_STOCK_INSUFFICIENT` (naming table) |
| `requestId` | from `traceId` (W3C) |
| `errors[]` | validation only: `{ "field": "amountKrw", "code": "MIN", "message": "…" }` |

Forbidden: stack traces, SQL, vendor raw bodies (Toss error text is mapped to our codes), internal class names. Vendor errors map to `PAYMENT_DECLINED`, `PAYMENT_TIMEOUT`, `PAYMENT_CONFIRM_FAILED` etc.

Status mapping: 400 validation; 401 auth; 403 permission; 404 not found or hidden; 409 state conflict; 422 business rule (e.g. idempotency reuse, `FEE_POLICY_NOT_EFFECTIVE`); 429 rate limit; 503 dependency down with `Retry-After`.

### 10.9 Rate limits

| Scope | Limit (Assumption; tune in load test) | Enforced at |
|---|---|---|
| Global per IP (public GET) | 300 req/min | Cloudflare rule |
| Login per IP and per account | 5 failures / 15 min, then Turnstile | Cloudflare + app Bucket4j |
| OTP send per phone | 3 / 10 min (ADR-041) | app; Turnstile on send |
| OTP verify attempts | 5 per challenge, 5 min TTL (ADR-009) | app |
| Checkout per account | 10 `POST /v1/orders` / min | app |
| Search per IP | 60 / min | Cloudflare + app |
| Seller bulk import | 10 jobs / h per seller | app |
| Ads impression ingest | batched, 1 request per 10 impressions minimum, 600 req/min per token | app (never one row per request) |

Response: `429` problem+json, `Retry-After`, IETF `RateLimit` / `RateLimit-Policy` fields.

### 10.10 Observability and tracing at the API

W3C `traceparent` accepted and returned; `X-Request-Id` echoed; logs JSON with `traceId`, hashed `userId` (ADR-027, ADR-039); PII scrubbed in logback.

### 10.11 BFF and GraphQL decision

| Option | Decision | Reason |
|---|---|---|
| GraphQL public | Rejected (ADR-004 row 10) | cache and complexity cost, no solo gain |
| Per-client BFF service | Rejected | extra deployable; contradicts ADR-001 |
| Composite REST view endpoints | Allowed: `GET /v1/views/home`, `GET /v1/views/product/{id}` owned by `catalog` + `ads` + `content` | cuts mobile round trips; implemented as read-only module APIs |
| Next.js server routes | Only for `apps/web` SEO rendering; call `/v1` with public scope | no secrets in web |
Reopen trigger: >3 clients with divergent field needs or home-screen p95 >800 ms after caching.

### 10.12 Endpoint catalog detail (MVP)

| Route | Method | Auth | Idempotent | Rate class |
|---|---|---|---|---|
| `/v1/auth/otp/send` | POST | anon | no | OTP send |
| `/v1/auth/otp/verify` | POST | anon | no | OTP verify |
| `/v1/auth/refresh` | POST | refresh cookie/body | rotation | login |
| `/v1/products` | GET | anon | — | public GET |
| `/v1/search/products` | GET | anon | — | search |
| `/v1/cart/items/{skuId}` | PUT | anon/guest token | yes (PUT) | default |
| `/v1/orders` | POST | CUSTOMER | required | checkout |
| `/v1/payments/confirm` | POST | CUSTOMER | required | checkout |
| `/v1/payments/{id}/refunds` | POST | CUSTOMER (own) / STAFF | required | default |
| `/v1/seller/products` | POST | SELLER | optional | default |
| `/v1/seller-payouts/{id}/approve` | POST | ADMIN + step-up | required | admin |
| `/v1/admin/change-requests` | POST | DEVELOPER | required | admin |
| `/v1/ads/impressions` | POST | anon (pixel token) | batch id | ingest |

---

## 11. Service Architecture

### 11.1 Modular monolith layout

Deployable: `backend/` Gradle multi-project. One Spring Boot app, Modulith modules = packages under `com.kovil.{module}` (ADR-001). Each module:

```
com.kovil.{module}/
  api/          public types and facades; the ONLY package other modules may import
  internal/     services, JdbcClient repositories, mappers (never imported cross-module)
  event/        published domain events (contract, versioned)
  web/          controllers implementing generated interfaces (delegates call api/)
```

Shared kernel (`com.kovil.shared`, allowed): ids (UUIDv7), `Money` (KRW long), `Problem` error types, `Principal`, `Clock`, pagination cursor codec. No business logic.

### 11.2 Module catalog (bounded contexts)

| Module | Bounded context | Owns tables | Publishes | Consumes | Sync API used by | Extraction score (1–5) |
|---|---|---|---|---|---|---|
| auth | identity, sessions, tokens | `identity`, `refresh_token`, `otp_challenge`, `passkey` | UserRegistered, UserLoggedIn, SessionRevoked | — | all (principal) | 2 |
| user | profile, addresses, consents | `user`, `user_role`, `address`, `consent` | UserUpdated, ConsentChanged | UserRegistered | order, notify | 1 |
| seller | seller profile, KYC, grant | `seller_profile`, `seller_identity_doc`, `seller_application` | SellerApproved, SellerSuspended | UserRegistered | catalog, settlement | 2 |
| catalog | products, variants, SKUs, price, media | `product*`, `sku`, `price`, `category`, `product_media` | ProductChanged, SkuPriceChanged | SellerSuspended | cart, order, web (views) | 2 |
| search | indexing, query, ranking | `search_document` view or index | — | ProductChanged | web, customer | 4 (first OpenSearch candidate) |
| cart | cart and lines | `cart`, `cart_item` | — | SkuPriceChanged (for display only) | order (read) | 1 |
| order | checkout saga, seller orders, fulfilment | `orders`, `seller_order`, `order_item`, `shipment`, `return_request`, `idempotency_key`, `checkout_saga`, `order_no_seq` | OrderPlaced, OrderPaid, OrderShipped, OrderConfirmed, OrderCancelled, ReturnRequested | PaymentConfirmed, PaymentFailed, RefundIssued, StockReserved | customer, seller, console | 3 |
| inventory | stock, reservations | `inventory_level`, `stock_reservation` | StockReserved, StockReleased, StockLow | OrderPlaced, OrderCancelled, OrderPaid | order (command API) | 2 |
| payment | intent, Toss integration, refunds | `payment_intent`, `payment`, `payment_refund`, `webhook_inbox` (payment kind) | PaymentConfirmed, PaymentFailed, RefundIssued | OrderPlaced (opens intent) | order (command API) | 3 (PCI scope boundary) |
| settlement | ledger, fee policy, payouts, recon | `ledger_account`, `journal`, `ledger_entry`, `fee_policy`, `payout`, `payout_item`, `settlement_line`, `recon_break` | JournalPosted, PayoutRequested, PayoutSent, PayoutFailed, ReconBreakDetected | OrderConfirmed, PaymentConfirmed, RefundIssued | console (approve), seller (read) | 3 |
| address | addresses, juso proxy | — (uses `user.address`) | — | — | customer | 1 |
| review | reviews, ratings | `review`, `review_media` | ReviewPublished, ReviewHidden | OrderConfirmed | catalog views | 1 |
| promo | promotions, coupons, rules | `promotion`, `coupon`, `coupon_wallet`, `promotion_rule` | CouponIssued, PromotionActivated | OrderPlaced (apply), OrderCancelled (restore) | order (pricing API) | 2 |
| ads | placements, campaigns, creatives, auction, impressions | `placement`, `campaign`, `campaign_slot`, `auction_rule`, `creative`, `ad_html_artifact` | CampaignActivated, CampaignBudgetExhausted | OrderPaid (attribution), SellerSuspended | web, customer (serve) | 4 (serving path) |
| notify | consent, templates, channels | `notify_template`, `notify_message`, `notify_receipt` | NotificationSent, NotificationFailed | many (opt-in) | — | 3 |
| content | CMS pages, blocks, translations | `content_page`, `content_block`, `content_translation` | ContentPublished | — | web, customer | 2 |
| ai | model gateway, PII redaction, usage | `ai_usage` | — | ProductChanged (embeddings) | search, support (later) | 3 |
| audit | append-only audit | `audit_log` | — | all privileged-write events | console | 2 |
| admin | console-facing read models, approvals, change requests | `change_request`, `approval` | ChangeRequestApplied | — | console | 1 |
| system | settings, feature flags, health | `system_setting`, `feature_flag` | SettingChanged, FlagChanged | — | all (via cache) | 1 |
| integration.toss | Toss adapter | — | — | — | payment, settlement | 2 |
| integration.solapi | SOLAPI adapter | — | — | — | notify, auth | 1 |
| integration.juso | juso adapter (server key, masked logs) | `juso_cache` | — | — | address | 1 |

Assumption: extraction scores are judgement. Score 4 = measured candidate once triggers met (§11.9).

### 11.3 Dependency rules (enforced)

| Rule | Enforcement |
|---|---|
| Only `api/` and `event/` packages are imported across modules | Modulith `verify()` + ArchUnit (ADR-001) |
| No cycles between modules | Modulith cycle check in CI |
| `payment` never imports `order.internal`; order calls payment through `payment.api` command | ArchUnit |
| `settlement` depends only on events and `ledger` commands, never on `order` tables | ArchUnit + table ownership test |
| `integration.*` adapters are called only by owning context | ArchUnit |
| `system` read via cache by all modules, never writes business data | review rule |

```mermaid
flowchart LR
  order --> payment
  order --> inventory
  order --> promo
  order --> cart
  cart --> catalog
  catalog --> seller
  payment --> integration_toss["integration.toss"]
  settlement -. events .-> order
  settlement -. events .-> payment
  settlement --> integration_toss
  notify --> integration_solapi["integration.solapi"]
  address --> integration_juso["integration.juso"]
  ads -. events .-> order
  ai -. events .-> catalog
  search -. events .-> catalog
  web_views["views (read)"] --> catalog
  web_views --> ads
  web_views --> content
  auth --> user
```

Dotted = asynchronous event only. Solid = synchronous `api` call. No other edges allowed.

### 11.4 Transaction and integration rules

| Rule | Detail |
|---|---|
| Local transactions | `@Transactional` per module service method; outbox row written in the same transaction (Modulith event publication) |
| External HTTP | never inside an open DB transaction; pattern = short tx → call → short tx (§8.5) |
| Cross-module writes | through command API of owner module, same JVM, same tx only when the owner is the same bounded context (order→inventory is allowed to share a tx because both are in the checkout saga; document per call) |
| Timeouts | Toss/SOLAPI/juso: connect 2 s, read 5 s (Assumption), with circuit breaker (Resilience4j, Assumption) |
| Retries | only idempotent operations; Toss confirm retried with same `payment_intent.id` |

### 11.5 Event catalog

Naming: `{Aggregate}{PastTense}` (ADR naming table). Envelope: `{ id (UUIDv7), type, version, occurredAt, aggregateId, sellerId?, locale?, payload }`. Schema versioned in `event/` package and in `docs/events/` (future).

| Event | Producer | Key payload | Consumers | Delivery | Notes |
|---|---|---|---|---|---|
| UserRegistered | auth | userId, locale, country | user, seller, notify | outbox → SQS | |
| SellerApproved | seller | sellerId, userId | catalog, settlement, console | outbox → SQS | triggers SELLER grant |
| SellerSuspended | seller | sellerId | catalog, ads, order | outbox → SQS | pauses listings |
| ProductChanged | catalog | productId, changedFields | search, ai, web (ISR purge) | outbox → SQS | web purge via worker call |
| SkuPriceChanged | catalog | skuId, priceKrw | cart, search | outbox → SQS | |
| OrderPlaced | order | orderId, sellerOrders[] | inventory, payment, promo | outbox → SQS | payment intent created |
| StockReserved / StockReleased | inventory | skuId, qty, orderId | order | in-process (same tx) or outbox | |
| PaymentConfirmed | payment | orderId, paymentId, amountKrw | order, settlement | outbox → SQS | |
| PaymentFailed | payment | orderId, code | order, inventory | outbox → SQS | triggers stock release |
| OrderPaid | order | orderId, sellerOrderIds | inventory (commit), ads (attribution), notify | outbox → SQS | |
| OrderShipped | order | sellerOrderId, carrier | notify | outbox → SQS | |
| OrderConfirmed | order | sellerOrderId, confirmedAt | settlement, review, promo | outbox → SQS | 구매확정 starts payable clock |
| OrderCancelled | order | orderId | inventory, payment, promo | outbox → SQS | |
| RefundIssued | payment | refundId, amountKrw | settlement, order | outbox → SQS | |
| JournalPosted | settlement | journalId, type | audit | outbox → SQS | |
| PayoutRequested / PayoutSent / PayoutFailed | settlement | payoutId, sellerId, amountKrw | notify, console | outbox → SQS | |
| ReconBreakDetected | settlement | breakId, kind | console, notify (ops) | outbox → SQS | alert channel |
| CampaignActivated / CampaignBudgetExhausted | ads | campaignId | console, notify (seller) | outbox → SQS | |
| ImpressionBatchIngested | ads | batchId, count | analytics (S3 writer) | direct write, not outbox | high volume (§11.6) |
| ReviewPublished / ReviewHidden | review | reviewId, productId | catalog views | outbox → SQS | |
| CouponIssued | promo | couponId, userId | notify | outbox → SQS | |
| ContentPublished | content | pageId, locales | web | outbox → SQS | triggers ISR revalidate |
| ChangeRequestApplied | admin | settingKey | audit | outbox → SQS | |
| SettingChanged / FlagChanged | system | key | all (cache bust) | outbox → SQS | cache TTL 30 s anyway |

Ordering: SQS standard is at-least-once, unordered. Consumers must be idempotent and tolerate reordering (use `aggregateVersion` for last-writer-wins where relevant). If a consumer needs order (e.g. ledger posting), it posts by `journalId` idempotency, not arrival order. Assumption: FIFO queues not needed at MVP.

### 11.6 Outbox and event delivery

| Stage | Mechanism |
|---|---|
| Write | Modulith `event_publication` row inserted in the domain transaction |
| Publish in-process | Modulith listeners run after commit (`@TransactionalEventListener` semantics) for same-JVM consumers |
| Externalize | worker relay: custom `EventExternalizer` publishes to SQS per consumer group (Assumption: custom adapter; verify Spring Modulith externalization support for SQS before adopting a starter) |
| Completion | mark complete after SQS ack; failed rows retried by Modulith resubmit-on-restart and a 1-minute scheduler; exponential backoff, 10 tries, then DLQ table + alert |
| Cleanup | completed rows archived after 7 d (Modulith completion mode `ARCHIVE`, Assumption) |
| Consumer idempotency | `processed_message(consumer, message_id)` PK; insert in same tx as side effect |
| High-volume events | impressions/clicks never through outbox: API buffers in memory per task, flushes every 5 s or 500 rows to S3 (JSON.gz) and to `analytics_daily` aggregates via worker; loss tolerance documented (Assumption: <0.5 % loss on task crash acceptable for impressions, never for money events) |
| Ordering of DB and SQS | outbox removes dual-write race; SQS down ⇒ rows accumulate, alarm on oldest pending age >5 min |

### 11.7 Sagas

#### 11.7.1 Checkout saga (orchestrated by `order`)

| Step | Action | Compensation | State |
|---|---|---|---|
| S1 | create `orders` + `seller_order` rows (CREATED) | cancel | `CHECKOUT_STARTED` |
| S2 | reserve stock (`inventory` command, TTL 15 min) | release | `STOCK_HELD` |
| S3 | apply promo (`promo.api`), recompute totals server-side | remove coupon lock | `PRICED` |
| S4 | create `payment_intent` (`payment` command) | expire intent | `INTENT_CREATED` |
| S5 | client pays via Toss SDK | — | — |
| S6 | confirm: amount check ⇒ Toss confirm (no DB tx open) ⇒ tx: payment PAID + journal `payment_confirmed` + `OrderPaid` event | if DB write fails after Toss success: retry write with same key; if still failing: cancel Toss payment (refund) and alert | `PAID` |
| S7 | worker: commit reservation, notify seller | — | `FULFILMENT` |
| Timeout | intent expires 15 min or Toss reports failure | release stock, mark FAILED | `FAILED` |

Invariant: money moves only after `PAID`; stock commit only after `PAID`; every saga state change is an audit-able row (`checkout_saga` table, order module).

#### 11.7.2 Settlement saga (orchestrated by `settlement`, daily)

| Step | Action | Failure handling |
|---|---|---|
| R1 | release: `order_confirmed` journal moves `buyer_receivable` to `seller_payable:{id}` where `release_at ≤ now` | idempotent by `journalId` |
| R2 | build payout batch per seller (≤100 requests per Toss call); scheduled business day | batch split on error |
| R3 | step-up approval for batches ≥ ₩5M (A11) and any new account (24 h hold, ADR-041) | pending until approved |
| R4 | submit Toss 지급대행 (JWE encrypted POST) with `payout.id` as key | timeout ⇒ status poll; never resubmit with new key |
| R5 | webhook or poll: SENT ⇒ journal `payout_sent` (`seller_payable` to `payout_clearing`, then to bank); FAILED ⇒ `payout_failed` journal reverses to `seller_payable` | notify seller |
| R6 | daily recon: settlement lookup (~09:00 D+1, 1,000 per page) vs `ledger` ⇒ `recon_break` | ops alert |

Compensation is ledger-only; payouts themselves are irreversible (tech-brief §1), so approval and hold are the control, not rollback.

#### 11.7.3 Refund saga (orchestrated by `payment`, triggered by `order`)

Steps: validate refundable amount (≤ payment − refunds) ⇒ Toss cancel with refund key ⇒ journal `refund_issued` (`seller_payable` reduced, `refund_payable` cleared) ⇒ `RefundIssued` ⇒ inventory restock for returned items ⇒ notify. Failure at Toss ⇒ no journal, retry with same key; ambiguous ⇒ poll by paymentKey.

### 11.8 Service-level tests and quality gates

| Gate | Tool | Threshold |
|---|---|---|
| Module boundaries | Modulith `verify()` + ArchUnit | 0 violations |
| Coverage | JaCoCo | ≥80 % on `order`, `payment`, `settlement`, `auth` (ADR-002) |
| Money tests | property tests on ledger balance and fee rounding | required before settlement epic merges |
| Saga tests | Testcontainers, fault injection at each step (Toxiproxy or stub Toss) | every step has a failure test |
| Contract | `oasdiff` + generated-client compile | 0 breaking |
| Load | k6 against stg (Assumption) before T1 | p95 checkout <800 ms at target rps |

### 11.9 Extraction criteria

Extract a module to a separate service only when all three hold: (a) a measured bottleneck or independent release cadence (metric evidence in ADR), (b) its tables have a single owner and no cross-module joins, (c) its events already flow through SQS, so the seam is a queue.

| Candidate | Trigger (measured) | Seam | Data move |
|---|---|---|---|
| search | OpenSearch in use and indexing lag >60 s | `ProductChanged` queue | index only, no OLTP |
| ads serving | impression/serve p95 >100 ms or >5k rps | `ads.api` serve endpoint behind CDN/edge cache | campaign read model copied |
| notify | >3 consumers or send volume >1M/day | `NotificationRequested` queue | consent table replicated read-only |
| payment | PCI scope change or second PG | `payment.api` commands | payment tables move with ledger link by id |
| settlement | payout volume >10k/day or regulatory isolation | journal events | ledger moves with payouts |
| ai | model hosting needs GPU | `AiProvider` port already in place | none |

Not extracted early: order, catalog, cart, auth (high coupling; cost > benefit at MVP).

### 11.10 Operational topology of services

| Process | Role flag | Scale | Health |
|---|---|---|---|
| api | `role=api` | ALB target group | `/actuator/health/readiness` |
| worker | `role=worker` | single consumer per queue (prod: 2 tasks; leader lock for schedulers via DB advisory lock) | queue depth and oldest pending age |
| scheduler jobs | in worker | `pg_try_advisory_lock` per job name | last-success timestamp metric |

Scheduler jobs at launch: outbox relay, stock reservation expiry (1 min), payout batch (daily 09:00 KST + business-day check), settlement recon (09:30 KST), partition maintenance (daily), webhook inbox retry (1 min), audit archive (monthly), ISR purge on content/product events.

### 11.11 Challenges and open questions (section 11)

| # | Item | Detail |
|---|---|---|
| C11 | Module list vs ADR-001 | ADR-001 names `admin`, `system`, `content`, `ai`, `audit`; this file adds `inventory` (split from `order`), `seller` split, and `notify` consent. Proposed: add `inventory` as sub-module of `order` boundary if team wants fewer modules; keeps ownership of `stock_reservation` clear either way |
| C12 | Modulith externalization to SQS | Not verified as built-in. Assumption: custom adapter. Verify before ADR-007 implementation |
| C13 | Checkout saga tx sharing | `order` and `inventory` share a tx on S2; this is the only cross-module tx allowed; needs owner ADR if more appear |
| C14 | Impression loss budget | Assumption: <0.5 % on crash acceptable for impressions; owner must accept |

Open questions: O5 approval threshold ₩5M (A11) with tax adviser; O6 partner revenue share model (settlement sub-ledger for partner campaigns); O7 domain-related sandbox origin (C6).
