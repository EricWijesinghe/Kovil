# KOVIL 01 · Business

Status: Draft v1 · Date: 2026-12-07 · Owner: founder (solo) · Binding: [00-decisions.md](00-decisions.md). Conflicts resolved there, not here.
Sources: market and tech briefs (2026-12-07), cited `[S#]` where used. `Assumption:` = unverified, re-check before the dependent ADR. Calc = own arithmetic.
Cross-refs: requirements [02-requirements.md](02-requirements.md) · architecture [03-architecture.md](03-architecture.md) · platform [04-platform.md](04-platform.md) · roadmap [05-roadmap.md](05-roadmap.md) · operations [06-operations.md](06-operations.md) · growth [07-growth.md](07-growth.md) · strategy [08-strategy.md](08-strategy.md).

## 1. Executive Summary

| Item | Position |
|---|---|
| What | Multi-vendor commerce marketplace (KOVIL = 통신판매중개업자, ADR-032/033) for South Korea |
| Wedge | Affordable clothing for foreign residents (2,783,247 at end-2025, +5.0% YoY, calc [S24]), then food, USIM/eSIM, daily goods, Korean-living services |
| Expansion | Whole Korean market after wedge proves repeat purchase (gate in 05-roadmap) |
| Why now | Mobile ARC issued since 2025-01-10 [S28]; no fashion vertical found serving residents in several languages [S18] |
| Market | Core fashion online ₩32.62조 (2025), +0.2% (flat, zero-sum share fight) [S1]; online total ₩272.04조, +4.9% [S1][S2] |
| Price position | All-in seller fee target 5–6% incl. PG (Assumption, ADR-032) vs Ably 7.96%, Zigzag 9.5%, Musinsa avg 27.8% [S6][S10][S11] |
| Hard economics | Net platform take ~2.2% (Assumption) cannot repay ₩8–15k CAC from commission alone. Ads, referral, partner revenue and community channels are mandatory (see 2.2) |
| Differentiators | Foreigner-first onboarding (no RRN, Latin names, passport/ARC KYC tiers, ADR-011/017); seller-controlled ads (ADR-036); transparent fee; fast payout; security claim (Coupang breach benchmark [S16]) |
| Cost stance | Solo founder. Idle target ≤$150/mo nonprod, ≤$450/mo prod at launch (ADR-045, Assumption). No billable resource without owner gate |
| Owner blockers | Domain, AWS mgmt account, Toss live keys, SOLAPI sender, juso key, 통신판매업 신고, tax adviser, Apple/Google accounts, eKYC vendor (00-decisions open items) |

Decisions requested from owner:

| # | Decision | Default if no answer |
|---|---|---|
| D1 | Launch seller fee: all-in 5.5% incl. PG | Use 5.5%, publish before seller onboarding |
| D2 | Accept ads as mandatory revenue, not optional, from month 4 | Ads optional until 500 active sellers (Assumption) |
| D3 | Challenge to ADR-017 (see section 3.4 of this doc, 'Challenges') | Follow ADR-017 as written |
| D4 | Launch category order (clothing → food → USIM/eSIM → daily goods) | As written |

## 2. Business Analysis

### 2.1 Business model

| Revenue stream | Phase | Mechanic | Notes |
|---|---|---|---|
| Commission (take) | M1+ | Fee_policy % of order, order stores policy version (ADR-032) | Primary; ~2.2% net after PG (Assumption) |
| Seller ads (placements, campaigns) | M3+ | CPC/CPM bids, seller caps (ADR-036) | Must exceed CAC gap in 2.2 |
| Sponsored product/category | M4+ | Fixed placement fee | Labelled 'sponsored' (E19) |
| Partner campaigns | M3+ | Partner_id campaigns, revenue share via ledger | HireVisa SIM, eSIM, travel, visa, insurance |
| Seller plans (SaaS tier) | M6+ | Analytics, bulk import | Assumption: only if seller base >2,000 |
| Fulfilment / 신상마켓-style sourcing | Later | Optional logistics | Not in MVP |
| Billing subscriptions | Later (E15) | Domestic cards only (Toss) [S-tech] | Not in MVP |

Money flow (ADR-031/032):

```mermaid
flowchart LR
  B[Buyer] -->|card, Toss SDK| T[Toss Payments]
  T -->|payment_confirmed| L[(ledger_entry)]
  L -->|on 구매확정 or D+7 after delivery| P[seller_payable]
  P -->|지급대행 payout, admin approve >₩5M| S[Seller bank]
  L -->|fee_policy| R[platform_fee_revenue]
  R -->|ads, partner rev share| A[Ad income]
```

### 2.2 Unit economics sketch

Assumption: net take 2.2% after PG pass-through of ~3.3% (all-in 5.5%). Toss card fee not verified. Re-check in contract.

| AOV (order value) | Net take per order | CAC ₩8k (orders to repay) | CAC ₩15k (orders to repay) |
|---|---|---|---|
| ₩31k (new-buyer AOV, S31 one seller) | ₩682 | 11.7 | 22.0 |
| ₩43k (returning-buyer AOV, S31) | ₩946 | 8.5 | 15.9 |

Reading: a first buyer needs 9–22 orders to repay paid CAC from commission. Repeat rate is 90-day 20% target (Assumption). So:

- Paid acquisition alone fails. Use referral, community, partner (university, HireVisa-type) first (cheaper than paid installs, 07-growth).
- Ad revenue per active buyer must add ~₩1–3k/yr (Assumption) to close the gap.
- Seller-side: ₩1M GMV/mo at 5.5% = ₩55k fee vs ₩79.6k at Ably 7.96% → ₩24.6k/mo saving per seller (calc). That is the seller pitch.

Per-order variable cost (Assumption): notify ₩20 (SOLAPI per-message price UNVERIFIED), infra ~₩50 at target scale, support ~₩100. Contribution after variable cost ≈ ₩700 per ₩31k order.

### 2.3 Value proposition

| Segment | Core promise | Proof point | Anti-promise |
|---|---|---|---|
| Foreign customer (student, worker, marriage migrant) | Shop in your language, pay with your card, no RRN, no Korean phone needed | 21 locales, ICU, email OTP path (ADR-009/011), foreign-card path (open, see 3.1) | We do not require PASS or ARC to browse |
| Korean customer | Cheap, quick, trusted fashion | Lower price band than Musinsa/29CM, seller identity shown pre-checkout (art. 20) | Not a luxury catalogue |
| Seller (small brand, wholesaler) | Keep more of each sale, get paid in days | ~5.5% all-in, payout ≤7 days after 구매확정 (Assumption), seller-set ad caps (ADR-036) | No forced ads, no black-box optimizer |
| Partner (HireVisa-type) | Reach a captive, targeted audience | Partner campaign with sandboxed HTML (ADR-035), first-party attribution | No script injection into KOVIL pages |
| Staff / owner | Run the marketplace without a team | Console with approvals, audit log, budgets (ADR-006, ADR-041) | Owner cannot change critical settings (ADR-019) |

### 2.4 Category sequencing

| Wave | Category | Why | Gate to next |
|---|---|---|---|
| W1 | Clothing (의복 ₩22.26조, mobile 73.3%) | Largest online pool, wedge buyers buy it | 2,000 orders/mo, repeat 20% (Assumption) |
| W2 | Food/groceries (음식료 ₩37.82조, +9.5%) | Highest growth, purchase frequency | Cold-chain partner signed (owner) |
| W3 | USIM/eSIM (partner-only, telecom legal review, ADR-033) | Highest pain for newcomers | Legal review done |
| W4 | Daily goods, Korean-living services | Frequency and LTV | Support volume stable |

### 2.5 Business risks

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| CAC exceeds take | High | Critical | Ads + referral + partner; cap paid CAC at ₩8k (Assumption) |
| Sellers lured by Zigzag/Ably fee cuts | Medium | High | Fee lock 12 months for early sellers (Assumption) |
| Payout regulation tightened (20-day intermediary rule) | Medium | High | Design for 7-day release (ADR-032) |
| Foreign-card decline rate high | High | High | Toss foreign-card terms check before W1 |
| Solo founder bandwidth | High | High | Modular monolith, managed services, owner-gated scope |
| Coupang-scale breach | Low | Critical | Security-from-day-one (ADR-039/041), claim only after audit |

## 3. Competitor Analysis

### 3.1 Feature matrix

Legend: ✓ present · ✗ absent · ◐ partial · ? not verified. Competitor cells use brief facts only.

| Feature | KOVIL (target) | Zigzag | Brandi | Ably | Musinsa | 29CM | Coupang |
|---|---|---|---|---|---|---|---|
| Fashion vertical | ✓ W1 | ✓ | ✓ | ✓ | ✓ | ✓ | ◐ (general) |
| Affordable price band | ✓ | ✓ | ✓ | ✓ | ◐ | ✗ premium | ✓ |
| English UI | ✓ (21 locales) | ? | ? | ? | ? | ? | ◐ beta [S18] |
| Multi-language (≥5) | ✓ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ found |
| Foreigner onboarding (no RRN/PASS) | ✓ tiered (ADR-017) | ? | ? | ? | ? | ? | ◐ RRN or 외국인등록번호 once [S-tech] |
| Foreign card checkout | ◐ open (3.1 note) | ? | ? | ? | ? | ? | ✗ Coupay/ARC only [S19] |
| Seller-set ad bids and caps | ✓ (ADR-036) | ✗ no cap [S7] | ? | ✗ AI no choice [S7] | ✗ | ✗ | ◐ sponsored listings |
| Seller fee (all-in) | 5.5% target | 9.5% (8.5% <₩2.5M/mo) [S6] | ~13% + server fee (2021) | 7.96% [S6] | avg 27.8% [S11] | Musinsa-tier (est.) | 4–10.9% + ₩55k/mo [S17] |
| Seller payout speed | ≤7 days after 구매확정 (Assumption) | ? | ? | ? | monthly, up to ~2 mo [S12] | ? | ? |
| Seller identity pre-checkout (art. 20) | ✓ (ADR-033) | ? | ? | ? | ? | ? | ? |
| Dongdaemun wholesaler sourcing | ◐ later | ? | ? | ? | ✗ | ✗ | ✗ |
| Native app + PWA | ✓ Expo + console PWA | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Sandboxed partner HTML | ✓ (ADR-035) | ? | ? | ? | ? | ? | ✗ |
| Security posture claim | ✓ designed (ADR-039/041) | ? | ✗ rehab | ? | ? | ? | ✗ breach ₩624.7bn fine [S16] |

Note: "?" means not verified. Do not market a competitor gap that is "?" until verified.

### 3.2 Competitor profile (summary)

| Player | Status | Exploitable weakness | KOVIL move |
|---|---|---|---|
| Ably | MAU 9.4–10.0M, OP −₩43억 [S4][S5] | Fee creep 0→3→4%; no seller ad control | Lower all-in fee, seller-set bids |
| Zigzag | MAU 4.0–4.4M and falling; 9.5% from Jun 2026 [S6] | Bid ads with no cap; seller complaints | Capped, seller-owned budgets |
| Brandi | Rehabilitation filed 2025-09-16; negative equity [S9] | Sellers displaced | Direct outreach to displaced sellers |
| Musinsa | Revenue ₩1.468조, OP ₩1,405억 [S10] | Highest take (avg 27.8%), payout up to 2 months, competes with sellers | Contrast pitch: 5.5% and 7-day payout |
| 29CM | GMV ~₩1.3조 (est.) [S13] | Premium price band | Not contested |
| W Concept | OP −₩31억, ads ₩255억 [S13] | Buys growth | Avoid ad-led growth |
| Coupang | Active customers 23.9M (Q1 2026) [S14][S15] | Breach; English beta; foreign cards hard | Foreigner-first trust |
| Naver SmartStore | ~600k sellers (est.), stalled [S20] | Sellers must bring own traffic | Traffic via foreigner community |
| SSG / Gmarket / 11st | OP losses 2025 [S21] | Structural losses; Gmarket Alibaba JV | Not contested |
| AliExpress / Temu | MAU 9.3M / 8.4M [S15] | Weak trust, returns, delivery (Assumption) | Trust + local delivery |

### 3.3 Gaps KOVIL exploits (ranked)

| # | Gap | Evidence | Confidence |
|---|---|---|---|
| G1 | No multi-language fashion service for residents | Coupang English beta [S18]; none found | Medium (search limit) |
| G2 | Seller control over ads | Ably no choice [S7]; Zigzag no cap [S7] | High |
| G3 | Fee below Ably 7.96% | [S6] | High (published rates) |
| G4 | Payout speed | Musinsa 10th-of-month [S12] | High |
| G5 | Foreigner identity path | PASS fails on prepaid passport SIMs [S19] | High |
| G6 | Trust | Coupang ₩624.7bn fine [S16] | High |

### 3.4 Challenges to ADRs (business view)

- **Challenge to ADR-017 (identity tiers).** L2 eKYC is required for seller payout and >₩1M/mo sellers, but the eKYC vendor is unchosen and paid (owner-blocked). Result: W1 sellers (Dongdaemun wholesalers) cannot be paid at launch. Suggest: payout cap ₩1M/mo at L1 plus manual document check until L2 vendor is live (Assumption). Follow ADR-017 until owner decides.
- **Challenge to ADR-030 (Kovil Glass).** Saffron `#FFB547` on white glass ≈1.8:1 contrast (calc, WCAG AA needs 4.5:1). Use saffron only on dark-indigo surfaces (≈9.9:1 calc); use dark text on light glass. Scope the rule to tokens, not to brand.
- **Brief correction.** Brief says 1% share of ~₩0.68조 = "₩6.8bn". Correct value is ₩68억 (6.8 × 10⁹). Used correct value below.

## 4. Market Analysis

### 4.1 TAM / SAM / SOM

| Layer | Definition | Value | Basis |
|---|---|---|---|
| TAM (apparel online) | 의복+신발+가방+액세서리, KR online 2025 | ₩32.62조/yr | [S1] calc |
| TAM (broad) | Total KR online shopping 2025 | ₩272.04조/yr | [S1][S2] |
| SAM | Core fashion per capita × long-term foreign residents × 50% parity | ₩0.68조/yr | Assumption: per capita ₩630k (₩32.6조 ÷ 51.6M); 2,159,052 long-term [S24] |
| SOM Y3 | 1% of SAM | ₩68억 GMV/yr | calc (corrected, see 3.4) |
| SOM Y3 orders | ₩68억 ÷ AOV ₩40k | ~170k orders/yr (~14k/mo) | Assumption: AOV ₩40k |
| SOM Y3 buyers | 170k ÷ 2.5 orders/buyer/yr | ~68k active buyers | Assumption: 2.5 orders/yr |

### 4.2 SAM sensitivity (GMV ₩억/yr)

| Parity vs KR per-capita | SAM | 0.5% share | 1% share | 2% share |
|---|---|---|---|---|
| 30% | ₩4,080억 | 20.4 | 40.8 | 81.6 |
| 50% (base) | ₩6,800억 | 34 | 68 | 136 |
| 70% | ₩9,520억 | 47.6 | 95.2 | 190.4 |

Assumption: full parity SAM = ₩1.36조 (2.16M × ₩630k). Share = share of SAM actually sold on KOVIL.

### 4.3 Segment sizing (foreign residents, end-2025 [S24])

| Segment | Count | Wedge fit | Notes |
|---|---|---|---|
| Long-term residents | 2,159,052 | High | Core SAM base |
| Short-term | 624,195 | Low–med | Tourists, short stays; ads-led |
| Students | 308,838 (+17.1%) | High | Vietnam 38.9% of students [S25] |
| Work visa (단순기능 486,413; 전문 107,634) | 594,047 | High | Wages: 50.2% ₩2–3M/mo [S26] |
| Marriage migrants | 188,105 | High | Family and gifting buyers |
| China (largest group) | 980,670 (35.2%) | High | zh-Hans launch locale |

Assumption: priority locales zh-Hans, vi, th, uz, ru, ja, tl, en (ADR-029).

### 4.4 Market dynamics

| Signal | Data | Implication |
|---|---|---|
| Apparel flat | +0.2% core fashion [S1] | Share-taking, not growth |
| Food growing | +9.5% 음식료 [S1] | W2 timing |
| Shake-out | Balaan bankrupt 2026-02-24 [S9] | Traffic concentrates; displaced sellers |
| Regulation | Payout deadlines 35 d / 20 d (amendment 2026-09-17) [S23] | Design release ≤20 d (ADR-032) |
| Seller pool | Dongdaemun 80% of wholesalers in 신상마켓; 120–130k active retailers [S29] | Sourcing demand, seller acquisition |

## 5. User Personas

### 5.1 Customers

| ID | Persona | Profile | Languages | Identity tier | JTBD (job to be done) | Top pains | Key journey | Success metric |
|---|---|---|---|---|---|---|---|---|
| C1 | Vietnamese student, 22 | Lives in Seoul, budget ₩30k/order, on campus | vi, en | L0 (email) → L1 when KR SIM | Buy affordable, trendy basics that fit Korean weather | Price, sizes, Korean-only checkout | Browse → size guide → pay foreign card | 2 orders/mo |
| C2 | Chinese worker (단순기능), 31 | Factory job, ₩2.5M/mo, ARC holder | zh-Hans, ko basic | L1 + ARC KYC (L2 later) | Buy clothing without shop-in-Korean stress; send gifts home | Name fields, verification failures | Sign up with email → KR phone OTP → checkout | Repeat 90 d 20% |
| C3 | Uzbek engineer, 29 (전문) | Visa holder, English-first | en, ru | L0 → passport KYC | Reliable delivery, returns | Returns, delivery speed | Search → compare → review check | Return rate <5% |
| C4 | Korean shopper, 27 | Bargain fashion, mobile-first | ko | L1 (phone PASS-free, SOLAPI OTP) | Cheap, fast, trusted | Fake reviews, slow ship | Feed → sponsored → purchase | D30 8%+ |
| C5 | Marriage migrant, 38 | Gifting and family purchases | ko basic, vi/th | L1 | Buy for family abroad (reship not in MVP) | Language, trust | Partner campaign → purchase | Partner-referred share |

Sample journey (C2 onboarding):

```mermaid
flowchart TD
  A[Open app, pick locale zh-Hans] --> B[Email + password or passkey]
  B --> C{Has KR phone?}
  C -->|yes| D[SOLAPI OTP, L1]
  C -->|no| E[Email OTP, L0]
  D --> F[Browse, cart]
  E --> F
  F --> G[Checkout: Toss card, KR address via juso or free-text]
  G -->|foreign card declined| H[Retry with KR-issued card or help page]
  G -->|paid| I[Order tracking, 구매확정]
```

### 5.2 Sellers

| ID | Persona | Profile | Volume | JTBD | Pains | Journey | Success metric |
|---|---|---|---|---|---|---|---|
| S1 | Dongdaemun wholesaler | 80% of 신상마켓 wholesalers; ₩50–200M/yr | 500–5,000 SKU | Sell to retailers and foreign resellers at low fee, get paid fast | Fee creep, 2-month payouts | Onboard → bulk import → promo | Fee saving ₩ per month |
| S2 | Small brand owner | 1–3 people, ₩5–30M/yr | 50–300 SKU | Launch brand, test ads cheaply | Ad cost, no control | Onboard → product → campaign with cap | ROAS ≥2 (Assumption) |
| S3 | Displaced Brandi seller | Former Brandi seller | 100–500 SKU | Migrate catalog quickly | Lost traffic | Direct outreach → bulk import | Listings migrated in week 1 |
| S4 | Ably/Zigzag seller | Fee-sensitive | 200+ SKU | Lower fee, same reach | Fee creep | Fee calculator → switch | Net margin up |

Seller journey: product policy: L1 at signup; L2 needed for payout above caps (ADR-017, see 3.4 challenge).

### 5.3 Internal users

| ID | Persona | Console role | JTBD | Key actions | Guardrails |
|---|---|---|---|---|---|
| I1 | Founder (owner) | ADMIN (+ DEVELOPER on hardware key for critical) | Run marketplace, approve payouts, refunds over limit | Approve payout ≤₩5M (Assumption), dashboards | Cannot grant ADMIN; cannot write critical (ADR-012/019) |
| I2 | CS staff | STAFF | Resolve orders, returns, disputes | Refund under limit, ticket reply | MFA mandatory (ADR-010) |
| I3 | Merchandiser / reviewer | STAFF | Approve products, banners | `product:review`, creative review (ADR-035) | Cannot publish HTML without review |
| I4 | Marketing ops | STAFF | Run campaigns, A/B | Campaign CRUD, flags via DEVELOPER | Budgets capped |
| I5 | Developer (owner) | DEVELOPER | Config, flags, audit, jobs | Critical settings with 24 h cooldown (ADR-019) | Audit log append-only |

### 5.4 Jobs-to-be-done summary

| Persona group | Core JTBD | Priority |
|---|---|---|
| Foreign customer | Buy in my language and card, without Korean-only verification | P0 |
| Korean customer | Cheap and trusted fashion | P0 |
| Seller | Keep more of each sale, paid fast | P0 |
| Partner | Targeted reach with safe creatives | P1 |
| Staff/owner | Safe operations, audited money | P0 |

## Open Questions (unnumbered)

| Q | Question | Owner / source |
|---|---|---|
| Q1 | Toss foreign-card acceptance and 3DS terms (brief: unchecked) | Toss sales |
| Q2 | Is 플랫폼 공정화법 enacted? (brief: unconfirmed) | Legal |
| Q3 | SOLAPI per-message price | Console |
| Q4 | juso.go.kr eligibility for a non-KR registrant | 도로명주소 도움센터 |
| Q5 | Payout cap for L1 sellers (challenge 3.4) | Owner decision D3 |
