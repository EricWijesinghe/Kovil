# Gap analysis: service plan v2 vs repository (2026-12-08)

Source: `docs/spec/service-plan-v2.md` (English translation). Evidence: repo state at origin/main 0cf9aba. Each row is one GitHub issue labelled `spec-v2-gap` plus `phase-mvp`, `phase-2` or `phase-3`.

Counts: MVP 56 issues, 2nd 10, 3rd 7 (73 total). Backlog entries: `docs/backlog.yaml` keys `V2-<key>`.

Merged gaps: where one feature appeared in two or more review areas, one issue covers all of them. "Source IDs" lists the original area IDs (area1 consumer, area2 chat, community and points, area3 seller, area4 admin). Duplicates merged: area1-04/area3-03; area1-05/06/area3-04; area1-19/area3-05; area1-08/area2-04; area1-07/area2-01; area1-15/area2-06; area1-16/area2-08/10; area2-09/area4-10; area1-10/area2-05/area4-15; area1-24/area3-22; area1-28/area2-22/area3-27/area4-26; area1-20/area3-02/area4-03/area4-04; area2-03/area4-12; area2-12/area2-14/area4-09; area2-19/area3-24; area3-23/area4-22; area4-23 into 2-05; area1-26/area2-20; area1-27/area2-21/area4-25; area3-26/area4-24 into 3-04 and 3-05.

Conflicts and decisions: ADR-046 to ADR-061 in `docs/00-decisions.md`.

| Conflict | ADR |
|---|---|
| Phase numbering, telecom scope, coupon phasing | 046 |
| Seller surface (PC web, one app, seller mobile) | 047 |
| Social login vs ADR-009 | 048 |
| Purchase-proportional points, 50% cap | 049 |
| Referral economics | 050 |
| Payment methods, PayPal, PG | 051 |
| Overseas translation vendors, residency, live | 052 |
| Language default and scope | 053 |
| Auto-approval, product translation, cosmetics | 054 |
| Commission 3% vs seed 4%, PG fee per method | 055 |
| Admin roles, finance 2FA, critical flags, four-eyes | 056 |
| Seller 2FA, settlement account timing | 057 |
| Shipping fee, return shipping by fault | 058 |
| Chat ownership, 24 business-hour deadline | 059 |
| Seller Open API, inbound webhooks | 060 |
| Ads pre-review, netting | 061 |

## Gaps by phase

| Key | Issue | Phase | Size | Gap | Spec ref | Source IDs |
|---|---|---|---|---|---|---|
| M-01 | #207 | mvp | M | No OIDC login. Add OIDC client issuing existing ES256 token pair; account linking; C-10 notice. ADR-048. | spec 2.3 C-06, 2.6 | area1-01 |
| M-02 | #208 | mvp | M | No style/category/budget fields or survey; no auto-issued coupon. Skip-and-resume card; idempotent coupon grant. | spec 2.1, 2.3 C-12..C-14, 2.6 | area1-02 |
| M-03 | #209 | mvp | L | Only product_related exists. Need GET /v1/feed/home (cursor), weights 0.4/0.2/0.2/0.2, 1-in-5 exploration, seller caps, 7-day new boost, top-5% popularity cap, guest path, admin weights. | spec 2.1, 2.12, 2.3 C-16/C-17 | area1-03 |
| M-04 | #210 | mvp | L | Reads products.translations but no writer; ai has no TRANSLATE. Need translation table per product x locale, seller edit, image hash cache. ADR-053, ADR-052. | spec 2.11, 2.3 C-23 | area1-04, area3-03 |
| M-05 | #211 | mvp | L | No conversion tables, no colour master, free-text colour, no mandatory measurements (cm and inch), no reference-only label. | spec 2.11, 2.3 C-25/C-26, 2.16 | area1-05, area1-06, area3-04 |
| M-06 | #212 | mvp | M | No cosmetics attributes or submit gate. ADR-054 includes cosmetics in MVP. | spec overview, 2.11, S-12, C-27 | area1-19, area3-05 |
| M-07 | #213 | mvp | L | No chat module; support is KOVIL-staff only. New module chat with translated message store. ADR-059. | spec 2.10, 2.6, 2.3 C-31..C-34 | area1-07, area2-01 |
| M-08 | #214 | mvp | L | No TranslationPort or PII masker. In-region adapter only (ADR-052); owner-gated vendor approval (ADR-045). | spec 2.10, 2.14, 2.16 | area2-02 |
| M-09 | #215 | mvp | M | SupportSla is clock-hour. Need KST business-hour calculator with holidays, chat overdue job, admin queue. ADR-059. | spec 2.10, S-22, S-30, 2.16 | area2-03, area4-12 |
| M-10 | #216 | mvp | M | returns exists without chat link or help state. Photo rule for defect/misshipment; return shipping by fault (ADR-058). | spec 2.10, 2.3 C-54..C-59 | area1-08, area2-04 |
| M-11 | #217 | mvp | M | Refund tables exist; auto-refund timer, guidance card, certificate PDF, finance PG-record check unverified or missing. | spec 2.9, 2.10, 2.3 C-51/C-59, 2.16 | area1-10, area2-05, area4-15 |
| M-12 | #218 | mvp | S | CARD exists in methods.ts. Need ordering, PG code map to i18n keys. | spec 2.9, 2.3 C-41/C-43, 2.16 | area1-09 |
| M-13 | #219 | mvp | S | Not in PAY_SELECTIONS. Add ACCOUNT_TRANSFER mapping and allow-list. ADR-051. | spec 2.9, 2.3 C-42 | area1-11 |
| M-14 | #220 | mvp | M | Global shippingFee(subtotal) in cart/math.ts. Need seller-level policy and split. ADR-058. | spec 2.3 C-35, 2.9 | area1-12 |
| M-15 | #221 | mvp | S | PromoService enforces one seller and one platform coupon; no best-combo selector. | spec 2.3 C-38, 2.12 | area1-13 |
| M-16 | #222 | mvp | S | juso KR only. Add English query path behind port (verify endpoint). | spec 2.3 C-36, 2.6 | area1-14 |
| M-17 | #223 | mvp | L | No community module; tabs are Home, Browse, Cart, Profile. ADR-047 (tab bar per spec C10). | spec 2.14, 2.6, 2.3 C-61..C-66 | area1-15, area2-06 |
| M-18 | #224 | mvp | L | Reuse review engagement and trust report pipeline. Need block list, prohibited-word filter. | spec 2.14, C-62/63/65/66 | area2-07 |
| M-19 | #225 | mvp | M | No review/OOTD/comment earn kinds. Add earn kinds, events, daily cap, rewardLabel flag. | spec 2.14 table, C-60..C-62 | area1-16, area2-08, area2-10 |
| M-20 | #226 | mvp | S | reverseEarned exists; add triggers for activity sourceKeys and admin reclaim endpoint with audit. | spec 2.14 bullet 3, A-13 | area2-09, area4-10 |
| M-21 | #227 | mvp | M | Balance/history exist. Add min spend, expiring figure, points_policy table, admin endpoints; 50% cap is C4, owner decision (ADR-049). | spec 2.14, A-12, C-68 | area2-12, area2-14, area4-09 |
| M-22 | #228 | mvp | S | OrderPointsService.earnForOrder and CheckinService built. Feature-flag off, keep ledger. ADR-049. | spec 2.14 last paragraph, C-39 | area2-13 |
| M-23 | #229 | mvp | L | No manifest or service worker in apps/customer. Per-product OG needs apps/web SSR. | spec 2.15, 2.1, C-01 | area1-17 |
| M-24 | #230 | mvp | S | 7 loaders only; 14 fall back to en. ADR-053 (English default). | spec owner rule, 2.2, 2.3 C-02, 3.5.7 | area1-18 |
| M-25 | #231 | mvp | M | Pre-moderation PENDING_REVIEW to admin approve. ADR-054. | spec 1, 2.2, S-13, 2.11 | area3-01 |
| M-26 | #232 | mvp | M | No day filter, no reason enum (6 reasons), no takedown of ACTIVE products or seller notice. | spec 2.11 Registration 2-4, A-05, A-06, S-14 | area1-20, area3-02, area4-03, area4-04 |
| M-27 | #233 | mvp | S | Verify trust module accepts PRODUCT reports end to end. | spec A-07 | area4-05 |
| M-28 | #234 | mvp | S | Variant.stock and StockLedger exist. Add bulk PATCH and PAUSED toggle. | spec S-15, seller products | area3-06 |
| M-29 | #235 | mvp | M | No seller discount; compareAt not auto-set. | spec S-16, 1.1 | area3-07 |
| M-30 | #236 | mvp | S | brand, fit, origin exist. Add fields to attribute schema. | spec S-11, 2.12 | area3-08 |
| M-31 | #237 | mvp | M | SellerAnalytics is a sales graph. Need aggregate /v1/seller/todos, first screen. | spec S-17, 2.7 | area3-09 |
| M-32 | #238 | mvp | M | No deadline field or calendar. Add shipBy on order group with business-day util. | spec 2.13, S-05, S-22 | area3-10 |
| M-33 | #239 | mvp | M | markShipped requires carrier and number but no lookup, no uniqueness, no bulk, no monitor. | spec 2.13, S-20, S-21, A-14 | area3-11, area4-11 |
| M-34 | #240 | mvp | M | Buyer cancel exists in PAID only. Add seller cancel endpoints, sold-out rate and warning. | spec 2.13 sold-out, S-23, S-24 | area3-12, area3-13 |
| M-35 | #241 | mvp | M | No seller warning ledger or exposure flag. Trust module is for users and products only. | spec 2.13 (5), S-31, A-04 | area3-14, area4-17 |
| M-36 | #242 | mvp | L | Support has no translation and no saved replies. Depends on M-07, M-08. | spec S-25..S-30, 2.10 | area3-15 |
| M-37 | #243 | mvp | M | FeeCalculator exists. Add per-order breakdown, fee_bp snapshot, statement PDF. ADR-055. | spec S-33, S-34, 1.5 | area3-16, area4-16 |
| M-38 | #244 | mvp | L | Only seller:profile and kyc permissions. Add seller_member table and permission strings. ADR-047. | spec S-04, seller roles | area3-17 |
| M-39 | #245 | mvp | M | Read-only seller profile. Add PUT store settings and delist request. | spec S-05, S-35 | area3-18 |
| M-40 | #246 | mvp | S | SellerApplication exists. Add missing fields and notice. ADR-057. | spec S-01..S-03 | area3-19 |
| M-41 | #247 | mvp | L | No PC layout. ADR-047 chooses existing app on web with desktop layout. | spec 1 table, 2.7 | area3-20 |
| M-42 | #248 | mvp | S | SellerKpis daily only. Add groupBy and CSV. | spec S-32 | area3-21 |
| M-43 | #249 | mvp | S | Public Q&A exists, no private thread. Depends on M-07, M-23 for community link. | spec C-31, C-20, 2.10 | area2-18 |
| M-44 | #250 | mvp | S | Needs community module (M-17). | spec 2.14, A-21, 2.16 | area2-17 |
| M-45 | #251 | mvp | S | InboxKind has ORDER, QNA_ANSWER, DEAL, FOLLOWED_SHOP only. | spec C-71, notification inbox | area2-15 |
| M-46 | #252 | mvp | S | TemplateKey has 7 keys. Kakao template approval is owner-gated (ADR-045). | spec S-14, S-18, S-22, S-30 | area2-16 |
| M-47 | #253 | mvp | M | ADMIN/STAFF/DEVELOPER only. ADR-056. | spec 2.5, A-01 | area4-01 |
| M-48 | #254 | mvp | S | StepUpService.sendOtp weakens 2FA. ADR-056. | spec 1 table (Finance), A-01 | area4-02 |
| M-49 | #255 | mvp | S | Targets unverified; funding=SELLER already exposed. ADR-046. | spec A-11 | area4-08 |
| M-50 | #256 | mvp | M | fee_policy append-only but no write path; seed 4% not 3%; single pg pass-through. ADR-055. | spec 1.5, A-08, A-09, S-34 | area4-06, area4-07 |
| M-51 | #257 | mvp | S | Confirm and extend Orders.tsx filters. | spec A-17 | area4-14 |
| M-52 | #258 | mvp | M | No path. ADR-056 notes four-eyes conflict with solo owner (ADR-019). | spec A-16, 2.10 | area4-13 |
| M-53 | #259 | mvp | S | Verify SellerDtos and Sellers.tsx show contact block. | spec A-02, A-03 | area4-18 |
| M-54 | #260 | mvp | S | support:pii:reveal exists; weights not in SettingCatalog. | spec A-20..A-24 | area4-19 |
| M-55 | #261 | mvp | S | Verify analytics; add widget. | spec section 0, 5 | area4-20 |
| M-56 | #262 | mvp | S | ReviewRequest has height, weight, media. Add usualSize and rule for points path only. | spec 2.14 table, C-60 | area2-11 |
| 2-01 | #263 | 2nd | S | EASY_PAY exists; fee and memory missing. | spec 3.1, 3.3 C2-01..C2-06 | area1-22 |
| 2-02 | #264 | 2nd | M | VBANK path exists; reminders, reconcile, verification missing. ADR-051. | spec 3.2, 3.3 C2-07..C2-14, 3.6 | area1-21, area4-21 |
| 2-03 | #265 | 2nd | M | Not in any ADR. Needs PG contract (owner-gated) and ADR-051 amendment. | spec 3.1, C2-02 | area1-23 |
| 2-04 | #266 | 2nd | M | promo has seller funding; no seller routes or distribution. Follow in likes module. | spec 3.1, 3.2, 3.3 C2-15..C2-19, S2-08..S2-12 | area1-24, area3-22 |
| 2-05 | #267 | 2nd | L | Depends on M-03. Metrics view in console. | spec 3.5.5, 3.3 C2-20..C2-22, 5 Step 7 | area1-25, area4-23 |
| 2-06 | #268 | 2nd | S | Locale plumbing in place (ADR-053). Add aggregate and chat/UGC translation per language. | spec 3.5.7, A2-13, A2-14 | area1-26, area2-20 |
| 2-07 | #269 | 2nd | M | Seller area in Expo app; no chat screens yet (needs M-07). ADR-047. | spec 3.3 S2-14..S2-20, S-17 | area3-24, area2-19 |
| 2-08 | #270 | 2nd | S | No MFA for seller. ADR-057. | spec 3.3 S2-13, 3.5.6 | area3-25 |
| 2-09 | #271 | 2nd | L | Nothing built. Needs ADR-060 and owner gate for partner contracts. | spec 3.5.4, S2-01..S2-07 | area3-23, area4-22 |
| 2-10 | #272 | 2nd | M | Part of 2-02 when built. Separate panel in console. | spec 3.4, 4 | area4-21 |
| 3-01 | #273 | 3rd | M | Referral exists with different economics. ADR-050; keep existing code behind flag. | spec 4.5.2, 4.3 C3-01..C3-08, A3-06..A3-08 | area1-27, area2-21, area4-25 |
| 3-02 | #274 | 3rd | L | Nothing built. Owner-gated vendor selection; residency ADR-052. | spec 4.5.3, 4.3 C3-09..C3-15, S3-08..S3-14 | area1-28, area2-22, area2-23, area3-27, area4-26 |
| 3-03 | #275 | 3rd | S | Depends on M-03. ADR-061. | spec 4.5.1, 4.3 C3-16..C3-18 | area1-29 |
| 3-04 | #276 | 3rd | M | ads module exists; ad:review permission conflicts with spec. ADR-061. | spec 4.5.1, A3 Step 8 | area4-24 |
| 3-05 | #277 | 3rd | L | No ad balance ledger. ADR-061 netting rule. | spec 4.3 S3-01..S3-07, 4.5.1 | area3-26 |
| 3-06 | #278 | 3rd | M | Depends on 3-05 and 3-02. | spec 4.3 S3-14 | area3-28 |
| 3-07 | #279 | 3rd | L | Depends on 2-05 and analytics events; Bedrock embeddings only in Seoul (ADR-052). | spec 4.5.4 | area1-30 |

Issue bodies carry the same text. Labels: spec-v2-gap plus phase-mvp, phase-2 or phase-3.
