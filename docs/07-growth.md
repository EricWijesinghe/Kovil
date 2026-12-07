# KOVIL 07 · Growth: Marketing, SEO, Acquisition, Revenue, Ads, Analytics, AI

Status: Draft v1 · Date: 2026-12-07 · Owner: founder (solo) · Binding parent: `00-decisions.md` (ADR-001…045). Cross-refs: `01-business.md` (business model), `02-requirements.md` (epics), `03-architecture.md` (module detail), `04-platform.md` (payments/notify), `05-roadmap.md` (phases, dates), `06-operations.md` (SLOs, cost), `08-strategy.md` (positioning/priorities).
Style: `Assumption:` = unverified, re-check before the dependent ADR. Sources: research briefs `market` [S#] and `tech`. Sections 27–31 are the requested deliverables; A1–A3 are the extra design sections (renumbered from 32–34 to avoid clash with 08 §32–36) requested in the same brief.

## Contents
27. Marketing Strategy · 28. SEO Strategy · 29. Seller Acquisition Strategy · 30. Customer Acquisition Strategy (+ retention) · 31. Revenue Opportunities · A1. Advertising Platform Design · A2. Marketing Analytics & Attribution · A3. AI Features Roadmap

---

## 27. Marketing Strategy

### 27.1 Positioning

| Item | Decision |
|---|---|
| Wedge | Affordable clothing for 체류외국인 (2.78M total, 2.16M long-term, end-2025) [S24]; clothing first, then food, USIM/eSIM, daily goods, Korean-living services (ADR-001 modules; `catalog` categories) |
| Promise (one line) | "Shop Korea's fashion in your language, pay with any card, ship to your door, sell with a fee you can read." |
| Proof points | 21 locales (ADR-029); all-in fee ≤5–6% PG-included (ADR-032, Assumption); seller-controlled ad bids (ADR-036); foreign-card path via Toss standard card payment (ADR-031); no RRN ever stored (ADR-039) |
| Who we are not | Not a luxury editorial site (29CM tier), not a flash-deal gamified app (Temu/AliExpress), not a brand-curated gated marketplace (Musinsa) |
| Competitor contrast (sell against) | Ably 7.96% all-in, zero ad control [S6][S7]; Zigzag 9.5%, bid ads no cap [S6]; Musinsa avg 27.8%, payout up to ~2 months [S11][S12]; Coupang English UI beta, foreign cards via Coupay only [S18][S19] |
| Brand personality | Calm, precise, bilingual-feeling. Kovil Glass UI (ADR-030). Korean-native voice in ko, plain-language voice elsewhere. No stereotyped "K-cute" styling for foreign audiences |

### 27.2 Target segments (priority order)

| # | Segment | Size (source) | Need | Channel fit | Priority |
|---|---|---|---|---|---|
| S1 | Long-term foreign residents, 20s–30s, workers and students | Long-term 2.16M [S24]; students 308,838 (+17.1%) [S24]; work visa 594,047 [S24] | Affordable everyday clothing, sizing that fits, no card or ID blockers | Community groups, universities, employer chats, Xiaohongshu/Instagram/YouTube (language-specific) | P0 |
| S2 | Marriage migrants and their families | 188,105 [S24] | Family goods, gifts to home country, Korean and home-language support | Local community centres, partner orgs | P1 |
| S3 | Korean value-seekers who already buy on Ably/Zigzag | Ably MAU 9.4–10.0M, Zigzag 4.0–4.4M and falling [S4][S5] | Lower fee passes to price, faster payout (seller side) | Performance ads, referral | P1 (after P0 proves retention) |
| S4 | Tourists / short-term (624,195 short-term residents [S24]) | Short-term residents | Pay with foreign card, international shipping | Travel partners, eSIM partner | P2 (no MVP) |

Assumption: S1 is ~60–70% of day-1 buyers. Validate with the first 90 days of cohort data (see A2).

### 27.3 Brand architecture

| Layer | Name | Use |
|---|---|---|
| Master | KOVIL | All surfaces; `kovil.<domain>` deep links (ADR-043) |
| Seller area | "KOVIL Sell" (label, inside customer app) | Seller onboarding copy; one app store listing (ADR-005) |
| Ad surface | "Sponsored" / "광고" label, always visible (ADR-036) | Honest labeling, required |
| Partner | "Partner" badge + partner logo rules | HireVisa-type campaigns; partner may not imitate KOVIL UI |
| Console | "KOVIL Console" (internal) | Never marketed |

### 27.4 Channels (MVP to scale)

| Channel | Phase | Cost model | Expected role (Assumption) | Owner action |
|---|---|---|---|---|
| Owned: app + web (SEO) | MVP | Engineering time | 30–40% of new buyers by M6 | none |
| Referral (in-app) | MVP | Credit cost ~ CAC-neutral | 15–20% | none |
| Community/university partners | M2+ | Free + revenue share | 10–15% | partner contracts (legal) |
| Influencer (micro, KR and home-language) | M3+ | Fixed fee or CPA | 10% | 추천·보증 표시 compliance check |
| Paid social (Meta, TikTok, Xiaohongshu) | M3+ | CPI/CPA | Capped at ≤40% of acquisition budget | Account setup; overseas data transfer review (see A2.4) |
| Search ads (Naver, Google, Kakao) | M4+ | CPC | Brand + category terms | Accounts; cap via budget |
| Email / push / 알림톡 | Ongoing | Per message (SOLAPI, unverified) | Retention, not acquisition | SOLAPI sender + Kakao 채널 (owner) |
| Offline (campus, 외국인 복지센터) | M4+ | Print + staff time | Local trust | None |

Rule: paid acquisition may not exceed 40% of acquisition budget until D30 ≥ 8% and 90-day repurchase ≥ 20% (targets from 30.3; Assumption).

### 27.5 Content strategy (summary; detail in 28.6)

| Pillar | Example | Format | Language |
|---|---|---|---|
| Arrive and live (입국 가이드) | ARC/mobile ARC steps, bank and SIM basics, Korean-sizing guide | Guide, checklist, video | 21 locales (AI draft + human review for P0 locales) |
| Dress for Korea | Season guides, layering for 장마/겨울, size conversion (KR vs US/EU/VN) | Lookbook, size table | ko, en, zh-Hans, vi, th, uz, ru, ja, tl |
| Shop smart | Returns, payout-free fees explained, foreign-card how-to | FAQ, explainer | Same |
| Seller stories | Dongdaemun wholesaler, first 30 days | Case study | ko, en (acquisition) |

Editorial rules: every translated page carries `source_locale`; human review before publish for P0 locales; no unverified claims about visas, ARC or laws (link to official source, e.g. 출입국·외국인정책본부 pages, verified at publish time).

### 27.6 Calendar of Korean commerce seasons and foreign home-country dates

| Month | Korean season / event | Foreign-community dates (overlap) | KOVIL action (type) |
|---|---|---|---|
| Jan | 신정 (1/1); winter clearance | — | Clearance, New Year gift guide (sale) |
| Feb | 발렌타인 (2/14); 설날 (lunar new year, date per year; Assumption: 2027-02-06, verify) | 중국 춘절, 베트남 Tết (same window, verify per year); 2월 말 개학 | 설 gift + home-country send (feature); student back-to-campus (campaign) |
| Mar | 화이트데이 (3/14); spring arrivals; 신학기 | Uzbekistan Navruz (3/21, verify) | Spring new arrivals (feature); Navruz capsule (campaign, UZ locale) |
| Apr | 봄 세일 | Thailand Songkran (4/13–15, verify) | Spring sale; Songkran promo (TH) |
| May | 가정의 달: 어린이날 5/5, 어버이날 5/8, 스승의날 5/15, 부부의 날 5/21 | — | Family gift bundles (campaign) |
| Jun | 상반기 결산 sale (6월 말); 6/1 deals; 현충일 6/6 | 중국 618 (6/18) | 618 campaign (ZH locale) |
| Jul | Summer new; 장마 rain gear; 여름휴가 pre-sale (late Jul) | — | Rainwear + summer (campaign) |
| Aug | 광복절 (8/15); 2학기 back-to-school (late Aug) | — | Back-to-school (campaign, students) |
| Sep | 추석 (lunar 8/15, date per year); fall arrivals | 필리핀 Christmas season starts ~Sep (Assumption) | Chuseok gift (feature); fall (campaign) |
| Oct | 개천절 10/3; 한글날 10/9 | — | Fall layering (campaign) |
| Nov | 블랙프라이데이 (Assumption: 4th Friday); 11.11 (빼빼로데이, 중국 광군제); 수능 (3rd Thu) | 광군제 (11/11) | Black Friday (big campaign), 11.11 (ZH locale) |
| Dec | 크리스마스; 연말 결산; 신년 pre-sale | Philippines Christmas (longest season) | Year-end + holiday gifts (campaign) |
| Monthly | 급여일 ~25일 (Assumption: common pay date) | — | Payday week promotions (campaign) |

Rules: calendar lives in `ads` campaign table with `season` tag; no campaign launches without a `campaign` row and owner sign-off (ADR-036, stage gate). Avoid sending ad-type push 21:00–08:00 (ADR-034).

### 27.7 Marketing governance

| Area | Rule |
|---|---|
| Ad claims | No "lowest price" claims without price-check evidence; fee claims must match published `fee_policy` version (ADR-032) |
| 표시광고 | Sponsored label; 추천·보증 disclosure for influencers and reviews; no fake reviews (review module checks) |
| Consent | 광고성 정보 requires separate consent (ADR-034); tracking consent before non-essential cookies/SDKs |
| Partner claims | Partner HTML is reviewed (ADR-035); insurance and visa offers only via licensed partners (see 31.6) |

---

## 28. SEO Strategy

### 28.1 Principles

| Principle | Implementation |
|---|---|
| Crawlable product pages | Next.js App Router, SSR/ISR (ADR-007): product/category ISR revalidate 300 s + on-demand purge from `ProductChanged` outbox event |
| One URL per locale | `/{locale}/...` canonical per locale (ADR-007); no locale via cookie-only |
| Index only what sells | Thin/out-of-stock pages noindex after 30 days; search-result pages noindex |
| Performance | LCP ≤2.5 s p75 mobile; INP ≤200 ms; CLS ≤0.1. Assumption: targets, measured via RUM (Sentry/Cloudflare, see A2) |

### 28.2 Multilingual hreflang

| Rule | Detail |
|---|---|
| Cluster | Each page lists all locale alternates + `x-default` (→ en). Hreflang must be reciprocal or ignored |
| Locales | 21 (ADR-029). Indexed locales (launch): ko, en, zh-Hans, vi, th, uz, ru, ja, tl (9). Other 12 locales: UI-only until translated product content exists; product pages canonical to en, not indexed |
| Format | Sitemap `xhtml:link` alternates (preferred at scale) plus HTML `<link rel="alternate">` on rendered pages |
| Untranslated fallback | Serve source-language content with `lang` set to the source; no duplicate machine text indexed unless reviewed (quality gate) |
| Naver | Naver does not rely on hreflang; Korean (`ko`) pages carry the Naver-facing signals. Assumption: separate Korean canonical per page only |
| Daum/Kakao | Assumption: Daum search uses sitemap and meta; verify with the webmaster tool at launch |

Why: indexing 21 locales × every product multiplies URLs by 21 with thin duplicates. The 9-locale index policy is the cap.

### 28.3 Structured data (schema.org)

| Page | Types | Required fields (Google merchant listing) |
|---|---|---|
| Product | `Product`, `Offer`, `AggregateRating` (only real reviews), `Brand`, `BreadcrumbList` | name, image, sku, offers.price (KRW), priceCurrency `KRW`, availability, shippingDetails, hasMerchantReturnPolicy |
| Category | `CollectionPage`, `BreadcrumbList`, `ItemList` | Items with url |
| Seller | `Organization` (business identity per E-commerce Act art. 20) | legalName, address, telephone, 통신판매업 번호 (ADR-033) |
| Article/Blog | `Article`, `Author` (org), `datePublished`, `dateModified` | — |
| FAQ | `FAQPage` (only on KOVIL-owned FAQ pages) | — |

Rules: JSON-LD generated from the same DTO as the page (no drift). Price in JSON-LD must equal displayed price; mismatch test in CI for 100 sampled products.

### 28.4 Sitemaps at million-product scale

| Quantity | Value (Assumption) |
|---|---|
| Live products, year 1 | 200k–500k |
| Live products, long-term | 2M (ADR scale target: millions) |
| Indexed locales | 9 (28.2) |
| URLs at 2M products | 2M × 9 = 18M product URLs |
| Sitemap file limit | 50,000 URLs and 50 MB uncompressed per file (Google sitemap spec) |
| Files at 2M products | ~360 product sitemaps + category/content sitemaps |
| Sitemap index | One `sitemap-index.xml` (limit 50,000 entries; 360 is fine; at 10M products ≈1,800 files, still fine) |

Design:
- Generated nightly from DB and incrementally on change (`sitemap_shard` table: locale × shard of 50k by `id` range; regenerate only dirty shards via outbox).
- `lastmod` set from `products.updated_at`; sitemaps stored in S3, served via Cloudflare cache.
- Separate files: `products-{locale}-{n}.xml`, `categories-{locale}.xml`, `content-{locale}.xml`, `images-{n}.xml` (image sitemap for product images).
- Submit via Google Search Console and Naver Search Advisor (sitemap submission); verify site ownership with DNS/meta tag (owner: domain required, see 00 open items).
- Crawl budget: prioritise new and price-changed products (`lastmod` tiers); noindex stale out-of-stock >30 days.

### 28.5 Search-engine specifics

| Engine | Action | Status |
|---|---|---|
| Google | Search Console, Merchant Center feed (product rich results), Core Web Vitals | Assumption: Merchant Center available for KR merchant. Verify |
| Naver | Search Advisor, Korean title/meta, Naver Shopping feed (later, needs Naver seller account), 블로그 for distribution | Assumption: feed API details to verify; Naver crawler handles SSR |
| Daum / Kakao | Webmaster tool, sitemap; Kakao channel for CRM not SEO | Verify current tool name and policy |
| Bing | Submit sitemap; low priority | — |
| AI answer engines | Keep FAQ and guides answer-first; `robots.txt` policy per crawler decided in 06-operations | Assumption |

### 28.6 Content SEO plan

| Asset | Count (year 1, Assumption) | Keyword type |
|---|---|---|
| Category landing pages | 30–50 per locale (indexed locales) | Commercial: "korea women winter coat cheap" in local languages |
| Size conversion pages | 1 hub + ~20 chart pages | Informational, high intent |
| Arrival guides | 40 articles (ko source + translations) | Informational: "ARC 발급", "korea bank account for foreigners" |
| Season lookbooks | 4 per year × 9 locales | Seasonal |
| Brand/price guides | Avoid brand-name keyword pages until brand partnerships exist | — |

Key rule: never create thin or duplicated category pages (min 5 products or noindex).

### 28.7 Technical SEO checklist (launch gate)

| Item | Gate |
|---|---|
| `robots.txt` generated, sitemap referenced | Yes |
| Canonical + hreflang reciprocal test (CI crawler sample) | Yes |
| 404 for unknown product, 410 for permanently removed > 90 days | Yes |
| Redirects on slug change (`product_slug_history`) | Yes |
| Image alt text from product attribute, AVIF/WebP via pre-resized S3 variants (Assumption: Cloudflare Images is paid, owner gate) | Yes |
| JS-off render of product page includes price, title, description | Yes |

---

## 29. Seller Acquisition Strategy

### 29.1 Target sellers

| Tier | Who | Count (source) | Hook |
|---|---|---|---|
| A | Dongdaemun wholesalers and retailers sourcing via 신상마켓 | 80% of Dongdaemun wholesalers; 23k wholesalers and 400k retailer members cumulative; 120–130k active retailers [S29] | Low fee, payout fast, foreign buyers as new demand |
| B | Displaced Brandi sellers | Brandi in court rehabilitation since 2025-09-16; 2024 revenue ₩195억 [S9] | Direct outreach; migration help |
| C | Zigzag/Ably sellers hit by fee rises | Zigzag 9.5%, Ably 7.96% [S6] | Fee comparison calculator |
| D | SmartStore sellers wanting a second channel | ~600k (est.) [S20] | Bulk listing import |
| E | Brand/design labels with international demand | Assumption | Exclusive launch |

### 29.2 Offer (launch terms, owner decides)

| Term | Proposal | Basis |
|---|---|---|
| Commission (all-in target) | ≤5–6% PG-included (ADR-032, Assumption) | Ably 7.96%, Zigzag 9.5%, Musinsa 27.8% [S6][S11] |
| Ads | Optional; sellers set bid and daily cap (ADR-036) | Brief: sellers have no control at Ably; no cap at Zigzag [S7][S8] |
| Payout | Released at 구매확정 or D+7 after delivery (A12); payout batch next business day | ADR-032; regulation proposal 20 days [S23] |
| Fee transparency | `fee_policy` version shown in seller dashboard | ADR-032 |
| Seller identity | 통신판매업 번호 + 사업자등록번호 collected at onboarding and shown pre-checkout | E-commerce Act art. 20 (ADR-033) |
| Individual sellers | Allowed with L1; payout needs L2 (ADR-017) and PARTIALLY_APPROVED (<10M KRW/week cap until then) [tech brief] | Toss 지급대행 rules |

Blocker: seller payout needs L2 eKYC (vendor contract is paid, owner-blocked) and 통신판매업 신고 for KOVIL (owner-blocked). Pre-launch seller acquisition = waitlist and onboarding without live payouts.

### 29.3 Funnel and targets (Assumption)

| Stage | Metric | Target M3 | Target M12 |
|---|---|---|---|
| Lead | Waitlist sign-ups (A–E) | 300 | 3,000 |
| Applied | Seller application with KYC L1 | 100 | 1,000 |
| Verified | L2 done + identity (seller-verified) | 40 | 400 |
| Listing live | ≥10 SKUs live | 25 | 300 |
| Active | ≥1 order/month | 15 | 200 |
| Retained | Active 3 months | 10 | 150 |

Assumption: 1,000 active sellers at M18 requires ~10k applicants; the brief cites 120–130k active retailers in 신상마켓, so the top of the funnel is not the constraint, conversion is.

### 29.4 Channels

| Channel | Motion | Cost | Notes |
|---|---|---|---|
| 신상마켓 community | Founder-led outreach, Dongdaemun meetups | Time + travel | Brief: no transaction fee on 신상마켓; 2025 revenue ₩307억 [S29]. Do not imply partnership without a signed agreement |
| Direct outreach to Brandi sellers | Email/phone with migration checklist | Time | Brandi court status to be re-checked before outreach (M&A pending as of Feb 2026) [S9] |
| Fee calculator page (SEO) | "Ably vs Zigzag vs KOVIL fee" calc | Content | Use only verified competitor fees, date-stamped |
| Seller referral | Sellers bring sellers, fee credit (see 30.5) | Credit | Fraud rules: no self-referral |
| Bulk import | CSV/Excel + SmartStore export if terms allow | Engineering | Check each platform's ToS before offering export tool |
| Trade fairs and associations | Booths | Paid (owner gate) | Later |

### 29.5 Seller success program (retention)

- Onboarding in 7 steps with checklist; first listing in <30 min target (Assumption).
- Seller dashboard: sales, returns, payout date, fee breakdown, ad spend (ADR-036 reporting).
- Seller assistant (AI, P8 in A3): listing title/translation, size chart draft, pricing hints from category median (no personal data).
- Payout SLA published; alert when payout delayed.

### 29.6 Contract template (design now, cheap)

Clauses to include from day 1 (Assumption; follows the proposed 공정화법 draft in [S23]/ADR-033): written terms, 15-day notice before fee change, 7-day notice before suspension, 30-day notice before termination, no retaliation, cross-listing limits, damages split. Legal review = owner-gated.

---

## 30. Customer Acquisition Strategy (+ Retention)

### 30.1 Funnel

```mermaid
flowchart LR
  A[Visit: SEO / social / referral / partner] --> B[Sign-up L0: email or phone OTP]
  B --> C[Activate: first browse + language set]
  C --> D[First order]
  D --> E[Repeat order within 90 d]
  E --> F[Loyal: 3+ orders or referrer]
  D -.-> G[Dormant 60 d: reactivation]
  G -.-> E
```

| Stage | Metric | Benchmark (brief) | KOVIL target (Assumption) |
|---|---|---|---|
| Sign-up | Visit → signup | Not found | 6–10% of app installers; 3% of web visitors |
| Activate | Signup → first browse 24 h | — | 60% |
| First purchase | Signup → first order 7 d | — | 15% |
| Retention | D1 / D7 / D30 (e-commerce app) | D1 12.6%, D7 6%, D30 3%; marketplace D30 8% [S30] | D1 ≥12%, D7 ≥6%, D30 ≥8% |
| Repeat | 90-day repurchase | Ably seller 12–15%, top 20% [S31] | Buyers 90-d repeat ≥20% |

### 30.2 CAC and LTV (Assumption; no Korea fashion CAC found)

| Input | Value | Source |
|---|---|---|
| Blended cost per first purchaser | ₩8–15k | Assumption (brief §5: Korea Meta installs $1.4–16 est.) [S30] |
| AOV | ₩40k | Assumption (Ably returning buyer ₩43k, new ₩31k [S31], single seller) |
| Orders per buyer per year | 2.5 | Assumption |
| Platform net take per ₩ GMV | 5.5% all-in minus PG 3.3% = 2.2% | Assumption (PG rate not verified; see 31.1) |
| Commission-only LTV, 2 years | ₩40k × 2.5 × 2 × 2.2% = ₩4,400 | calc |
| LTV:CAC rule | ≥3 (brief rule of thumb) [S31] | — |

Implication: commission alone does not recover ₩8–15k CAC in 2 years. Acquisition needs ads, membership or fulfilment revenue per buyer of ~₩1.8–5.4k/yr, or higher AOV. See 31.7 and Challenge note in 00 (ADR-032).

### 30.3 Retention system

| Mechanic | Design | Cost | Phase |
|---|---|---|---|
| Points (적립금) | 1% on order, 2% for reviews with photo; expires 365 d; FIFO ledger in `ledger_entry` (points are liability, not cash) | Points liability | MVP |
| Coupons | Single-use, per-user cap, budget tied to `campaign` | Campaign spend | MVP |
| Membership (tier) | Bronze/Silver/Gold by 12-month GMV; free shipping threshold | Discount cost | M6+ (after L1 phone verification for tiers) |
| Referral | See 30.5 | Credit | MVP |
| Restock/price alerts | Wishlist + push | Notify | M3 |
| Lifecycle CRM | See 30.4 | Notify | MVP |

Rule: no cash-equivalent balance (no stored value), avoiding e-money licence (전자금융업) risk. Counsel review before any stored-value feature (owner gate).

### 30.4 CRM lifecycle

| Stage | Trigger | Message | Channel | Consent class |
|---|---|---|---|---|
| Welcome | Sign-up | Language-matched welcome + first-order coupon | Email, in-app | Service notice (no ad consent needed) |
| Browse abandon | Cart idle 24 h | Reminder with item photo | Push, email | Ad-type if promo → needs consent |
| Post-purchase | Delivery done | Review request + 적립 | Push | Service notice |
| Payday week | 급여일 window | Wishlist items on sale | Push | Ad-type (consent + quiet hours) |
| Dormant | 60 d no order | Win-back coupon | Email, 알림톡 | Ad-type |
| Churn | 180 d no login | Final notice, opt-out | Email | Service notice |

All ad-type messages: consent check → quiet-hours check (21:00–08:00 window, A8) → template per locale → unsubscribe link (ADR-034).

### 30.5 Referral

| Item | Rule |
|---|---|
| Reward | Referrer ₩3k credit after referee's first order ≥ ₩20k (Assumption); referee ₩3k credit |
| Caps | ₩100k/user/year; campaign budget cap |
| Anti-fraud | Device/IP/phone uniqueness; no self-referral; credit released after 구매확정 (not at order) |
| Legal | 경품 및 경품 제공 limits apply to large rewards (verify threshold); keep rewards as points |
| Data | Referral code in `referral` table, attribution via server-side event |

### 30.6 Influencer and affiliate

| Program | Structure | Compliance |
|---|---|---|
| Creator (micro, 5k–50k followers, KR and home-language) | Product + fixed fee or CPA (coupon code) | Mandatory #광고 / 제공 disclosure per 추천·보증 심사지침 (Assumption: current guidance, verify) |
| Affiliate links | Tracked `kcid` links, 30-day cookie only with consent | Consent for cookies |
| Creator contract | Templates; no guaranteed sales claims | Legal review (owner gate) |
| Brand ambassadors | Later (M9+) | — |

### 30.7 Partner program (HireVisa-type)

| Partner type | Example | Offer | Revenue share |
|---|---|---|---|
| Telecom/eSIM | HireVisa SIM card, eSIM | Banner + landing page + bundle | CPA per activated line (Assumption) via settlement ledger (ADR-036) |
| Community/education | Universities, language schools | Student discount page, co-branded landing | % of GMV from referred students (Assumption 2–3%) |
| Finance/insurance | Insurance, remittance | Landing + lead form | Only via licensed partner; KOVIL does not solicit insurance (see 31.6) |
| Logistics | Delivery | Shipping rates | Negotiated |
| Travel/visa | Visa info, travel | Information only | No fee for filing services (행정사법 risk, see 31.6) |

Partner pages run through ADR-035 sandbox, with partner logo rules in 27.3.

### 30.8 Email, push, and 알림톡 stack

| Channel | Provider | Use | Limits |
|---|---|---|---|
| Email | SES (ADR-034) | Transactional + marketing (opt-in) | Unsubscribe mandatory on ads |
| Push | Expo Push → FCM/APNs (ADR-043) | Order + promo (opt-in) | Quiet hours on ads |
| 알림톡 | SOLAPI (ADR-034, Basic plan Assumption 29,000원/mo, unverified price) | Order notices (KR phone) | Requires Kakao 채널 and sender registration (owner) |
| SMS | SOLAPI | OTP and fallback | SMS ≤90 bytes; LMS ≤2,000 bytes EUC-KR [S, tech brief] |
| In-app inbox | Own | Permanent record | — |

---

## 31. Revenue Opportunities

### 31.1 Commission (core)

| Item | Value | Note |
|---|---|---|
| Launch all-in target | ≤5–6% PG-included (ADR-032) | Assumption |
| PG rate (Toss card) | UNVERIFIED (assume 3.3%) | Must confirm with Toss sales before pricing |
| Net platform take at 5.5% all-in | ~2.2% of GMV | calc |
| GMV scenario: 1% share of wedge | ₩6.8bn/yr (brief calc) [brief] | Assumption: ₩0.68조 wedge × 1% |
| Net commission at ₩6.8bn GMV | ~₩150m/yr before ops | calc: 6.8bn × 2.2% |

Challenge to ADR-032: "≤5–6% all-in including PG" leaves ~2–3% for KOVIL when Toss PG is ~3–4% (Assumption, unverified). Options: (a) negotiate PG below ~2.5% at volume; (b) quote commission ex-PG and show PG separately (headline fee rises); (c) rely on ads/membership for margin. Owner decision needed before seller launch.

### 31.2 Advertising (see A1)

| Product | Buyer | Pricing | Target share of revenue (Assumption, M12) |
|---|---|---|---|
| Sponsored product (search/category) | Sellers | CPC, bid + daily cap | 10–15% of GMV-equivalent is not the target; target ad revenue = 30% of commission revenue |
| Category/home banner | Sellers, partners | Fixed-price per day or CPM | — |
| Campaign landing (partner) | Partners | CPA or fixed | — |

### 31.3 Seller subscriptions (optional tiers)

| Tier | Price (Assumption) | Includes | Excludes |
|---|---|---|---|
| Free | ₩0 | Listing, dashboard, payout | Bulk tools, analytics export |
| Pro | ₩29k/mo (SOLAPI-like tier, Assumption) | Bulk upload, price history, ad credits ₩30k/mo | Fee discount not included |
| Enterprise | Negotiated | API, dedicated support | — |

Rule: subscriptions never change commission for the same GMV tier without fee_policy version bump (ADR-032). Subscription billing = domestic cards only (Toss billing, tech brief), so seller subscriptions must be paid by domestic card or bank transfer. Assumption: sellers are mostly domestic, so acceptable.

### 31.4 Fulfilment (later, phase 5+)

| Option | Model | Ops load | Phase |
|---|---|---|---|
| Seller ships | Default | None | MVP |
| 3PL partner pickup | Partner, per-parcel fee + margin | Partner integration | M9+ |
| KOVIL warehouse | Inventory owned | High (capital, labour) | Not planned (capital discipline, brief) |

Note: 신상마켓 sourcing and fulfilment integration is a later option (brief §4).

### 31.5 Data and insights

| Product | Data | Privacy rule |
|---|---|---|
| Seller analytics | Own sales, traffic, search terms (aggregated) | No buyer identifiers; k≥10 minimum |
| Trend report (paid) | Category search trends, aggregated | Aggregated only; no personal data sold (PIPA) |
| Brand insights | Demand by locale and category | Aggregated; no sale of personal data |

### 31.6 Partner campaigns and regulated offers

| Offer | Revenue | Regulatory gate | Decision |
|---|---|---|---|
| eSIM / USIM (HireVisa SIM) | CPA per line | Telecom reseller rules (전기통신사업법, verify) and USIM resale risk (prior PLAN; ADR-033) | Partner-only listings, legal review first |
| Insurance | Commission | 보험업법 (insurance solicitation licence for compensation) | Partner licence holder only; KOVIL shows info, no compensation for solicitation without licence. Verify |
| Visa services | Referral fee | 행정사법 (compensation for filing services by unlicensed persons restricted; Assumption, verify) | No referral fee for filing; info and licensed partner link only |
| Travel | CPA | Standard advertising rules | Allowed with sponsored label |
| Remittance / banking | CPA | 전자금융업, 대부업 (verify) | Later; licensed partners only |

### 31.7 Fintech and membership

| Option | Phase | Gate |
|---|---|---|
| Instalment (할부) via Toss card | MVP (standard Toss flow) | Included in PG |
| Membership fee | M6+ | Domestic cards only (billing rule) |
| BNPL / deferred payment | Not planned | Credit licence and partner needed |
| Stored value / prepaid points | Not planned | 전자금융업 licence risk; points only (30.3) |
| Seller advance payout (선정산) | M12+ | Risk model + licence review; fees on advance |

### 31.8 Revenue plan (Assumption, M12, KRW)

| Line | Basis | M12 target |
|---|---|---|
| Commission | GMV × net take | GMV-dependent; see 31.1 |
| Ads | 30% of commission (rule above) | — |
| Subscriptions | 50 Pro × ₩29k × 12 | ~₩17m/yr |
| Partner CPA | 10 partners × 20 CPA × ~₩5k (Assumption) | ~₩1m/yr |
| Membership | M6+ | — |

Honest read: at launch scale, revenue is driven by commission and ads, not subscriptions. Partner and subscription lines are small until GMV is material.

---

## A1. Advertising Platform Design

Scope: internal `ads` module (ADR-036); sandboxed creatives (ADR-035); SEO side in 28.

### A1.1 Placement and ad types

| Placement | Ad type | Pricing | Targeting | Max per session (Assumption) |
|---|---|---|---|---|
| Home hero (banner) | Partner or seasonal campaign, image/HTML | Fixed-price CPD (staff-approved) | Locale, device | 1 impression per 24 h per user |
| Category strip | Category banner | Fixed-price CPD | Category, locale | 2/day |
| Search top | Sponsored product | CPC (first-price, seller bid cap) | Query, category, locale | Frequency: 3/day |
| Product detail inline | Related sponsored | CPC | Product category | 3/day |
| Campaign landing | Partner landing page | CPA or fixed | Campaign link | — |
| Seller promotion | Seller-bought boost on own products | CPC | Own category | 3/day |

Labelling: "Sponsored" / "광고" on every ad unit (ADR-036).

### A1.2 Targeting

| Allowed | Basis | Disallowed |
|---|---|---|
| Locale (UI language) | Declared at sign-up or set in app | — |
| Category interest | First-party browse/purchase, aggregated into 10–20 interest buckets | Inference of religion, health, or nationality as a targeting attribute |
| Device, time of day | Request metadata | Precise location (위치정보법; not collected at launch, verify) |
| Campaign season | Calendar (27.6) | — |
| Consent state | Ad consent (ADR-034) | Targeting without consent (only contextual) |

Rule: targeting never uses nationality, visa status, or ethnicity, even though these correlate with the wedge. Use language and interests. Sensitive-attribute rule keeps PIPA risk low.

### A1.3 Auction, pricing, and pacing

| Mechanism | Rule |
|---|---|
| Sponsored product ranking | `score = bid_krw × pCTR`, pCTR = smoothed historical CTR per (product, placement) with Bayesian prior (Assumption: prior 1%, 1,000 pseudo-impressions) |
| Price | First-price (ADR-036) with reserve price per placement; sellers see effective CPC |
| Bid cap | Seller-set cap per campaign and daily budget (no silent overspend) |
| Fixed-price slots | Staff sell CPD or CPM on hero/category; owner-approved rate card |
| Frequency cap | Per user per day (table A1.1) |
| Pacing | Even daily spread: target spend = budget × elapsed fraction; hour cap = daily/24 × 1.5 (Assumption). Stop when budget spent |
| Budget safety | Atomic decrement: `UPDATE campaign SET spent_krw = spent_krw + $1 WHERE id=$2 AND spent_krw + $1 <= budget_krw RETURNING spent_krw` (same pattern as stock, ADR-003) |
| Overdelivery | Zero allowed; reconcile daily against click log |
| Auto-optimizer | None in MVP (ADR-036); P6 rules-based pacing, P8 model (A3) |

### A1.4 Data model (MVP)

| Table | Key columns |
|---|---|
| `placement` | id, code (`home_hero`, `search_top`…), reserve_krw, is_active |
| `campaign` | id, owner_type (STAFF/SELLER/PARTNER), owner_id, budget_krw, spent_krw, bid_cap_krw, start_at, end_at, status, partner_id nullable |
| `creative` | id, campaign_id, kind (`block`/`html`), version, payload, status (review/published), immutable after publish (ADR-035) |
| `flight` | campaign_id, placement_id, weight, locale set |
| `ad_event` | impression/click/conversion, placement, creative_id, user_hash, kcid, occurred_at (partition monthly, ADR-003) |
| `ad_invoice` / ledger | Settlement journal entries (ADR-032) |

### A1.5 Serving flow

```mermaid
flowchart TD
  R[Client request: placement, locale, consent] --> F[Frequency + consent check]
  F --> C[Candidate campaigns: active, flight matches, budget left]
  C --> S[Score: bid × pCTR, pacing weight]
  S --> W[Winner: first-price, reserve check]
  W --> B[Budget atomic decrement]
  B --> X[Return creative block or sandbox iframe URL + kcid]
  X --> E[Impression event, first-party]
```

Latency budget: p95 ≤100 ms server-side (Assumption) using in-process Caffeine cache of active campaigns refreshed every 30 s (ADR-006).

### A1.6 Creative builder

| Mode | Who | How | Gate |
|---|---|---|---|
| Structured blocks (default) | Staff, sellers | Image + headline + CTA + price block; localised per locale (ADR-029) | Auto-check: text length, image size, contrast (WCAG AA ≥4.5:1, ADR-030) |
| Custom HTML/CSS | Marketing staff, partners | HTML + CSS only; sanitizer allowlist; served in sandboxed iframe (ADR-035) | Staff review queue; no `<script>`; external URLs scanned; 200 KB cap |
| Landing page | Marketing staff | Block-based page (ADR-007 preferred) or sandboxed HTML | Same as above |

Versioning: a creative is immutable after publish; edits create a new version and A/B test can pin versions.

### A1.7 Conversion and A/B tests

| Item | Design |
|---|---|
| Conversion events | Server-side first-party: `view`, `click`, `add_to_cart`, `checkout_start`, `purchase` with `kcid` (click id) |
| A/B | GrowthBook (ADR-028) for landing and banner variants; assignment by hash(anon_id, experiment_key) |
| Sample size | Two-proportion test; min detectable effect 10% relative (Assumption); run ≥7 days |
| Guardrails | Sample ratio mismatch alert (SRM p<0.001), bounce and refund-rate guardrails |
| Sandbox bridge | postMessage allowlist `{impression, click, height}` only (ADR-035); no cookies; conversion via server, not iframe |

### A1.8 Partner campaign example: HireVisa SIM card

| Step | Detail |
|---|---|
| Brief | Partner offers SIM for foreigners (prepaid, passport-registered caveat per brief [S19]); KOVIL shows offer in home hero and campaign landing |
| Creative | Structured block for home hero (ko, en, vi, zh-Hans, th, uz, ru, tl); landing as sandboxed HTML by partner (ADR-035) |
| Targeting | Locale + category interest (phone, travel); no nationality |
| Pricing | Fixed-price CPD on home hero (partner pays rate card); plus CPA per activated line (Assumption) |
| Settlement | CPA via partner ledger; monthly invoice; revenue share in `settlement` (ADR-036) |
| Regulatory | Telecom resale and ARC/passport eligibility claims must match partner's terms; KOVIL does not promise activation (verify with partner's counsel) |
| Measure | Click → landing → partner signup (server postback, PII-free), activation rate, cost per activated line |
| Kill criteria | CPA > 2× budget for 2 weeks, or activation < 30% (Assumption) |

### A1.9 Ad-platform risks

| Risk | Control |
|---|---|
| Partner HTML abuse | ADR-035 layers (sandbox, CSP, review, scanning) |
| Price-misleading ads | Labelled, fee claims checked against fee_policy |
| Ad fatigue | Frequency caps; ad share of visible grid cap (Assumption: ≤25% of search results) |
| Overspend bugs | Atomic budget SQL + daily reconciliation |
| Seller gaming CTR | Bid cap, min quality score (pCTR floor), fraud rules on click bursts |

---

## A2. Marketing Analytics & Attribution

### A2.1 Event taxonomy (first-party)

| Group | Events |
|---|---|
| Acquisition | `session_start` (source, medium, campaign, kcid), `signup_complete` (method), `app_install` (store-reported) |
| Activation | `locale_set`, `onboarding_complete`, `first_browse` |
| Commerce | `product_view`, `search`, `add_to_cart`, `checkout_start`, `payment_confirm`, `order_paid`, `order_confirmed` (구매확정) |
| Retention | `order_repeat`, `review_submit`, `referral_sent`, `referral_converted` |
| Ads | `ad_impression`, `ad_click` (ADR-036), `ad_conversion` |
| Consent | `consent_granted`, `consent_revoked` (audit) |

Rules: PII-free payloads (user id hashed, no email/phone); `traceId` on all server events (ADR-027); schema versioned; events table partitioned by month (ADR-003/008).

### A2.2 Storage and pipeline

| Phase | Design | Trigger |
|---|---|---|
| 1 (MVP) | `events` table (partitioned monthly), materialized views on read replica (funnel, cohort, ad report) | Day 1 |
| 2 | Events → S3 (Parquet) → Athena | events >100M rows (ADR-003, Assumption) |
| 3 | Experiment warehouse via same S3 lake | GrowthBook scale |

Read replica: RDS replica (cost), or MV refresh on primary off-peak until replica needed (Assumption: replica after prod Multi-AZ, ADR-024).

### A2.3 Dashboards (console, DEVELOPER/ADMIN/STAFF)

| Dashboard | Metrics | Audience |
|---|---|---|
| Acquisition | Installs, signups, cost per signup per channel | ADMIN |
| Funnel | Visit → signup → first order → repeat | ADMIN |
| Cohorts | D1/D7/D30 retention by install week and locale | ADMIN |
| Ads | Spend, CTR, CPC, CPA by placement and campaign; pacing | STAFF (own campaigns) |
| Sellers | Active sellers, time to first listing, payout delay | ADMIN |
| Health | Event lag, consent rate, SRM | DEVELOPER |

### A2.4 Vendor and privacy constraints

| Tool | Decision | Reason |
|---|---|---|
| First-party events (own DB) | Primary | In-region (ADR-038) |
| Sentry, Grafana Cloud | Strip PII before send; register as 국외이전 (ADR-038) | Overseas processing |
| Google Analytics 4 | Not in MVP. Later only with consent and register entry | Overseas transfer (PIPA art. 28-8, effective 2026-09-11) |
| Meta/TikTok pixels | Server-side conversions only, consent gated | Cross-border transfer and consent |
| Naver Analytics | Assumption: allowed for public site with consent; review at SEO phase | Domestic vendor, verify |
| Hotjar-type session replay | Not used | PII capture risk |

### A2.5 Attribution

| Item | Rule |
|---|---|
| Default model | Last non-direct click within 7 days (Assumption), with first-touch shown alongside |
| View-through | 7 days (ADR-036 Assumption); reported separately, never mixed into click ROAS |
| Click id | `kcid` on every ad link and affiliate link; stored on `session` and order |
| Referral/partner | Server-side postback: order_id + kcid + partner_id |
| Cross-device | Logged-in user id merges sessions; anonymous merge on sign-up only |
| Incrementality | Geo or holdout test per big campaign (5% holdout, Assumption) before scaling spend |
| Reporting | ROAS on settled orders (post-구매확정), not on order_paid, to match refunds |

### A2.6 Marketing KPIs (quarterly)

| KPI | Target M12 (Assumption) |
|---|---|
| Blended CAC (first purchaser) | ₩8–15k |
| LTV(2y, net) / CAC | ≥3 (brief rule) [S31] |
| D30 retention | ≥8% |
| 90-day repurchase | ≥20% |
| Paid share of acquisition | ≤40% |
| Ad revenue / commission | ≥30% |
| Attribution coverage (orders with kcid or referral) | ≥70% |

---

## A3. AI Features Roadmap

### A3.1 Principles

- Gateway: `ai` module behind `AiProvider` port (ADR-037). Every call logs prompt/response hash only, token usage in `ai_usage`, monthly cap per env.
- PII redaction before any LLM call (phone, email, address, RRN-pattern, card-pattern).
- Residency: personal data stays in-region. Claude via Bedrock is Global cross-region only (brief); off by default; enabling requires 국외이전 disclosure and contract clause (ADR-037, PIPA art. 28-8).
- Ship rules first, model second. Measure against a non-AI baseline.

### A3.2 Feature list and phases

| # | Feature | Phase | Data used | Method (MVP) | Model choice (AWS) | Success metric |
|---|---|---|---|---|---|---|
| 1 | Categorization (product auto-categorize, attributes) | P8 (rules in P5) | Product title/description (seller-entered) | Rules + keyword lists, then embedding kNN against labelled set | Titan Text Embeddings v2 in Seoul (A4, verify) → pgvector | Auto-category accuracy ≥90% on 500-item labelled set (Assumption) |
| 2 | Search (query understanding, typo, multilingual) | P8 (FTS in P5, E12) | Queries, catalog | PG FTS + pg_trgm + synonym tables per locale; then vector rerank | Titan embeddings (in Seoul); OpenSearch at >100k SKUs (ADR-005) | Zero-result rate <5%; search CTR |
| 3 | Recommendations | P8 | Co-view, purchase (pseudonymous) | Co-view and co-purchase tables; "similar" via pgvector | In-region embeddings; no external vendor | CTR on rec rail; add-to-cart rate |
| 4 | Translation (UGC, product text) | P7 | Public text only | Machine translation then human review for P0 locales | Assumption: in-region translation option verify; Claude Global only if flag on and no PII | Edit distance from reviewed; reported errors |
| 5 | Customer support assistant | P8 | Order status, FAQ, ticket text (PII redacted) | RAG over FAQ + policy docs; human handoff | Claude via Bedrock Global (flag, consent, disclosure) or in-region model (verify) | Deflection rate ≥30% (Assumption); CSAT |
| 6 | Fraud and abuse | P5 rules, P8 model | Order, login, payout events | Rules table (ADR-041) → logistic model on own data after ≥10k labelled cases | In-region SageMaker or self-hosted small model (Assumption: cost) | Precision at review queue ≥50% (Assumption) |
| 7 | Marketing optimisation (copy, bid suggestions) | P6 rules, P8 LLM | Aggregated ad_event | Rules pacing first (A1.3); LLM copy drafts with human approval | Claude Global only for public-text drafts (no PII) | Ad CTR lift vs control (holdout) |
| 8 | Seller assistant (listing, translation, pricing hints) | P8 | Seller's own listings, category medians (aggregated) | Templates first; LLM with seller consent | Same as 5 | Time to first listing; listing completeness |
| 9 | Ops assistant (console: anomaly, runbook lookup) | P9 | Metrics, logs (redacted), runbooks | Anomaly rules on CloudWatch; RAG over runbooks | Internal use, Global only with no PII | MTTR reduction (Assumption) |

### A3.3 Phase plan

| Roadmap phase (05, rev.1 aligned) | Features | Exit gate |
|---|---|---|
| P1 (skeleton only, pulled forward) | `ai` port, redaction, usage cap, prompt logging hash | Redaction test suite passes |
| P5 | 6 fraud rules (non-ML, ADR-041); categorization rules (E03) | Rules precision target met |
| P6 | 7 rules-based pacing (E13) | Holdout framework live |
| P7 | 4 translation (9 launch locales) | Edit distance from reviewed |
| P8 (E17) | 1 categorization ML, 2 rerank, 3 recs, 5 support (after disclosure), 7 LLM copy, 8 seller assistant, 6 ML fraud (after ≥10k labelled cases) | Disclosure + contract done; holdout results; residency checklist (ADR-037) |
| P9 | 9 ops assistant | Cost per 1k requests within budget |

### A3.4 AWS Bedrock and model choices

| Option | Residency | Cost profile | Use for | Decision |
|---|---|---|---|---|
| Titan Text Embeddings v2 (Seoul) | In-region (Assumption: Seoul available, A4) | Per token (verify price) | Embeddings: 1, 2, 3 | Default |
| Claude via Bedrock Global cross-region | Not residency (brief) | Standard rate | LLM for 5, 7, 8 with PII redacted | Behind flag, disclosed |
| Claude via Bedrock regional (Seoul) | Assumption: in-region endpoint exists for some models, +10% price (brief) [tech brief] | +10% | Preferred for PII LLM when confirmed | Re-check monthly |
| In-region open model on SageMaker or Fargate CPU | In-region | Idle cost unless scale-to-zero | Fraud model, classification at scale | Later; cost gate |
| No model (rules) | — | Zero | Everything in P1 | Default first |

Rules: model IDs in config, not code (ADR-037 pattern); eval set per feature before switching models; budget alarm at 50/80/100% (ADR-045).

### A3.5 Evaluation

| Feature | Offline eval | Online eval |
|---|---|---|
| Categorization | Labelled set (500), accuracy and per-category recall | Seller override rate |
| Search | nDCG@10 on query set per locale | CTR, zero-result rate |
| Recs | Hit rate @10 on holdout purchases | CTR, add-to-cart (A/B, GrowthBook) |
| Support | Answer grounding check, refusal test | Deflection, CSAT |
| Fraud | Precision/recall on labelled cases | Chargeback and manual-review yield |

### A3.6 Safety and compliance

| Risk | Control |
|---|---|
| Personal data leaves KR | Redaction, in-region default, Global flag off, disclosure register (ADR-038) |
| Hallucinated policy answers | RAG only from approved docs; cite source; refuse otherwise |
| Bias in fraud | Review queue; no nationality feature; fairness review per release |
| Automated decisions on accounts | Fraud output = queue, never auto-ban without human review (ADR-041) |
| Cost runaway | `ai_usage` cap per env; kill switch `ai` (ADR-028) |

---

## Open items and challenges

| ID | Item | Type | Action |
|---|---|---|---|
| G1 | ADR-032 "≤5–6% all-in incl. PG" leaves ~2–3% net if Toss PG ~3–4% (Assumption) | Challenge to ADR-032 | Owner decision: PG negotiation, fee presentation, or ads margin |
| G2 | Unit economics: commission-only LTV ₩4.4k < CAC ₩8–15k | Challenge to ADR-032/036 | Model ads and membership in plan |
| G3 | Seller payout needs L2 eKYC (paid vendor, owner-blocked) and 통신판매업 신고 | Open (owner) | Waitlist-only until unblocked |
| G4 | Targeting by nationality excluded (A1.2) even though wedge is nationality-based | Design decision | Confirm with founder |
| G5 | Naver/Daum/Kakao webmaster and feed details unverified | Open | Verify at SEO phase |
| G6 | Insurance, visa, eSIM revenue shares need licensed partners | Open (legal) | Counsel review |
| G7 | Partner campaigns from ADR-036 are "CPA or fixed" with no cap in ADR; add cap rule | Gap | Add to ADR-036 in next revision |
| G8 | Seasonal dates for 2027 (lunar holidays, Black Friday, Chuseok) need verification each year | Open | Calendar table refresh each Q4 |

Cross-refs: business model and fee narrative in `01-business.md`; roadmap phases in `05-roadmap.md`; SLO and cost in `06-operations.md`; strategy priorities in `08-strategy.md`.
