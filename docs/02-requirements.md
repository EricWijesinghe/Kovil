# KOVIL 02 · Requirements (FR, NFR, UX)

Status: Draft v1 · Date: 2026-12-07 · Binding input: `00-decisions.md` (ADR-001…045). Cross-refs: `01-business.md`, `03-architecture.md`, `04-platform.md`, `05-roadmap.md`, `06-operations.md`, `07-growth.md`, `08-strategy.md`. Schemas are not here (see 03/04).
Conventions: ID `FR-{AREA}-{NNN}`, `NFR-{AREA}-{NNN}`. MoSCoW = M/S/C/W. Basis = ADR number or `Assumption:`. Numbers are targets unless marked measured.

Numbering: sections 6–8 kept as specified. Sections 1–5 are not in this file.

## Phase key (mirror of 05-roadmap; reconcile there)

| Phase | Theme | Exit gate |
|---|---|---|
| P1 | Foundation: auth, RBAC shell, i18n skeleton, SOLAPI/SES, CI/CD, dev env | dev deploy green, pen-test checklist passed |
| P2 | Customer MVP: clothing launch, cart, Toss payment, order, notify, ko+en | 50 orders/day with zero payment mismatch for 14 days (Assumption) |
| P3 | Seller mode + settlement: onboarding, KYC L2, payouts, console approvals | first payout reconciled to ledger |
| P4 | Ads & campaigns: placements, bids, caps, reporting, consent-based push | ad delivery + attribution verified |
| P5 | Marketing, SEO, partners, i18n wave 2, social login | sitemap indexed, referral live |
| P6 | AI and scale: OpenSearch, recs, rerank, Bedrock flags, subscriptions | load test at 10× P2 peak |

---

## 6. Functional Requirements

Grouped by app and surface. Customer and seller are one app (ADR-005). Console is one SPA (ADR-006).

### 6.1 Customer app (`apps/customer`, `(shop)` + account)

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-CUS-001 | Sign up with email+password or passkey | M | P1 | ADR-009 |
| FR-CUS-002 | KR phone OTP (6 digits, 5 min, 5 attempts) | M | P1 | ADR-009, ADR-041 |
| FR-CUS-003 | Foreigner signup without KR phone via email OTP; name fields accept Latin, long names (≤100 chars), optional Hangul | M | P1 | ADR-011 |
| FR-CUS-004 | Login with passkey; Turnstile after 3 failures | M | P1 | ADR-009 |
| FR-CUS-005 | Social login Kakao, Naver, Google, Apple (Apple mandatory when others offered on iOS) | S | P5 | ADR-009 (E24) |
| FR-CUS-006 | Category tree (clothing first), filters (size, color, price, brand, origin), sort | M | P2 | Brief §1 wedge |
| FR-CUS-007 | Keyword search: FTS + pg_trgm typo tolerance, Korean and Latin queries, autocomplete | M | P2 | ADR-003, ADR-005 |
| FR-CUS-008 | Product detail: variants, price with KRW integer, fee-free shipping threshold display, seller identity block (상호, 대표, 통신판매업 번호, 사업자등록번호, contact) above the fold | M | P2 | ADR-033, E-Commerce Act art. 20 |
| FR-CUS-009 | Cart (persistent across devices, logged-in and guest) with live stock check | M | P2 | ADR-003 |
| FR-CUS-010 | Checkout: stock reserved 15 min on order create; Toss SDK payment; card or foreign card | M | P2 | ADR-031 |
| FR-CUS-011 | Order list, detail, tracking (carrier API or manual 송장), cancel before ship | M | P2 | ADR-031 |
| FR-CUS-012 | 구매확정 button; auto-confirm D+7 after delivery | M | P2 | ADR-032 (A12) |
| FR-CUS-013 | Return and refund request with reason and photos; status timeline | M | P3 | ADR-032 |
| FR-CUS-014 | Addresses: 도로명 search via juso (KR); free-text plus country (non-KR) | M | P2 | ADR-011, ADR-034 |
| FR-CUS-015 | Reviews with up to 5 photos (EXIF stripped), verified-purchase badge | S | P2 | ADR-039 |
| FR-CUS-016 | Wishlist, recently viewed, back-in-stock alert | S | P2 | — |
| FR-CUS-017 | UI language switch: ko, en at P2; 19 more by P5 (wave 2) and P6; RTL ar/ur logical CSS | M | P2 / P5 | ADR-029 |
| FR-CUS-018 | Display-only approx. home currency (FX table, label "approx.") | C | P5 | ADR-029 (E26) |
| FR-CUS-019 | Push and in-app inbox; ad-type push only with consent and outside 21:00–08:00 | M | P2 | ADR-034, ADR-043 |
| FR-CUS-020 | Universal/App Links for product, order and campaign URLs | M | P2 | ADR-043 |
| FR-CUS-021 | Account: data export (JSON), deletion with 30-day hold and legal-retention carve-out | M | P2 | PIPA §7 |
| FR-CUS-022 | Coupons and promo codes applied at checkout (fee-neutral to buyer) | S | P4 | ADR-036 |
| FR-CUS-023 | Loyalty points balance, expiry, earn on 구매확정 | C | P5 | Brief §4 (marketing) |
| FR-CUS-024 | Customer support: order-linked inquiry, FAQ, chat handoff later | S | P3 | ADR-035 review queue pattern |

### 6.2 Seller mode (same app, route group `(seller)`, server role `SELLER`)

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-SEL-001 | Request SELLER grant from a CUSTOMER account; collect 사업자등록번호, 통신판매업 번호, representative, bank account (encrypted) | M | P3 | ADR-005, ADR-033, ADR-039 |
| FR-SEL-002 | L2 eKYC gate before payout enablement (or >₩1M/mo sales) | M | P3 | ADR-011, ADR-019 tiers |
| FR-SEL-003 | Versioned seller contract acceptance with 15/7/30-day notice clauses | M | P3 | Brief §2 (공정화법 proposal) |
| FR-SEL-004 | Product CRUD: variants (size, color), up to 50 variants per product (Assumption), draft/publish | M | P3 | ADR-003 |
| FR-SEL-005 | Bulk import via CSV/XLSX template (≤5,000 rows per file, Assumption) with row-level errors | S | P3 | Brief §4 (SmartStore import) |
| FR-SEL-006 | Image upload via presigned S3 PUT; server re-encode and EXIF strip | M | P3 | ADR-009 (media) |
| FR-SEL-007 | Inventory per variant; atomic decrement; low-stock alert at 5 units (Assumption) | M | P3 | ADR-003 |
| FR-SEL-008 | Order queue: accept, ship with carrier and 송장 number; cancel request | M | P3 | ADR-031 |
| FR-SEL-009 | Settlement view: gross, fee (fee_policy version shown), payable, scheduled payout date | M | P3 | ADR-032 |
| FR-SEL-010 | Payout request and history; cap display (<10M KRW/week until PARTIALLY_APPROVED) | M | P3 | ADR-032 |
| FR-SEL-011 | Seller promotions: % off and bundles on own products, within fee rules | S | P4 | ADR-036 |
| FR-SEL-012 | Ad campaigns self-serve: placement, daily budget, bid, cap, schedule | S | P4 | ADR-036 |
| FR-SEL-013 | Seller analytics: views, CTR, conversion, ad spend, returns rate | S | P4 | ADR-036, E18 |
| FR-SEL-014 | Customer Q&A and return reason responses with 24 h SLA (Assumption) | S | P3 | — |
| FR-SEL-015 | Seller-visible fee breakdown per order and per policy version (no hidden fees) | M | P3 | Brief §2 (Ably/Zigzag fee critique) |

### 6.3 Admin console (`apps/console`, one SPA, role-gated)

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-ADM-001 | Staff login: passkey first, TOTP fallback; MFA mandatory for STAFF+; 8 h absolute / 1 h idle | M | P1 | ADR-010 |
| FR-ADM-002 | Role and permission management: `role_permission` table; no self-edit; ADMIN cannot grant ADMIN/DEVELOPER | M | P1 | ADR-012 |
| FR-ADM-003 | Audit log viewer: filter by actor, action, target, date; append-only | M | P1 | ADR-012, ADR-039 |
| FR-ADM-004 | System settings; `critical` settings DEVELOPER-only via `change_request` with 24 h cooldown and alert | M | P1 | ADR-019 |
| FR-ADM-005 | Feature flags and kill switches (payments, payouts, sms, ads, ai, search-vendor) | M | P1 | ADR-028 |
| FR-ADM-006 | Seller verification queue: 사업자등록, 통신판매업, L2 result; approve/reject with reason | M | P3 | ADR-033 |
| FR-ADM-007 | Payout approval: ADMIN; step-up passkey above ₩5M (A11); new-account 24 h hold | M | P3 | ADR-032, ADR-041 |
| FR-ADM-008 | Refund approval above limit with step-up re-auth | M | P3 | ADR-010 |
| FR-ADM-009 | Order support: lookup, status correction with reason, manual refund request (audited) | M | P2 | ADR-012 |
| FR-ADM-010 | Ad creative review queue; automated external-URL scan results shown | M | P4 | ADR-035 |
| FR-ADM-011 | Reconciliation view: Toss settlement vs ledger; `recon_break` rows | M | P3 | ADR-032 |
| FR-ADM-012 | Fraud and abuse queue: order velocity, ATO signals, payout flags | S | P3 | ADR-041 |
| FR-ADM-013 | KPI dashboards (GMV, orders, conversion, D1/D30 retention) from `events` MVs | S | P2 | ADR-027, ADR-003 |
| FR-ADM-014 | Job runner (DEVELOPER only): re-run outbox, settlement pull, sitemap build | S | P1 | ADR-006 |
| FR-ADM-015 | Content and banner editor for home/category slots (structured blocks) | M | P4 | ADR-036 |

### 6.4 Public website (`apps/web`, Next.js on Cloudflare)

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-WEB-001 | Product and category pages: ISR, 300 s revalidate, on-demand purge from `ProductChanged` | M | P2 | ADR-007 |
| FR-WEB-002 | JSON-LD `Product`, `Offer`, `BreadcrumbList`; canonical `/{locale}/...`; hreflang | M | P5 | ADR-007 |
| FR-WEB-003 | `sitemap.xml` as index of per-locale files, ≤50,000 URLs each, nightly plus delta | M | P5 | ADR-007 |
| FR-WEB-004 | `robots.txt`; noindex for cart, checkout, search-result pages with filters | M | P2 | ADR-007 |
| FR-WEB-005 | Blog and news: structured blocks + Markdown, per-locale, publish scheduling | S | P5 | Brief §4 |
| FR-WEB-006 | Campaign landing pages from structured blocks (preferred) or sandboxed HTML | M | P5 | ADR-035, ADR-036 |
| FR-WEB-007 | Seller acquisition page: fee table, payout timing, apply CTA | M | P3 | Brief §4 |
| FR-WEB-008 | `apple-app-site-association` and `assetlinks.json` on `kovil.<domain>` | M | P2 | ADR-043 |
| FR-WEB-009 | Cookie and tracking consent banner; no tracking before consent except strictly necessary | M | P2 | PIPA, ADR-038 |
| FR-WEB-010 | Seller identity and policy pages (terms, refund, 전자상거래 disclosures) per locale | M | P3 | ADR-033 |

### 6.5 Ad platform and marketing systems (`ads`, `notify`, `content`, `growth` modules)

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-ADS-001 | Placements: home_hero, category_strip, search_top, product_detail_inline, campaign_landing | M | P4 | ADR-036 |
| FR-ADS-002 | Campaign: budget_krw, start, end, bid_cap_krw, daily spend limit | M | P4 | ADR-036 |
| FR-ADS-003 | Delivery: first-price with seller cap; no black-box optimizer in MVP | M | P4 | ADR-036, brief §2 |
| FR-ADS-004 | Sponsored label on every paid slot | M | P4 | ADR-036 |
| FR-ADS-005 | Frequency cap per user per day (Assumption: 3 impressions per placement) | M | P4 | ADR-036 |
| FR-ADS-006 | Impression and click events with dedupe window (Assumption: 30 s) and bot filter | M | P4 | ADR-036 |
| FR-ADS-007 | Seller ad balance: prepaid, held in ledger, debited per click or per impression | M | P4 | ADR-032 (ledger) |
| FR-ADS-008 | Creative types: structured blocks (default) and sandboxed HTML/CSS (≤200 KB) | M | P5 | ADR-035 |
| FR-ADS-009 | Partner campaigns (HireVisa SIM, eSIM, travel, visa, insurance) with `partner_id` and revenue share in ledger | S | P5 | ADR-036 |
| FR-ADS-010 | Conversion tracking: server-side first-party events, click id, 7-day view-through (Assumption) | M | P4 | ADR-036 |
| FR-ADS-011 | Reporting per campaign: spend, CTR, CVR, CPA, ROAS | M | P4 | ADR-036 |
| FR-ADS-012 | A/B tests via GrowthBook (self-hosted, later), flag-based fallback until then | S | P6 | ADR-028 |
| FR-MKT-001 | Referral codes and links; reward on 구매확정 only; self-referral and device-match block | S | P5 | ADR-041 |
| FR-MKT-002 | Influencer codes with commission rows in ledger | S | P5 | Brief §3 |
| FR-MKT-003 | Partner program: partner account, campaign attribution, payout via settlement | S | P5 | ADR-036 |
| FR-MKT-004 | Email campaigns via SES; consent registry; unsubscribe on every ad email | S | P5 | ADR-034 |
| FR-MKT-005 | Push campaigns by segment (locale, role, purchase recency); consent and quiet hours enforced | S | P5 | ADR-034 |
| FR-MKT-006 | Consent registry: 광고성 정보 consent separate from service notices; withdrawal immediate | M | P2 | ADR-034 |
| FR-MKT-007 | First-party event pipeline: `events` partitioned monthly; UTM capture; PII-free | M | P2 | ADR-003, ADR-008 |
| FR-MKT-008 | SEO controls per page: title, description, redirects (301 table), slug history | S | P5 | ADR-007 |

### 6.6 Integrations

| ID | Requirement | MoSCoW | Phase | Basis |
|---|---|---|---|---|
| FR-INT-001 | Toss payment: create, confirm (amount vs DB), cancel, partial cancel; re-fetch by orderId before state change | M | P2 | ADR-031, brief §1 |
| FR-INT-002 | Toss webhook: verify `tosspayments-webhook-signature`, 200 within 10 s, dedupe, reconcile | M | P2 | ADR-031, brief §1 |
| FR-INT-003 | Toss 지급대행: sub-merchant registration, payout batches ≤100, scheduled payouts | M | P3 | ADR-032 |
| FR-INT-004 | Toss settlement pull daily ~09:00 D+1, 1,000 rows/page, diff vs ledger | M | P3 | ADR-032 |
| FR-INT-005 | Toss billing (domestic cards only) for subscriptions | C | P6 | ADR-031 |
| FR-INT-006 | SOLAPI: OTP SMS, 알림톡, LMS fallback; sender number registered; SMS ≤90 bytes | M | P1 | ADR-034, brief §2 |
| FR-INT-007 | SES email: transactional and marketing streams | M | P1 | ADR-034 |
| FR-INT-008 | Expo Push tokens per install; FCM/APNs delivery via Expo | M | P2 | ADR-034 |
| FR-INT-009 | juso.go.kr address search: server-side only, `confmKey` masked in logs, cache 24 h (Assumption) | M | P2 | Brief §3 |
| FR-INT-010 | Cloudflare Turnstile on signup, OTP send, login after 3 failures | M | P1 | ADR-009 |
| FR-INT-011 | Sentry (app, web, console) with PII scrubbing | M | P1 | ADR-027 |
| FR-INT-012 | eKYC vendor for L2 (passport/ARC); foreign registration no. stored only if vendor needs it, encrypted | M | P3 | ADR-011, ADR-017 |
| FR-INT-013 | Social OIDC: Kakao, Naver, Google, Apple | S | P5 | ADR-009 |
| FR-INT-014 | Titan Text Embeddings v2 (Seoul) for search rerank and categorization | S | P6 | ADR-037, A4 |
| FR-INT-015 | Claude via Bedrock Global: disabled by default; flag `ai.claude.enabled`; disclosure and consent first | C | P6 | ADR-037 |
| FR-INT-016 | Slack/Discord alerts from CloudWatch alarms and `recon_break` | S | P4 | ADR-027 |

---

## 7. Non-Functional Requirements

### 7.1 Performance

| ID | Target | Basis |
|---|---|---|
| NFR-PERF-001 | API p95 read ≤300 ms; p95 write ≤500 ms (server, excl. Toss) | Assumption |
| NFR-PERF-002 | Checkout p95 ≤800 ms end-to-end server time | ADR-027 |
| NFR-PERF-003 | Payment confirm error rate <0.5 % (5xx + mismatch) | ADR-027 |
| NFR-PERF-004 | Search p95 ≤300 ms at 100k live SKUs; OpenSearch trigger if breached | ADR-003, ADR-005 |
| NFR-PERF-005 | Web Core Web Vitals p75 on mobile: LCP ≤2.5 s, INP ≤200 ms, CLS ≤0.1 | Assumption |
| NFR-PERF-006 | App cold start ≤2.5 s and ≥60 fps on mid-range Android (Galaxy A-series) | ADR-030 |
| NFR-PERF-007 | Initial JS bundle ≤250 KB gzip for customer app; seller chunk never loaded by customer sessions | ADR-005, Assumption |
| NFR-PERF-008 | Blur layers ≤2 per screen; fallback to solid surface under reduce-transparency or <3 GB RAM | ADR-030 |

### 7.2 Availability, resilience, DR

| ID | Target | Basis |
|---|---|---|
| NFR-AVL-001 | API availability 99.9 % monthly (prod) | ADR-027 |
| NFR-AVL-002 | Web and checkout entry 99.95 % monthly (Cloudflare edge plus ISR cache) | Assumption |
| NFR-AVL-003 | RPO 5 min, RTO 4 h, single region, Multi-AZ | ADR-040 |
| NFR-AVL-004 | RDS PITR 35 d prod, 7 d stg; restore drill quarterly, row-count and checksum on `order`, `ledger_entry`, `payment` | ADR-040 |
| NFR-AVL-005 | Graceful degradation: Toss down ⇒ cart and browse work; SOLAPI down ⇒ email OTP fallback; juso down ⇒ free-text address | Assumption |
| NFR-AVL-006 | Deploy auto-rollback to previous image digest on failed readiness smoke | ADR-025 |

### 7.3 Scalability

| ID | Target | Basis |
|---|---|---|
| NFR-SCL-001 | Launch: 1,000 sellers, 100k registered customers, 20k SKUs (Assumption) | Assumption |
| NFR-SCL-002 | Long-term: 10k+ sellers, 10M+ customers, millions of SKUs, tens of millions of users | Owner target |
| NFR-SCL-003 | Peak design: 10× normal traffic on sale events; 50 orders/s sustained, 200 checkout starts/s burst (Assumption) | Assumption |
| NFR-SCL-004 | Horizontal scale by config only: `desired_count`, task CPU/memory (ADR-020) | ADR-020 |
| NFR-SCL-005 | Partitioned tables by month: `events`, `audit_log`, `ledger_entry` | ADR-003 |
| NFR-SCL-006 | Load test before each phase gate at 10× P2 peak | Assumption |
| NFR-SCL-007 | Search moves to OpenSearch at >100k live SKUs or p95 breach (sizing: smallest node) | ADR-005 |

### 7.4 Security

| ID | Requirement | Basis |
|---|---|---|
| NFR-SEC-001 | OWASP ASVS L2 for customer and console; L3 for payment and settlement modules | Assumption |
| NFR-SEC-002 | Deny-by-default in Spring Security; server enforces every seller and admin endpoint | ADR-005, ADR-012 |
| NFR-SEC-003 | JWT ES256, access 15 min, refresh 30 d rotating; reuse ⇒ family revoke | ADR-009 |
| NFR-SEC-004 | Rate limits at Cloudflare and app (Bucket4j → Valkey): per IP, account, phone, endpoint | ADR-041 |
| NFR-SEC-005 | OTP: 5 attempts, 5 min TTL, HMAC-hashed, send ≤3 per 10 min per phone | ADR-041 |
| NFR-SEC-006 | Secrets in Secrets Manager; app refuses to start when a required secret is missing | ADR-039 |
| NFR-SEC-007 | Card data never touches KOVIL (SAQ-A) | ADR-031 |
| NFR-SEC-008 | Audit log append-only (DB trigger); privileged writes logged with before/after | ADR-012 |
| NFR-SEC-009 | Marketing HTML: sandbox iframe, separate registrable domain, CSP `default-src 'none'` | ADR-035 |
| NFR-SEC-010 | Pinned action SHAs, CodeQL, gitleaks, Trivy, Cosign, SBOM CycloneDX on release | ADR-026 |
| NFR-SEC-011 | Errors: RFC 9457 problem JSON, stable code, no stack traces or internals | ADR-004 |
| NFR-SEC-012 | Pen test before P2 launch and before P3 payouts (third-party; owner purchase gate) | Assumption |

### 7.5 Privacy and PIPA

| ID | Requirement | Basis |
|---|---|---|
| NFR-PRV-001 | All personal data in ap-northeast-2; no cross-border copy without ADR amendment | ADR-038 |
| NFR-PRV-002 | Cross-border register: every vendor receiving personal data listed; remote access counts as transfer (art. 28-8, effective 2026-09-11) | ADR-038, brief §4 |
| NFR-PRV-003 | RRN never stored (art. 24-2); signup never requires RRN | ADR-017 |
| NFR-PRV-004 | PII envelope encryption (AES-256-GCM, KMS data key); blind index for lookup | ADR-039 |
| NFR-PRV-005 | Consent records: type, version, timestamp, channel, withdrawal | ADR-034 |
| NFR-PRV-006 | Retention: transaction and payment records 5 y; consumer complaint records 3 y; access logs 1 y (Assumption: verify against 전자상거래법 and 통신망법 text) | Assumption |
| NFR-PRV-007 | Account deletion ≤30 d hold, then purge except legally retained records | FR-CUS-021 |
| NFR-PRV-008 | AI calls: PII redaction before any LLM call; prompt and response stored as hashes only | ADR-037 |

### 7.6 Accessibility and i18n

| ID | Requirement | Basis |
|---|---|---|
| NFR-A11Y-001 | WCAG 2.2 AA on web, console, and customer app | Owner requirement |
| NFR-A11Y-002 | Text contrast ≥4.5:1 on glass surfaces (test on worst-case backdrop) | ADR-030 |
| NFR-A11Y-003 | Touch targets ≥44×44 pt (native) and ≥24×24 CSS px minimum (WCAG 2.5.8) | Assumption |
| NFR-A11Y-004 | Honor OS reduce-motion and reduce-transparency; no autoplay motion >5 s | ADR-030 |
| NFR-A11Y-005 | Dynamic Type / font scaling to 200 % without clipped prices or CTAs | Assumption |
| NFR-I18N-001 | 21 locales: en, ko, ne, bn, si, ru, uz, ur, hi, zh-Hans, vi, th, id, tl, km, my, mn, ja, kk, ky, ar | ADR-029 |
| NFR-I18N-002 | RTL for ar and ur via logical CSS properties; `dir` attribute on web; `I18nManager.forceRTL` on RN | ADR-029 |
| NFR-I18N-003 | Missing key ⇒ en ⇒ ko fallback; UGC shown in original plus machine translation | ADR-029 |
| NFR-I18N-004 | Font subset budget per locale ≤150 KB (Assumption) | Assumption |
| NFR-I18N-005 | KRW integer everywhere; dates and numbers formatted server-side per locale | ADR-029 |

### 7.7 Observability and cost

| ID | Requirement | Basis |
|---|---|---|
| NFR-OBS-001 | Structured JSON logs with `traceId`, hashed `userId`, PII scrubbed | ADR-027, ADR-039 |
| NFR-OBS-002 | Traces: OTel → X-Ray, 10 % sampling, 100 % on errors | ADR-027 |
| NFR-OBS-003 | Log retention 30 d prod, 7 d nonprod | ADR-027 |
| NFR-OBS-004 | Business KPIs from `events` MVs; checkout funnel dashboard per locale | ADR-027 |
| NFR-COST-001 | Idle spend ≤$150/mo nonprod; ≤$450/mo prod at launch (see challenge C2) | ADR-045 |
| NFR-COST-002 | AWS Budgets per account at 50/80/100 % | ADR-045 |
| NFR-COST-003 | No billable resource without `infrastructure` environment approval | ADR-025, ADR-045 |

---

## 6A. UX principles (UX analysis deliverable)

Source limits: the research brief gives fee, ad-control, and verification facts for Zigzag, Ably, Musinsa, Coupang (S4–S8, S18–S19). It has no direct app walkthrough. Rows marked "unverified flow" must be checked by screen recording before the design sprint.

| Area | Observed pattern (source) | User or seller pain | KOVIL response | Reqs |
|---|---|---|---|---|
| Discovery | Zigzag and Ably rely on AI-driven feeds and sponsored placement (S7, S4) | Feeds lean to ads; sellers cannot see why they rank | Feed labels sponsored slots; seller sees bid and cap; search typo-tolerant | FR-CUS-006/007, FR-ADS-003/004 |
| Discovery | Coupang search-led, English beta only (S18) | Foreigners cannot browse in their language | Browse and search in 21 locales from P5; ko and en at P2 | FR-CUS-017 |
| Navigation | Unverified flow: seller tools sit in separate apps or deep menus | Seller switching costs | One app; `(seller)` tab appears only for SELLER role | FR-SEL-001 |
| Mobile | Unverified flow: checkout forces account before cart | Drop-off | Guest cart; account required only at payment | FR-CUS-009/010 |
| Trust | Brandi collapse, Coupang breach (S9, S16) | Unknown seller, data fear | Seller identity above the fold; security claims backed by NFR-SEC | FR-CUS-008, NFR-SEC-001 |
| Payment | Foreign cards blocked by Korea-specific checks (S19) | Cannot pay | Toss standard card path; clear error copy per locale | FR-CUS-010, FR-INT-001 |
| Identity | PASS fails for passport SIMs, name mismatch (S19) | Cannot sign up | Email OTP path; long Latin names accepted | FR-CUS-003 |
| Seller experience | Zigzag fee 9.5 %, Ably 7.96 %, Musinsa 27.8 %, slow payout (S6, S10, S11, S12) | Fee shock, cash delay | Fee breakdown per order; payout schedule shown; one all-in rate (Assumption: 5–6 %) | FR-SEL-009/015, FR-SEL-010 |
| Seller experience | Ably has no placement control; Zigzag bids uncapped (S7, S4) | Ad waste | Seller caps and daily budgets | FR-SEL-012, FR-ADS-002 |
| Conversion | Returning buyers convert 6.2 % vs 1.8 % (S31) | Low repeat | Wishlist, back-in-stock, loyalty on 구매확정 | FR-CUS-016, FR-CUS-023 |
| Conversion | Install CPI high, D30 3 % (S30) | Churn | Onboarding under 3 steps; push only with consent | FR-CUS-001–004, FR-CUS-019 |
| Notifications | Ad-type night sends (정보통신망법) | Complaints, fines | Consent check and quiet hours enforced server-side | FR-MKT-006, NFR-PRV-005 |

Rules: every screen works in one hand; price and CTA use saffron token only (ADR-030); motion is informational, never decorative; no seller-only UI reachable by customer tokens (server check, ADR-005).

---

## Challenges to ADRs and open questions

**Challenges to ADRs (no decision changed):**

| ID | Target | Issue | Proposal |
|---|---|---|---|
| C1 | ADR-023 vs ADR-024 | `kovil-nonprod` created at "Phase 6 start", but dev env is needed from P1 | Create nonprod at P1 start behind owner gate; fix ADR-023 table |
| C2 | ADR-045 | Headline prod target ≤$450/mo; table sums to $400–550 | Set prod headline to $550 or cut RDS/NAT cost; decide before budgets |
| C3 | ADR-007 / ADR-013 | ISR for millions of SKUs × 21 locales; sitemap and hreflang explode | Prerender top ~10k SKUs; on-demand ISR for rest; index only locales with translated content |
| C4 | ADR-004 | `Idempotency-Key` stored 24 h; Toss keys valid 15 days | Store ≥15 days on payment and payout routes |

**Open questions (owner or research):**

1. Phase names and exit gates: confirm against `05-roadmap.md`.
2. Zigzag and Ably flow walkthroughs not done; UX rows marked "unverified flow".
3. A4 (Titan v2 in Seoul) blocks FR-INT-014; fallback is PG FTS only.
4. Retention periods (NFR-PRV-006) need statute check.
5. Pen-test vendor cost: owner purchase gate.
