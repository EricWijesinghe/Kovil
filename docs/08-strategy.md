# KOVIL 08 · Strategy (scaling, cost, risk, debt, expansion)

Status: Draft v1 · 2026-12-07 · Binding input: `00-decisions.md` (ADR refs below). Sections 32–36 only. Cross-refs by filename: `01-business.md` (market, wedge), `02-requirements.md` (features), `03-architecture.md` (module detail), `04-platform.md` (apps, console, web), `05-roadmap.md` (phases, milestones M1–), `06-operations.md` (SLOs, runbooks, on-call), `07-growth.md` (acquisition, CAC, referral).
Style: `Assumption:` = unverified. Prices marked `est.` come from recalled AWS list prices, not a live price fetch; re-price in AWS Pricing Calculator before any billable apply (ADR-045 gate).

---

## 32. Long-Term Scaling Strategy

### 32.1 Load model (all figures Assumption unless ADR)

| Parameter | 10k MAU | 100k MAU | 1M MAU | 10M MAU |
|---|---|---|---|---|
| MAU | 10,000 | 100,000 | 1,000,000 | 10,000,000 |
| DAU (20 % of MAU) | 2,000 | 20,000 | 200,000 | 2,000,000 |
| Orders / MAU / year | 2.5 | 2.5 | 2.5 | 2.5 |
| Orders / month | ~2.1k | ~21k | ~208k | ~2.08M |
| Orders / day (avg) | ~70 | ~700 | ~6.8k | ~68k |
| API requests / DAU / day | 40 | 40 | 40 | 40 |
| API req / day | 80k | 800k | 8M | 80M |
| Avg RPS | ~1 | ~9 | ~93 | ~926 |
| Peak RPS (×5 avg) | ~5 | ~46 | ~463 | ~4,630 |
| Origin peak RPS after CDN (80 % hit on catalog/media) | ~1 | ~9 | ~93 | ~926 |
| Live SKUs | 5k | 150k | 1.5M | 12M |
| Sellers | 300 | 2,000 | 10,000 | 25,000 |
| Events / month (40 per DAU / day) | 2.4M | 24M | 240M | 2.4B |
| Ledger rows / month (~6 per order) | 12.5k | 125k | 1.25M | 12.5M |

Sale-day multiplier: ×20 on order rate for 2 h (Assumption; flash-sale pattern).

### 32.2 Bottleneck forecast by stage

| Component | 10k | 100k | 1M | 10M | First action |
|---|---|---|---|---|---|
| API compute (ECS Fargate, ARM64) | 2 tasks | 3–4 tasks | 8–12 tasks, 2 vCPU | 40+ tasks | Raise Fargate vCPU quota early (Assumption: new-account quota is single-digit vCPU) |
| JDBC connections | 20/task, fine | ~80 total; add RDS Proxy at ≥3 tasks | ~300 → Proxy mandatory | Per-shard pools | RDS Proxy (ADR-003 JdbcClient, no change) |
| Primary DB writes | trivial | ~50 writes/s peak | ~2k writes/s at sale peak | sale peak ~20k writes/s | Hot-SKU stock row contention: `UPDATE … WHERE qty >= n RETURNING` per SKU; batch sale events |
| DB size growth | <10 GB | orders ~1 GB/yr; events ~50 GB/yr | orders ~12 GB/yr; events ~0.6 TB/yr | orders ~120 GB/yr; events ~7 TB/yr | Events leave PG by 100k stage (below) |
| Search | PG FTS fine | ~150k SKUs: borderline (ADR-003 trigger 100k) | OpenSearch (domain, smallest node → 3 nodes) | OpenSearch multi-AZ cluster | Load-test at 100k SKUs to confirm PG FTS p95 |
| Analytics `events` | partitioned table | ~24M rows/mo → ADR-003 100M trigger hit in ~4 mo | 240M rows/mo: S3 Parquet + Athena mandatory | 2.4B rows/mo: Firehose/Iceberg-style partitions | Challenge to ADR-003 (section 36 C2) |
| Cache / rate limit | Caffeine + Cloudflare rules | Valkey needed (≥2 tasks ⇒ per-task limits multiply by N) | Valkey cluster (sessions, limiter, ad cache) | Valkey cluster + per-shard keys | Challenge to ADR-003/041 (C1) |
| Ads serving (homepage/category banners) | per-request DB OK | must be cached 60 s | per-request DB forbidden: precomputed placements in Valkey + CDN | separate serving path (extracted) | Ads read model (ADR-036) |
| Media (listing images) | S3 + CF | ~0.75 TB cumulative | ~3.75 TB cumulative (1.5M SKUs × 5 × 500 KB) | ~30 TB; egress dominates | CF cache hit ratio is the cost lever (section 33) |
| Notifications | SMS OTP only | OTP + order alerts via push first | Push-first (Expo Push free); SMS cost is the bottleneck, not throughput | same, plus email | Consent + channel routing (ADR-034) |
| Payouts (지급대행) | weekly batch | ~2k sellers/week: 20 batches | ~10k sellers: 100 batches/week | ~25k sellers: 250 batches/week | Batches ≤100 req (Toss); reconciliation, not throughput, is the limit |
| Ledger reconciliation | daily job | daily job | daily job, partitioned by month | per-shard recon + global rollup | ADR-032 recon break table |

### 32.3 Stage architecture

| Stage | Compute | Data | Cache / search / events | Ops posture |
|---|---|---|---|---|
| 10k (launch-lean) | 1 API service (2 prod tasks, 2 AZ) + 1 worker task | RDS PG 17 Multi-AZ, PITR 35 d | Caffeine + Cloudflare; PG FTS; outbox + SQS | Solo; runbooks only |
| 100k | 3–4 API tasks, 2 worker types | + RDS Proxy, 1 read replica (catalog, order history reads) | Valkey; events → S3 (Parquet) daily; OpenSearch planned | Dashboards per module; on-call via alarm routing |
| 1M | 8–12 API tasks; workers per consumer group | Aurora PostgreSQL (writer + 2 readers); monthly partitions for `events`, `audit_log` (ledger unpartitioned, rev.1); archive >24 mo to S3 | OpenSearch (3 nodes); Athena for analytics; ads read model | First hire/contractor candidate; SLO-based paging |
| 10M | 40+ API tasks; ads serving and search as separate deploy units | Sharded OLTP (section 32.5); Aurora Limitless evaluated first | Valkey cluster; OpenSearch multi-AZ; CDN-first media | Multi-team; Cloudflare Enterprise evaluated (section 33) |

Mermaid: extraction seam (modules keep `api` packages; extraction = move package behind HTTP/SQS, no logic change).

```mermaid
flowchart LR
  subgraph Monolith[Spring Boot modular monolith]
    ORD[order + payment + settlement + ledger]
    CAT[catalog + cart + auth + user]
  end
  SRCH[search svc]:::later
  ADS[ads serving svc]:::later
  NTF[notify svc]:::later
  AI[ai svc]:::early
  CAT -- domain events via outbox --> SRCH
  ORD -- OrderPaid etc --> NTF
  ADS -. reads precomputed placements .- CAT
  AI -. PII-redacted calls only .- ORD
  classDef later fill:#eee,stroke:#999;
  classDef early fill:#dfe,stroke:#5a5;
```

### 32.4 Service extraction triggers

| Candidate | Measured trigger (any) | Earliest stage | Why extract | Keep in monolith |
|---|---|---|---|---|
| search | p95 search >300 ms, or >150k SKUs | 100k–1M | Separate scaling, OpenSearch | Catalog writes |
| ads serving | ad req >1k RPS peak, or ad p95 >50 ms | 1M | Read-heavy, cache-first | Ads campaign admin |
| notify | >3 consumer groups, or >1M msgs/day | 1M | Provider retries, rate limits | Consent registry (must be transactional with user) |
| ai | First production LLM call | Day of first LLM feature | Residency and cost isolation (ADR-037) | Nothing AI-critical in tx path |
| media processing | >50 uploads/min sustained | 100k | CPU-bound re-encode | Upload URL signing |
| payment / ledger / order | Never before 10M | 10M+ (only with sagas) | Transaction integrity (ADR-001) | All of it |
| auth | Partner SSO demand or >3 first-party apps | 10M | Token issuance scale | Until then |

Rule: extraction requires (a) trigger metric in Grafana/CloudWatch for 4 weeks, (b) ADR, (c) contract test (ADR-004 OpenAPI or event schema).

### 32.5 Data sharding and partitioning

| Step | Stage | Action | Cost / risk |
|---|---|---|---|
| 0 | 10k | Monthly partitions on `events`, `audit_log` from V1 (ADR-003; `ledger_entry` unpartitioned, rev.1) | Partition maintenance job |
| 1 | 100k | 1 read replica; RDS Proxy; events leave PG (S3 Parquet, Athena) | Replica lag: reads of order status must read primary |
| 2 | 1M | Aurora PostgreSQL; detach partitions >24 mo to S3 (keep statutory retention) | Migration window; expand/contract (ADR-003) |
| 3 | 10M | Shard key `customer_id` for `order`, `order_item`, `payment`, `ledger_entry` journals; catalog and seller reference data unsharded (replicated) | Cross-shard refunds and payouts need sagas |
| 3a | 10M | Evaluate Aurora Limitless first (Seoul in region list per brief); fallback = app-level 16 logical shards over 4 clusters | Limitless = less app change, less control; decide at ~5 TB |

Rules: no cross-shard transactions; per-shard outbox; seller payable is a projection table (not sharded by customer) fed by events; order IDs are UUIDv7 (time-sortable, ADR naming) so shards stay write-local.

Legal retention drives archive design (Assumption: 전자상거래법 시행령 requires ~5 years for contract and payment records; verify). Archive to S3 Parquet in ap-northeast-2, not Glacier in another region (ADR-038).

### 32.6 Multi-region and DR posture

| Phase | Posture | Trigger | Constraint |
|---|---|---|---|
| Stage 1 (now–1M) | Single region ap-northeast-2, Multi-AZ, PITR, AWS Backup 35 d | — | RPO 5 min / RTO 4 h (ADR-040) |
| Stage 2 | Warm standby in Tokyo (Aurora Global or cross-region snapshot copy) | 1M MAU or first SLA contract; ADR-038 amendment + PIPA disclosure | Transfer of PII abroad (PIPA art. 28-8) |
| Stage 3 | Active-active | Not planned | Residency + solo ops make it unjustified |

Fact: AWS has no second Korean region. "Multi-region in Korea" is not possible; DR outside Korea is the only option, which is why ADR-038 gates it.
Assumption: ap-northeast-2 has 4 AZs; use 2 for MVP (ADR-020), 3 at 1M.

### 32.7 Scale-by-config rules

- Desired count, task CPU/memory, RDS class, Valkey node type, OpenSearch node count are Terraform variables (ADR-020/022). No code branch by stage.
- Fargate Spot for nonprod and for idempotent workers at ≥100k (Assumption: ~60–70 % discount, est.).
- Savings Plans (Compute, 1-year, no upfront) only at ≥1M when baseline is stable (est. 20–30 % saving).

---

## 33. Cost Analysis

### 33.1 Unit prices used

| Item | Unit price | Status |
|---|---|---|
| Fargate ARM64 | ~$0.031 / vCPU-h; ~$0.0034 / GB-h | est. |
| ALB | ~$25 / mo base + LCU | est. |
| NAT gateway | ~$0.059 / h (~$43 / mo) + ~$0.059 / GB | est. |
| RDS PostgreSQL t4g.micro / t4g.small / t4g.medium Multi-AZ | ~$20 / ~$40 / ~$100 mo (single-AZ ×2 for Multi-AZ) + storage | est. |
| RDS Proxy | ~$0.015 / vCPU-h | est. |
| Aurora PostgreSQL r6g.xlarge | ~$400 / mo per instance + I/O | est. |
| ElastiCache Valkey cache.t4g.small | ~$25 / mo | est. |
| OpenSearch 3 × r6g.large.search | ~$400 / mo + storage | est. |
| S3 Standard | ~$0.025 / GB-mo; egress ~$0.11 / GB | est. |
| CloudWatch Logs ingest | ~$0.76 / GB | est. |
| Secrets Manager / KMS CMK | $0.40 / secret-mo / $1 / key-mo | est. |
| SQS standard | ~$0.40 / M requests | est. |
| Athena | ~$5 / TB scanned | est. |
| Cloudflare Pro | $25 / mo (ADR-021 + ADR-045) | ADR |
| Cloudflare Business / Enterprise | ~$200 / ~$2,000+ mo | UNVERIFIED |
| SOLAPI Basic | ₩29,000 / mo | brief (dated 2026-09-22) |
| SOLAPI per message | placeholder ₩20 | UNVERIFIED (brief conflicting) |
| Toss card PG fee | placeholder 3.0 % of GMV | UNVERIFIED |
| Toss payout fee | not modelled | UNVERIFIED |
| Apple Developer / Google Play | $99 / yr / $25 once | known; owner purchase (blocked) |
| Sentry | free tier; Team ~$26 / mo at scale | est. |
| Expo Push, Turnstile, Pages | free tier | est. |
| FX | ₩1,400 / $ | Assumption |

### 33.2 Monthly infra + SaaS by stage (USD, est. ±30 %)

| Line | Nonprod as designed | Launch prod (10k) | 100k | 1M | 10M |
|---|---|---|---|---|---|
| Compute (Fargate) | 30 | 45 (2 API + 1 worker, 0.5 vCPU / 1 GB) | 140 | 415 | 2,750 |
| Database (RDS / Aurora) | 55 (dev micro + stg small, single-AZ) | 110 (t4g.medium Multi-AZ, 50 GB) | 310 | 850 | 4,500 |
| Cache + proxy | 0 | 25 (Valkey) | 85 | 260 | 900 |
| Search (OpenSearch) | 0 | 0 | 0 | 450 | 2,500 |
| Load balancer (ALB) | 25 (shared) | 25 | 35 | 60 | 150 |
| NAT + data | 45 (1 NAT) | 90 (2 NAT, ADR-020) | 120 | 150 | 400 |
| S3 + misc storage / CDN egress | 5 | 15 | 40 | 200 | 5,000 (≈40 TB egress at 80 % cache) |
| Analytics (Firehose / Athena) | 0 | 0 | 20 | 400 | 2,000 |
| Observability (CloudWatch, X-Ray 10 %) | 15 | 40 | 150 | 400 | 3,000 |
| Security / ops AWS (KMS, Secrets, Backup, ECR, CloudTrail) | 27 | 40 | 60 | 120 | 300 |
| Queue (SQS) | 1 | 2 | 5 | 25 | 150 |
| Cloudflare | 0 (shared, Pages free) | 25 (Pro) | 25 (Pro) | 200 (Business, UNVERIFIED) | 2,000 (Enterprise, UNVERIFIED) |
| Sentry | 0 | 0 | 26 | 26 | 150 |
| SOLAPI (plan + OTP/alert volume) | 0 (sandbox) | 50 | 450 | 900 | 4,300 |
| SES email | 0 | 1 | 10 | 60 | 400 |
| Apple / Google amortised | 0 | 8 | 8 | 8 | 8 |
| Domain | 0 | 1 | 1 | 1 | 1 |
| **Total** | **~205** | **~477** | **~1,485** | **~4,525** | **~28,500** |
| Of which infra ex-SOLAPI | ~205 | ~417 | ~1,025 | ~3,615 | ~24,200 |

Volume basis for SOLAPI: launch ~1k signups/mo × 2 OTP ≈ ₩40k; 100k stage 30k msgs × ₩20; 1M stage 60k msgs × ₩20 (push-first); 10M 300k msgs × ₩20. All UNVERIFIED on unit price.

### 33.3 Launch-lean configuration (what to deploy first)

| Area | Launch-lean choice | Saves vs full ADR design | Risk accepted |
|---|---|---|---|
| Prod NAT | 1 NAT gateway | ~$45 | AZ-a outage cuts outbound for AZ-b tasks (payments callbacks inbound still work) |
| Dev / stg compute | Fargate 0.25 vCPU / 0.5 GB; dev stopped nightly, stg weekdays only | ~$25–40 | Slower dev start |
| Dev networking | Public subnet, SG-locked, fixtures only, no prod data (needs ADR-020 exception) | ~$45 | Policy deviation; owner call (challenge C4) |
| Shared nonprod ALB | dev + stg behind one ALB, host-based rules | ~$25 | Shared blast radius in nonprod only |
| Valkey | cache.t4g.small from prod launch | — (cost added) | Required by ≥2 tasks (challenge C1) |
| Analytics | none until 100k; PG `events` partitioned | ~$20–400 | Slower product analytics |
| Observability | CloudWatch + X-Ray 10 % | — | Upgrade to Grafana free tier when traces exceed budget |
| Workers | 1 worker task, combined consumer groups | ~$28 | Outbox lag under bursts |

Lean launch total (prod, 1 NAT): ~$432 / mo; nonprod lean: ~$140 / mo. Both fit ADR-045 targets (≤$500 prod incl. Valkey, ≤$150 nonprod) only with the levers above.

### 33.4 Per-order unit cost

Basis: AOV ₩35k (Assumption); all-in marketplace fee 5.5 % (ADR-032 target ≤5–6 %, Assumption); PG pass-through 3.0 % (UNVERIFIED); FX ₩1,400 / $.

| Stage | Orders / mo | Infra cost / order | ₩ / order | Dominant variable cost |
|---|---|---|---|---|
| Launch (10k) | ~2.1k | ~$0.20 | ~₩280 | Fixed cost dominates |
| 100k | ~21k | ~$0.049 | ~₩68 | Fixed + observability |
| 1M | ~208k | ~$0.017 | ~₩24 | Infra plateau; SMS |
| 10M | ~2.08M | ~$0.012 | ~₩16 | CDN egress, observability |

Per-order variable costs beyond infra (all stages):

| Cost | Per order | Note |
|---|---|---|
| Toss card PG fee | ~₩1,050 (3.0 % of ₩35k) | Paid from seller-side all-in fee (UNVERIFIED rate) |
| KOVIL net take | ~₩875 (2.5 % = 5.5 % − 3.0 %) | Before infra |
| SMS OTP | ~₩20 per message | Only OTP and critical notices (ADR-034) |
| Payout fee | not modelled | UNVERIFIED (Toss 지급대행 contract) |
| Receipts (현금영수증 / 세금계산서) | ~₩0 | Issued via PG / platform agency model (ADR-033) |

Break-even (launch): fixed ≈ $400 / mo ≈ ₩560k ÷ ₩875 net take ≈ **~640 orders / mo (~21 / day)**. Labour cost excluded.

### 33.5 Cost guardrails

- AWS Budgets 50 / 80 / 100 % per account (ADR-045); anomaly detection on; desired-count caps in Terraform (max tasks per env).
- KPI: infra cost per order and per MAU, reviewed monthly (`06-operations.md`).
- Owner gate: every new billable resource creates a PR that fails until the `infrastructure` environment is approved (ADR-025).
- Not estimated (owner-blocked, not AWS): tax adviser fees, pen test (est. ₩10–30M, UNVERIFIED), eKYC vendor contract (paid, ADR-011), juso key (free, eligibility UNVERIFIED).

---

## 34. Risk Analysis

Scale: L = likelihood, I = impact (H/M/L). Owner = accountable person. Solo founder = **F**; external = named adviser (blocked until owner engages).

| ID | Risk | Area | L | I | Mitigation | Owner | Review trigger |
|---|---|---|---|---|---|---|---|
| R01 | Seller identity not shown or false; KOVIL jointly liable under 전자상거래법 art. 20 | Legal | M | H | Seller KYC at onboarding; `seller_identity` block pre-checkout (ADR-033); liability log | F + legal adviser | Any seller-onboarding change |
| R02 | Selling before 통신판매중개업 registration / 사업자등록 | Legal | M | H | Gate live payments on registration (ADR-033 open item) | F | Before prod payments |
| R03 | 현금영수증 / 세금계산서 agency model wrong; penalty 20 % of unissued (brief) | Tax | M | H | Tax adviser sign-off before settlement launch (ADR-032 blocker) | F + tax adviser | Before first payout |
| R04 | Platform fairness act enacted with 15 / 7 / 30-day notice duties | Legal | M | M | Contract template with notice clauses now; config for notice periods | F | Bill status change |
| R05 | Overseas transfer: SaaS / LLM / analytics vendor receives PII (PIPA art. 28-8, in force 2026-09-11) | Privacy | H | H | Vendor register (ADR-038); PII redaction (ADR-037); no Global LLM until disclosure | F | Each new vendor |
| R06 | Foreign-card decline and fraud from Korea-specific 3DS / billing checks | Payments | H | M | Toss standard card flow; monitor authorization rate by card country | F | Auth rate <85 % (Assumption) |
| R07 | Payout error (wrong account / amount, irreversible) | Payments | M | H | Two-step create → approve; step-up above ₩5M; 24 h hold on new accounts (ADR-032, ADR-041) | F + STAFF | Any payout incident |
| R08 | Toss webhook loss, outage, or amount mismatch | Payments | M | H | Verify signature; re-fetch by orderId before state change; daily settlement recon (ADR-031/032) | F | Recon break > 0 |
| R09 | Account takeover via phone / SMS OTP abuse | Security | H | H | Turnstile, OTP caps, device risk, session revoke on password change (ADR-041) | F | Login-failure spike |
| R10 | Promo / referral abuse (multi-accounts) | Growth | H | M | Device + payout-account linkage; caps per device; delayed reward release | F (growth) | Reward cost > 5 % of GMV (Assumption) |
| R11 | Order fraud (stolen cards, reseller bots) | Fraud | M | M | Velocity rules; manual review queue; fraud rules table (no ML until data) | F | Chargeback rate > 0.5 % (Assumption) |
| R12 | Seller quality: misdescribed goods, high return rate | Marketplace | H | M | Seller score; return-rate thresholds; delisting; payout hold on disputes | F + STAFF | Return rate > 10 % by seller (Assumption) |
| R13 | Counterfeit / 이미테이션 listings; brand takedowns | Legal / brand | H | H | Brand-authorisation docs for brand listings; image-hash matching; takedown SLA 24 h (Assumption) | STAFF + F | Any takedown notice |
| R14 | USIM / telecom resale (전기통신사업법) | Legal | M | H | Partner-only listings (ADR-033) | F + legal | Before USIM launch |
| R15 | Fee war with Ably (7.96 %) and Zigzag (9.5 %) squeezes margin | Competition | H | M | Fee ≤5.5 % all-in; margin floor; ads as optional revenue | F | Take rate <2 % net |
| R16 | Musinsa / Coupang copy foreigner-friendly UX | Competition | M | M | Language-first wedge (21 locales); community and partner moat | F | Competitor launch |
| R17 | Wedge too small (see brief: 1 % of foreigner fashion ≈ ₩6.8bn GMV) | Market | M | H | Cohort test before scaling spend; kill criteria in `05-roadmap.md` | F | D30 < 8 % (Assumption) |
| R18 | Cold-start: sellers do not join | Supply | H | H | Recruit 신상마켓 retailers; displaced Brandi sellers; no-fee first months (Assumption) | F | Active sellers < 50 by M2 (Assumption) |
| R19 | Solo-founder bus factor | Ops | H | H | Runbooks in repo; second DEVELOPER account offline (ADR-019); Terraform state and secrets recoverable; contractor on retainer after 1M | F | Any multi-day unavailability |
| R20 | Lock-out of AWS root or Cloudflare account | Ops | L | H | Hardware MFA; two recovery paths; billing alerts; mgmt account holds org trail (ADR-023) | F | Annual |
| R21 | App Store / Play rejection (payments, seller area, ad content) | Platform | M | H | Physical-goods IAP exemption to verify; seller area reviewed as part of customer binary (ADR-005) | F | Each store submission |
| R22 | Breach of PII at Coupang scale | Security | M | H | Envelope encryption (ADR-039); WAF; pen test before public launch (owner-gated) | F | Annual pen test |
| R23 | Leaked credentials (juso confmKey in logs, API keys) | Security | M | M | Mask confmKey; gitleaks; rotation calendar (ADR-026) | F | Any leak |
| R24 | Vendor concentration: Cloudflare, Toss, SOLAPI | Vendor | L | H | DNS TTL ≤300 s; cutover runbook; PortOne evaluated (Assumption: not needed) | F | Vendor outage >1 h |
| R25 | Supply-chain compromise (npm / Maven) | Security | M | H | Pinned SHAs, lockfiles, CodeQL, dependency-review, SBOM, Cosign (ADR-026) | F | Advisory on used package |
| R26 | Cost runaway (autoscale, NAT data, CDN egress) | Cost | M | M | Budgets 50 / 80 / 100 %; task caps; egress dashboards | F | Budget 80 % |
| R27 | Observability vendor receives PII | Privacy | M | M | PII scrubber before send (ADR-039); US-hosted tools only with stripped payloads | F | New tool |
| R28 | Ad HTML XSS / phishing via partner banners | Security | M | H | Sandbox origin, CSP, allowlist bridge, review queue (ADR-035) | F + STAFF | Any sandbox escape report |
| R29 | Night-time ad push breaches 정보통신망법 window | Legal | M | M | Quiet hours enforced in `notify`; consent registry (ADR-034) | F | Consent-policy change |
| R30 | Foreigner onboarding conversion low (ID barriers) | Growth | M | H | Email/phone OTP first; ARC/passport eKYC fallback (ADR-011) | F | Signup completion < 60 % (Assumption) |

Top three by score (L×I): R05 (PIPA transfer), R09 (ATO), R19 (bus factor). R05 and R09 are already designed in ADR-038 and ADR-041; R19 has no owned mitigation beyond ADR-019 and needs a named contractor plan (owner decision, section 36 open question).

---

## 35. Technical Debt Prevention Plan

### 35.1 Decision discipline

| Rule | Mechanism |
|---|---|
| Binding spine | `docs/00-decisions.md` wins; contradiction = new ADR or "Challenge to ADR-xxx" note |
| ADR file per decision | `docs/adr/NNNN-slug.md` (from the spine ADR numbers); status Proposed / Accepted / Superseded |
| Rejected alternatives must be named | ADR template requires a "Rejected" line |
| Trigger-based decisions | Every ADR trigger (e.g. ADR-003 OpenSearch at >100k SKUs) becomes a dashboard metric with an alert |
| Assumptions register | Each `Assumption:` ID (A1–A12 in spine) has an owner and a re-verify-by date before the dependent ADR is implemented |

### 35.2 ArchUnit and Modulith rules (build-failing)

| # | Rule | Enforced by | ADR |
|---|---|---|---|
| 1 | Cross-module access only via `com.kovil.{m}.api` or events | Modulith `verify()` | 001 |
| 2 | No module cycles | Modulith `verify()` | 001 |
| 3 | No `jakarta.persistence` / `@Entity` anywhere | ArchUnit | 003 |
| 4 | Controllers never call `*Repository` directly | ArchUnit layered | 001 |
| 5 | `*Repository` classes live in module-internal packages | ArchUnit | 003 |
| 6 | No `float` / `double` for `*Krw` or money fields | ArchUnit field rule | 004 |
| 7 | `payment`, `settlement`, `auth` changes need CODEOWNERS review | GitHub CODEOWNERS | 026 |
| 8 | Seller code (`(seller)` group) not imported by `(shop)` | ESLint boundaries (Assumption: plugin fits) | 005 |
| 9 | `packages/api` is generated only; no hand edits | CI diff against spec | 010 |
| 10 | No user-visible literal strings in apps; keys only | ESLint rule | 029 |
| 11 | Canonical locales `ko` + `en` complete; other locales warn only | i18n CI check | 029 |
| 12 | No `System.out`, `printStackTrace`, or empty `catch` | Error Prone / PMD | rules/00-core |

### 35.3 Fitness functions (CI gates)

| Metric | Threshold | Tool | Gate |
|---|---|---|---|
| Function length | <50 lines | PMD / ESLint max-lines-per-function | Block |
| File length | 200–400 typical, 800 hard max | Custom lint | Block at 800 |
| Nesting depth | ≤4 | PMD / ESLint | Block |
| Line coverage, `order` `payment` `settlement` `auth` | ≥80 % | JaCoCo (ADR-002) | Block |
| OpenAPI breaking change on `/v1` | none | oasdiff (ADR-004) | Block |
| Applied Flyway migration edited | none (checksum) | Flyway validate | Block |
| Locking DDL in migration | none without expand/contract note | squawk-style lint (Assumption) | Block |
| Customer bundle contains seller chunk | 0 bytes in shop route | size-limit (Assumption) | Block |
| Checkout p95 | <800 ms in stg nightly | k6 (OSS) (ADR-027) | Alert, then block after 4 weeks |
| Stale feature flags (>60 d after full rollout) | 0 | nightly script on `feature_flag` (ADR-028) | Report, weekly |
| Dependency major lag | ≤1 major | Dependabot + monthly review | Report |
| TODO without issue | 0 | lint regex `TODO(#\d+)` | Block |

### 35.4 Dependency policy

| Rule | Detail |
|---|---|
| Stack first | Use Spring, Modulith, Flyway, JdbcClient, Expo SDK packages before any new library |
| New dependency needs | Maintained in last 12 months; license in allowlist (Apache-2.0, MIT, BSD, EPL, ISC); SBOM entry; one-paragraph justification in PR |
| Blocked licences | AGPL, SSPL, BUSL for backend runtime deps (Terraform BSL accepted by ADR-022 for tooling only) |
| New infra category | Needs ADR (queue, cache, search, ORM, feature flag vendor) |
| Native modules | ADR-042 only; Expo Modules API first |
| Update cadence | Dependabot weekly grouped; security patches within 7 d (Assumption) |

### 35.5 Debt budget

| Item | Value | Status |
|---|---|---|
| Capacity reserved for debt | 15 % per milestone | Assumption |
| Debt register | GitHub label `type:debt` + project field `debt-budget` | Decision |
| SLA: security debt | 7 days | Assumption |
| SLA: other debt | next milestone | Assumption |
| Freeze trigger | >40 open `type:debt` items → feature merges pause except debt | Assumption |
| Shortcut markers | Allowed only with issue link (`TODO(#123)`) | Decision |

Known debt traps to prevent now: (1) JdbcClient SQL sprawl, mitigated by query tests per repository; (2) a `common` package growing into a dumping ground, mitigated by rule: utilities only, no domain types; (3) feature flags never removed (ADR-028 sweep); (4) customer/seller drift (ADR-005) mitigated by route-group lint; (5) translation key drift across 21 locales, mitigated by rule 11.

### 35.6 Review gates

| Gate | When | Who (solo) | Blocking |
|---|---|---|---|
| PR template checklist | Every PR | F (self) | Yes |
| `code-reviewer` agent | Every PR | Automated second pass (rules/00-core) | Findings must be resolved or logged |
| `security-reviewer` | `auth/`, `payment/`, `settlement/`, `ads/` sandbox | Automated + F | Yes |
| Language reviewer | Java, TypeScript changes | Automated | Medium/low = judgment |
| Contract test | Any `/v1` or event change | CI | Yes |
| Migration rehearsal | Any migration touching >1M rows | stg restore | Yes |
| Same-model blind-spot check | Changes reviewed only by the same model that wrote them | Write the test from the spec first (ai-regression-testing practice) | Yes for money and auth |

---

## 36. Future Expansion Opportunities

### 36.1 Verticals and models

| Option | Stage to start | Prerequisites | Legal / tech hazard | Revenue shape | Priority |
|---|---|---|---|---|---|
| Food (식품) | After clothing at ≥10k orders/mo | Cold chain, shelf-life fields | 식품위생법, labelling, expiry rules | Frequency; GMV-based take | 1 |
| USIM / eSIM | Partner-only from M3 | Partner (HireVisa-type) agreements | 전기통신사업법; no own resale | Affiliate / partner fee | 1 |
| Daily goods | With food | Category taxonomy | Standard product rules | GMV take | 1 |
| Korean-living services (booking, banking, insurance leads) | Partner campaigns first (ADR-036) | Partner licences | 보험 중개 licence needed; partner-licensed only | Lead / referral fee | 2 |
| Influencer / creator commerce | After referral engine | Disclosure tooling | 표시·광고 rules: sponsor disclosure | Affiliate commission | 2 |
| B2B wholesale (신상마켓-style sourcing) | ~1k sellers | Buyer = 사업자; MOQ and tiered prices | 세금계산서 mandatory for B2B | Wholesale take, lower % | 2 |
| Subscriptions | ≥3 recurring SKUs and 1-yr repurchase ≥20 % (Assumption) | Separate billing route for foreign cards | Toss billing = domestic cards only (brief) | MRR | 3 |
| Global / cross-border (inbound sellers, outbound buyers) | Foreign sellers ≥200 (Assumption) | 개인통관고유부호, customs duty, FX (E26) | Import tax; PII abroad needs ADR-038 amendment | Take + FX margin | 3 |
| Fintech: points / wallet | Only as non-cash points | Legal review | 선불전자지급수단 licence if stored value is cash-like; avoid | Engagement | 3 |
| Fintech: seller financing / BNPL | Partner only | Partner licence | 대부업 / 여신 licence; do not hold | Partner rev-share | 4 |
| Logistics: courier integrations | Before food | Courier APIs, tracking | Carrier SLAs | Cost reduction | 1 |
| Own fulfilment hub | ≥1M MAU | Capital, staff | Capex; owner-blocked | Margin | 4 |
| AI: seller assistant, search rerank, recs | Per ADR-037 order | Consent, PII redaction, in-region embeddings | Overseas LLM disclosure | Seller retention; conversion | 2 |

### 36.2 Expansion gate rules

| Rule | Detail |
|---|---|
| Metric before build | Each expansion has one gate metric in `05-roadmap.md` |
| Legal before code | Expansions in the hazard column need a legal note in the ADR |
| No new licence path | Fintech and lending stay with partners unless owner funds a licence (owner decision) |
| Modules, not apps | New vertical = new catalog attributes and `catalog` extension, not a new app |

---

## Assumptions & Open Questions for the Owner

### A. Assumptions added in this doc

| ID | Assumption | Used in |
|---|---|---|
| S1 | Orders 2.5 / MAU / year; 20 % DAU; 40 API calls / DAU / day | 32.1, 33 |
| S2 | AOV ₩35k; all-in fee 5.5 %; PG 3.0 % | 33.4 |
| S3 | AWS prices from recall, ±30 %; re-price before apply | 33 |
| S4 | SOLAPI ₩20 per message; OTP-heavy volume; push-first at ≥1M | 33.2 |
| S5 | CDN hit ratio 80 % on catalog and media | 32.1, 33 |
| S6 | ap-northeast-2 has 4 AZs (use 2 at MVP) | 32.6 |
| S7 | Legal retention ~5 years for contract and payment records (verify) | 32.5 |
| S8 | Stage thresholds (100k SKUs, 150k SKUs at 100k MAU) | 32.2 |

### B. Open questions (owner)

| # | Question | Blocks |
|---|---|---|
| Q1 | Confirm Valkey at prod launch (C1) | Cache design, ~$25 / mo |
| Q2 | Accept single NAT at launch (saves ~$45 / mo; AZ risk) | Network design |
| Q3 | Allow dev public-subnet exception (C4) | Nonprod design |
| Q4 | Toss card fee and payout fee from contract | Pricing, fee model |
| Q5 | SOLAPI per-message price and 알림톡 template approval cost | SMS budget |
| Q6 | Monthly budget ceiling at launch (proposed ~$500 ≈ ₩700k) | Cost gates |
| Q7 | Tax adviser engagement and budget | R03, settlement launch |
| Q8 | Pen-test budget before public launch | R22 |
| Q9 | Named contractor for bus-factor cover after 1M (R19) | Ops design |
| Q10 | Acceptable DR posture: Tokyo warm standby after PIPA disclosure? | 32.6 |
| Q11 | Who signs juso.go.kr key request (eligibility UNVERIFIED) | Address module |

### C. Challenges to ADRs

| ID | ADR | Challenge | Proposal |
|---|---|---|---|
| C1 | ADR-003, ADR-006, ADR-041 | Valkey trigger ">1 API task" is met at prod launch (ADR-020: 2+ tasks). Caffeine-based Bucket4j limits multiply by N tasks | Trigger = prod launch; Valkey from day 1 of prod (~$25 / mo) |
| C2 | ADR-003 | Events trigger ">100M rows" is hit in ~4 months at 100k MAU (~24M rows / mo) | Trigger = >20M rows / mo or retention >3 mo; move raw events to S3 at 100k stage |
| C3 | ADR-024, ADR-045 | Cost targets conflict: prod $300–450 (ADR-024) vs $400–550 (ADR-045 table) vs ≤$450 (at-a-glance); this doc estimates $477 with 2 NAT, $432 with 1 | One budget: prod ≤$450 at launch with 1 NAT; nonprod ≤$150 with levers (33.3) |
| C4 | ADR-020 | Nonprod private subnets + NAT costs ~$45 / mo for dev with fixtures only | Allow dev-only public subnet exception (ADR amendment) — owner call |
| C5 | ADR-021 (A7) | Cloudflare Pro assumed sufficient; Business likely needed around 1M MAU, Enterprise ~10M (UNVERIFIED) | Re-check at 100k MAU; add threshold to A7 |
| C6 | ADR-032 | `ledger_entry` journal by customer vs `seller_payable` by seller conflicts at 10M shard | Journal sharded by order; seller payable as async projection table |
| C7 | ADR-031 | Billing domestic cards only blocks foreign-card subscriptions | Note in ADR-031: subscriptions need separate route; not MVP |
| C8 | ADR-040 | AWS has no second Korean region; RPO/RTO depend on Tokyo copy that ADR-038 forbids until disclosure | State explicitly in ADR-040: MVP DR = multi-AZ + PITR only |
| C9 | ADR-034 | SMS is the cost driver at scale, not throughput | Push-first routing; SMS only for OTP and critical order notices |

Not checked: prior-art docs in `G:/kv-merge` (not re-read for this doc); live AWS, SOLAPI, and Toss price pages (all prices are recall or placeholder).
