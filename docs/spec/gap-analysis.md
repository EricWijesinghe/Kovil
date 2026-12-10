# Gap analysis: service plan v2 vs current repo (2026-12-08)

Scope: company service plan v2 (docs/spec/service-plan-v2.md) and design guide v1.3 (docs/design/company/). One GitHub issue per gap, labels phase-mvp, phase-2, phase-3. Machine-readable entries in docs/backlog.yaml (keys GAP-<id>).

Totals: 98 gaps; MVP 76, 2nd phase 12, 3rd phase 10.

## MVP

| ID       | Size     | Gap                                                                                                                              | Issue | Spec / design ref                                                                                                             |
| -------- | -------- | -------------------------------------------------------------------------------------------------------------------------------- | ----- | ----------------------------------------------------------------------------------------------------------------------------- |
| C-MVP-01 | M        | Style survey and first-purchase coupon                                                                                           | #282  | spec-en-1 2.3 B C-12..C-14; design-mvp 5.1 (4 steps, pink progress, Skip on every step), 5.2 strip; design-screens onboarding |
| C-MVP-02 | L        | Google and Apple social sign-up, email-collision notice                                                                          | #283  | spec-en-1 2.3 B C-06, C-10; design-mvp 5.1 login sheet                                                                        |
| C-MVP-03 | S        | Age-14 gate and split consents on sign-up                                                                                        | #284  | spec-en-1 2.3 B C-07, C-08; design-mvp 5.1                                                                                    |
| C-MVP-04 | S        | Language picker covers only part of the 21 locales                                                                               | #285  | spec-en-1 2.3 A C-02; design-mvp 5.1; owner rule English default (ADR-065)                                                    |
| C-MVP-05 | L        | Product translation is read but never written                                                                                    | #286  | spec-en-1 2.11; spec-en-3 2.11; C-23, C-24, C-27; design-mvp 4, 5.4                                                           |
| C-MVP-06 | M        | Size conversion (US/EU/UK/JP) and standard colour list                                                                           | #287  | spec-en-1 2.11; C-25, C-26; design-mvp 4, 5.4, 5.5                                                                            |
| C-MVP-07 | L        | Recommendation home feed is not implemented                                                                                      | #288  | spec-en-1 2.12; C-16, C-17; design-mvp 5.2                                                                                    |
| C-MVP-08 | L        | Community: OOTD, questions, reviews feed with translation and tags                                                               | #289  | spec-en-1 2.14, 2.3 J; C-28, C-61..C-66; design-mvp 5.11                                                                      |
| C-MVP-09 | M        | Points: purchase accrual conflicts with spec, review and OOTD earn rules missing                                                 | #290  | spec-en-1 2.14, 2.1 table; spec-en-2 C-39                                                                                     |
| C-MVP-10 | L        | Translated buyer-seller chat, inquiry and claim chat, 24-hour escalation                                                         | #291  | spec-en-1 2.10; spec-en-3 2.10; C-31..C-34; design-mvp 5.10                                                                   |
| C-MVP-11 | M        | Claim questionnaire: reason set, desired resolution, help request                                                                | #292  | spec-en-1 2.10; spec-en-2 I C-54..C-58; design-mvp 5.9, 5.10                                                                  |
| C-MVP-12 | M        | Sold-out immediate refund, coupon and point restore, sold-out rate                                                               | #293  | spec-en-1 2.13; spec-en-2 I C-50; SC-04 overlaps                                                                              |
| C-MVP-13 | M        | Refund guidance for overseas card and 10-day help escalation                                                                     | #294  | spec-en-1 2.9; spec-en-3 2.10; spec-en-2 I C-51; design-mvp 5.9                                                               |
| C-MVP-14 | S        | Payment methods: overseas-card UX, bank transfer missing, failure translation                                                    | #295  | spec-en-1 2.1 'Two payment methods'; spec-en-2 2.9, G C-41..C-43; design-mvp 5.7                                              |
| C-MVP-15 | S        | Wishlist discount notifications                                                                                                  | #296  | spec-en-2 C-21; design-mvp 5.13                                                                                               |
| C-MVP-16 | M        | Cart: per-seller grouping, free-shipping progress, auto-best coupon                                                              | #297  | spec-en-2 F C-35, C-38; design-mvp 5.6, 5.7                                                                                   |
| C-MVP-17 | M        | Order status: dispatch-deadline notice and invoice-monitoring rules                                                              | #298  | spec-en-1 2.13; spec-en-2 H C-48, C-49, C-53                                                                                  |
| C-MVP-18 | M        | PWA: no manifest, service worker, install prompt or open-in-app banner                                                           | #299  | spec-en-1 2.15; spec-en-2 C-01; design-mvp 5.2, 5.8                                                                           |
| C-MVP-19 | M        | Visual system still blue and aurora-based; tab bar and categories off-spec                                                       | #300  | design-mvp 0, 1, 2, 3; design-screens Shared tokens                                                                           |
| C-MVP-20 | S        | Fashion category taxonomy and photo-circle navigation                                                                            | #301  | design-mvp 2.5, 5.2, 5.3; design-screens Shared component specs                                                               |
| C-MVP-21 | M        | Search: English to Korean term mapping, typo correction, filter set                                                              | #302  | spec-en-1 C-18, C-19; design-mvp 5.3                                                                                          |
| C-MVP-22 | M        | Product detail: missing tabs and guest coupon strip                                                                              | #303  | spec-en-1 C-27, C-28, C-30; design-mvp 5.4                                                                                    |
| C-MVP-23 | S        | Account: order-in-progress withdrawal guard and member-only checks not verified                                                  | #304  | spec-en-2 K C-70, C-74; spec-en-2 F C-36, C-37                                                                                |
| A2-01    | L        | Buyer-seller translated chat backend (no module at all)                                                                          | #308  | spec-en-3 2.10; spec-en-2 Chat and Claims, C-31, S-25; design-mvp 5.10                                                        |
| A2-02    | M        | Translation provider port absent (only product ns jsonb exists)                                                                  | #309  | spec-en-3 2.11 Translation, 2.10 Translation scope; ADR-029; ADR-037                                                          |
| A2-03    | S        | Ask seller goes to public product Q&A, not a chat room                                                                           | #310  | spec-en-3 2.10 General inquiry; spec-en-2 C-31; design-mvp 5.4 bottom bar Ask                                                 |
| A2-04    | M        | Claim chat start and claim questionnaire partly built, no chat link                                                              | #311  | spec-en-3 2.10 Inquiry vs claim; spec-en-2 C-54; design-mvp 5.10 claim flow                                                   |
| A2-05    | M        | 24-business-hour seller reply deadline, admin escalation and admin chat join                                                     | #312  | spec-en-3 2.10 Deadline exceeded; spec-en-2 A-15, S-30, S-31                                                                  |
| A2-06    | M        | Seller chat UI and today's-task counters missing                                                                                 | #313  | spec-en-2 S-17, S-25, Seller Center Chat and claims; design-mvp 5.x Seller Center chat                                        |
| A2-07    | M        | Buyer app shell has no Community or Chat tab                                                                                     | #314  | spec-en-2 Consumer app tab bar; design-mvp tab bar and login sheet; spec-en-1 Guest browsing                                  |
| A2-08    | XL       | Community module (OOTD, questions, reviews feed, comments, likes, saves, reports, blocks) absent                                 | #315  | spec-en-3 2.14 Community; spec-en-2 J C-60..C-66, A-21; design-mvp 5.11                                                       |
| A2-09    | L        | Community and chat screens (feed, post detail, product OOTD tab, write FAB, chat list)                                           | #316  | design-mvp 5.4, 5.10, 5.11; design-screens OOTD grid                                                                          |
| A2-10    | M        | Review points and OOTD or comment points not earned (loyalty earn kinds are purchase, check-in, referral, price-protection only) | #317  | spec-en-3 2.14 Point issuance table; spec-en-2 C-60..C-62                                                                     |
| A2-11    | S        | Point reclaim rules (delete within 30 days, admin hide, return) not implemented for review/OOTD/comment points                   | #318  | spec-en-3 2.14 bullet 3; spec-en-2 A-13; ADR-MRP-1 point 2                                                                    |
| A2-12    | M        | Review gaps: point-rewarded label, usual size, one review per order item, text rules, translation, 3-report auto-hide            | #319  | spec-en-3 2.11, 2.14; spec-en-2 C-60; design-mvp 5.4 Reviews                                                                  |
| A2-13    | M        | Points policy not configurable and min-use rule missing                                                                          | #320  | spec-en-3 2.14 Point issuance; spec-en-2 A-12, C-39, C-68                                                                     |
| A2-14    | M        | Notification categories and inbox kinds lack chat, community and points                                                          | #321  | spec-en-2 C-71, Notification inbox; design-mvp 5.13                                                                           |
| A2-15    | M        | AlimTalk for sellers (new order, chat, claim, shipping deadline, product deletion, approval, commission notice) missing          | #322  | spec-en-2 S-18, S-22, S-14, S-34, A-06; spec-en-1 seller channels                                                             |
| A2-16    | M        | Admin moderation for community and chat content (report queue, hide, delete, sanctions, prohibited-word check)                   | #323  | spec-en-3 2.14 Community bullets; spec-en-2 Community, A-21; design-mvp Review checklist                                      |
| A2-17    | S        | Share button sends title and price only (no product URL, no referral code)                                                       | #324  | spec-en-2 C-30; spec-en-3 PWA                                                                                                 |
| SC-01    | M        | Auto-approval product registration (instant exposure)                                                                            | #330  | spec-en-2 S-13; spec-en-1 risk table                                                                                          |
| SC-02    | M        | Admin 'products registered today' list + delete with reason                                                                      | #331  | spec-en-2 A-05, S-14; design-mvp sec 7                                                                                        |
| SC-03    | M        | Seller 'Today's tasks' home                                                                                                      | #332  | spec-en-2 S-17, 2.7 Today's tasks; design-mvp sec 6                                                                           |
| SC-04    | L        | Sold-out cancellation with instant refund                                                                                        | #333  | spec-en-3 2.13 Sold-out refunds; spec-en-2 S-23                                                                               |
| SC-05    | L        | Sold-out rate, warnings and exposure restriction (seller penalties)                                                              | #334  | spec-en-3 2.13 (5% / 3 warnings / 14 days); spec-en-2 S-31, A-04                                                              |
| SC-06    | M        | Mandatory invoice gate (tracking-API verify, duplicate block)                                                                    | #335  | spec-en-3 2.13 Order status + invoice monitoring; spec-en-2 S-20, S-21                                                        |
| SC-07    | M        | Dispatch deadline, invoice monitoring and collection checks                                                                      | #336  | spec-en-3 2.13 invoice monitoring; spec-en-2 S-05, S-22                                                                       |
| SC-08    | M        | Bulk invoice entry (Excel)                                                                                                       | #337  | spec-en-2 S-20; spec-en-1 seller tasks                                                                                        |
| SC-09    | M        | Stock and price edit on LIVE products, stop sales, period discount                                                               | #338  | spec-en-2 S-15, S-16, 2.7 Products                                                                                            |
| SC-10    | M        | Size conversion (US/EU/UK/JP), inches, standard colour list                                                                      | #339  | spec-en-3 2.11 Size and colour conversion; spec-en-2 S-07, S-08                                                               |
| SC-11    | S        | Cosmetics mandatory fields (full ingredients, expiry, manufacturer)                                                              | #340  | spec-en-2 S-12; spec-en-3 2.11 mandatory cosmetics labels                                                                     |
| SC-12    | M        | Product title and description translation at registration                                                                        | #341  | spec-en-3 2.11 translation table; spec-en-2 S-06, S-09                                                                        |
| SC-13    | L        | Image text translation (OCR + translate + overwrite)                                                                             | #342  | spec-en-3 2.11 detail images; spec-en-2 S-10                                                                                  |
| SC-14    | M        | Store settings and delisting request                                                                                             | #343  | spec-en-2 2.7 Store settings, S-05, S-35                                                                                      |
| SC-15    | L        | Seller staff and permission split (representative / products / orders-CS)                                                        | #344  | spec-en-2 S-04, 2.7 permissions column                                                                                        |
| SC-16    | XL       | Seller-side translated chat and claims                                                                                           | #345  | spec-en-3 2.10; spec-en-2 S-25..S-30                                                                                          |
| SC-17    | M        | Return refund auto-execute after 3 business days                                                                                 | #346  | spec-en-3 2.10 refund deadline; spec-en-1 risk table                                                                          |
| SC-18    | M        | Seller settlement detail, sales graph and statement                                                                              | #347  | spec-en-2 S-32, S-33; design-mvp sec 6 Sales and settlement                                                                   |
| SC-19    | M        | Seller notifications (AlimTalk) for operational events                                                                           | #348  | spec-en-2 2.7 notifications, S-18, S-22, S-34                                                                                 |
| SC-20    | S        | Commission change notices and seller notices feed                                                                                | #349  | spec-en-2 S-34, 2.7 Notices; design-mvp sec 7 Commission                                                                      |
| SC-21    | L        | Seller Center PC-responsive layout                                                                                               | #350  | spec-en-1 seller PC web; design-mvp sec 6                                                                                     |
| ADM-01   | M (3-4d) | Commission rates per category with effective date and history                                                                    | #356  | spec-en-2 2.9, A-08, A-10; spec-en-1 1.5                                                                                      |
| ADM-02   | M (2-3d) | Payment-fee page per payment method (overseas card, Korean card, bank transfer)                                                  | #357  | spec-en-2 A-09, 2.9 Payment Fees                                                                                              |
| ADM-03   | L (1 wk) | Four admin roles (General Manager, Product Inspection, CS, Finance) with per-role permissions and admin-add flow                 | #358  | spec-en-2 2.5, A-01; spec-en-1 p.2 table                                                                                      |
| ADM-04   | S (1-2d) | Finance 2FA enforced and PC-only                                                                                                 | #359  | spec-en-1 p.2 (Finance PC only, 2FA); spec-en-2 2.8, A-01                                                                     |
| ADM-05   | M (2-3d) | Products registered today list and delete-live with reason                                                                       | #360  | spec-en-2 A-05, A-06, S-14; design-mvp 7                                                                                      |
| ADM-06   | M (3d)   | Seller quality view and listing/seller actions                                                                                   | #361  | spec-en-2 A-03, A-04, A-02                                                                                                    |
| ADM-07   | M (2-3d) | Order and tracking anomaly monitor (4 categories, 48h rule)                                                                      | #362  | spec-en-3 2.13 table; spec-en-2 A-14                                                                                          |
| ADM-08   | L (1 wk) | Chat and claims CS queue: 24-business-hour overdue, join chat, help-request claims, discretionary refund                         | #363  | spec-en-3 2.10, 2.16; spec-en-2 C-34, C-58, A-15, A-16                                                                        |
| ADM-09   | M (3d)   | Finance: order search, overseas-card refund lookup, weekly settlement statement                                                  | #364  | spec-en-2 A-17, A-18, A-19; spec-en-1 p.2 Finance                                                                             |
| ADM-10   | S (1-2d) | Admin dashboard counters and graphs                                                                                              | #365  | design-mvp 7 Dashboard; spec-en-2 2.5 daily flow                                                                              |
| ADM-11   | S-M (2d) | Coupons: admin issue, stop with reason, >70% review list, stacking rule setting                                                  | #366  | spec-en-3 2.16, A2-06, A2-07; design-p2 5                                                                                     |
| ADM-12   | M (3d)   | Points policy admin: per-activity payout, daily limit, validity, manual grant and reclaim, totals                                | #367  | spec-en-3 2.14; spec-en-2 A-12, A-13                                                                                          |
| ADM-13   | M (3d)   | Community reports and sanctions, member search with PII reveal log, notices, seed posts                                          | #368  | spec-en-2 A-20, A-21, A-22, A-23                                                                                              |
| ADM-23   | S (1d)   | Dangerous-action reason modal and red confirmation pattern (console-wide)                                                        | #378  | design-mvp 7; spec-en-2 2.8 audit                                                                                             |
| ADM-24   | S-M (2d) | Admin console brand, palette and language defaults (design conflict fix)                                                         | #379  | design-screens palette; design-mvp 7; owner rule English default                                                              |

## 2nd phase

| ID       | Size     | Gap                                                                                               | Issue | Spec / design ref                                                  |
| -------- | -------- | ------------------------------------------------------------------------------------------------- | ----- | ------------------------------------------------------------------ |
| C-2ND-01 | M        | Checkout 7-method list, store page, recommendation reason, Not interested                         | #305  | design-p2 1.5, 2.1, 2.4, 2.6                                       |
| C-2ND-02 | S        | Seller coupon sheet and virtual-account instructions UI                                           | #306  | design-p2 1.2, 1.3, 1.4                                            |
| A2-18    | M        | Seller mobile app chat and claim handling                                                         | #325  | spec-en-1 seller app row; spec-en-4 Step 6 seller operations       |
| A2-19    | S        | Chat translation for new display languages                                                        | #326  | spec-en-4 language expansion; ADR-029                              |
| SC-22    | L        | Seller coupons (create, distribute, stop, performance)                                            | #351  | spec-en-3 3.5.3, S2-08..S2-12; design-p2 seller coupon sheet       |
| SC-23    | XL       | Solution integration and seller Open API (ERP channel)                                            | #352  | spec-en-3 3.3 S2-01..S2-07; spec-en-4 Phase 2 solution channel     |
| SC-24    | L        | Seller mobile features (2FA login, push, barcode invoice, per-option sold-out, quick register)    | #353  | spec-en-3 3.3 S2-13..S2-20; spec-en-4 seller app                   |
| ADM-14   | L (1 wk) | Virtual account admin: deposit status, overpayment, refund-account errors, payment-method toggles | #369  | spec-en-3 2.9-2.10 Phase 2 flows, A2-01..A2-05; design-p2 5        |
| ADM-15   | S (1d)   | Seller coupon review and duplicate-coupon rule toggle                                             | #370  | spec-en-3 A2-06, A2-07; design-p2 5                                |
| ADM-16   | M (3d)   | Solution integration status and error escalation                                                  | #371  | spec-en-3 A2-08, A2-09; design-p2 5                                |
| ADM-17   | L (1 wk) | Recommendation weights, diversity settings and A/B experiment console                             | #372  | spec-en-3 2.12, A2-10..A2-12; spec-en-4 4.4 Recommendation metrics |
| ADM-18   | M (2-3d) | Language expansion dashboard (signup share by nationality)                                        | #373  | spec-en-4 3.5.7; spec-en-3 A2-13, A2-14; design-p2 5               |

## 3rd phase

| ID       | Size       | Gap                                                                                                                    | Issue | Spec / design ref                                                         |
| -------- | ---------- | ---------------------------------------------------------------------------------------------------------------------- | ----- | ------------------------------------------------------------------------- |
| C-3RD-01 | L          | Live shopping, replays, feed ads with Ad label, share rewards UI                                                       | #307  | design-p3 1.2, 1.4, 2.2, 2.3, 2.4                                         |
| A2-20    | M          | Share rewards: referral exists but spec rules differ and UI parts missing                                              | #327  | spec-en-4 4.5.2, A3-06..A3-08, C3-01..C3-08; design-p3 2.4, Invite screen |
| A2-21    | XL         | Live shopping: nothing built (no module, no stream, no captions, no live chat, no admin approval)                      | #328  | spec-en-4 4.1-4.5.3, steps 9; design-p3 2.1-2.3, 3, 6                     |
| A2-22    | S          | CPC ads inside feed for community-adjacent surfaces (Ad label, Why this ad)                                            | #329  | spec-en-4 4.2 Ads; design-p3 1.2                                          |
| SC-25    | M          | Seller ad balance, top-up, tax invoice, bid guardrails                                                                 | #354  | spec-en-4 S3-01..S3-04; design-p3 ad balance                              |
| SC-26    | XL         | Seller live shopping application and scheduling                                                                        | #355  | spec-en-4 3.x live shopping; design-p3 live                               |
| ADM-19   | M-L (1 wk) | Ads admin: min bid per category, feed cap 1-in-10, search slots, suspension with reason, revenue, invalid-click filter | #374  | spec-en-4 4.3-4.5.1 A3-01..A3-05; design-p3 5                             |
| ADM-20   | M-L (1 wk) | Shared reward admin: settings, suspicious list, automatic hold and clawback with warning                               | #375  | spec-en-4 4.5.2, A3-06..A3-08; design-p3 5                                |
| ADM-21   | L (2 wk)   | Live shopping admin: approvals, prohibited-word alert, force end, live commission                                      | #376  | spec-en-4 4.5.3, A3-09..A3-12; design-p3 5                                |
| ADM-22   | S (1d)     | Prediction model metrics on admin (CTR, purchase conversion, ROAS)                                                     | #377  | spec-en-4 4.4 Admin Recommendation row; design-p3 5 Referrals             |

## Known gaps without a definition

No issue yet: the spec does not define the figure, so no implementation is invented.

| ID | Size | Gap | Issue | Spec / design ref |
|---|---|---|---|---|
| A-DASH-01 | S | Admin dashboard help-request card sub-line "판매자 거절 이의 N" (seller rejection objections): no appeal or objection data model exists in the schema | none (needs product decision) | design-screens a-dash (prototype a-dash KPI "도움 요청 클레임") |
| A-ORD-01 | M | Card brand and last 4 on order payment | resolved: V10366 stores Toss issuerCode-derived brand and last 4 at approval (no full or masked number); old rows show "—" | design-screens a-order-search drawer (결제 카드사 •• 1234); spec-en-2 A-17 |
| A-ORD-02 | S | Admin re-send of cancel certificate from order drawer | resolved: existing POST /v1/admin/refunds/{paymentId}/resend-certificate (audited, finance refund read) is wired to the drawer button | design-screens a-order-search (취소 확인서 재발송) |
| A-ORD-03 | S | Order search list: product title and payment method columns; list DTO carries buyer id and seller count only, no member name | none (needs product decision on list fields) | design-screens a-order-search table; spec-en-2 A-17 |
| A-ORD-04 | S | Invoice monitor: seller display name and carrier code per row; anomaly DTO carries seller id and tracking number only | none | design-screens a-invoice table |
| A-ORD-05 | S | openapi.yaml has no admin order detail or anomaly endpoints; AdminOrderDetail and TrackingAnomalyItem shapes are hand-typed in apps/console/src/api/types.ts | none (contract doc debt) | packages/api/openapi.yaml |
| ID        | Size | Gap                                                                                                                                                   | Issue                         | Spec / design ref                                               |
| --------- | ---- | ----------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------- | --------------------------------------------------------------- |
| A-DASH-01 | S    | Admin dashboard help-request card sub-line "판매자 거절 이의 N" (seller rejection objections): no appeal or objection data model exists in the schema | none (needs product decision) | design-screens a-dash (prototype a-dash KPI "도움 요청 클레임") |

| A-COM-01 | S | Moderation list shows post date only: per-report reasons, report date, reporter country and reclaimable points are not exposed (points need a loyalty read API) | none | spec-en-3 2.14 bullet 3; design-screens a-community |
| A-COM-02 | S | RESOLVED: Admin delete reclaims OOTD points only inside the points window (reclaim_window_days, default 30); admin hide reclaims without the window. Tests: LoyaltyListenersPostRemovedTest, ActivityPointsTest. | none (needs product decision) | spec-en-3 2.14 bullet 3; spec-en-2 A-13 |
| A-SEED-01 | M | RESOLVED: KOVIL operator account seeded by V10359 (SUSPENDED, no identity, no role); config requirement removed. | none (owner to create the account) | spec-en-2 A-21 |
| A-SEED-02 | S | RESOLVED: Seed form uploads a COMMUNITY photo (purpose already in V10336); OOTD publish needs a moderator-approved photo. | none (needs upload on seed form or product decision) | spec-en-2 A-21 |
| A-SEED-03 | S | Pinned operator posts are stored but the consumer feed does not order them first | none | spec-en-2 A-21 |
| A-NOT-01 | M | RESOLVED: Consumer notice list and detail (GET /v1/notices, /v1/notices/{id}) and customer app screens. Still OPEN: AlimTalk fan-out to recipients is not built (SOLAPI channel stays dormant until configured); seller notice inbox not built (SELLER rows exist, no seller read endpoint or screen). | none (A2-14, A2-15 cover delivery) | spec-en-2 A-23; design-screens a-notices |
| A-NOT-02 | S | Notice translations are previewed, not stored: apps cannot read a per-locale notice yet | none | spec-en-2 A-23 |
| A-RECO-01 | S | Same-seller spacing and popularity cap are not stored in reco settings (shown as a dash) | none (needs product values) | spec-en-3 2.12; design-screens a-reco |
| A-RECO-02 | S | Reco preview CTR (7 days) not measured: no feed impression or click events | none (ADM-22 covers metrics) | spec-en-4 4.4 |

Resolved in PR #789: A-PAYFEE-01 (PG 계약 요율 column). The Toss contract rate is a non-secret setting `fees.pg.tossContractRateBp` (basis points as digits, empty = not set), written through `PUT /v1/admin/fee-policies/pg-contract-rate` (FEE_POLICY_MANAGE + step-up; audited by the settings writer). The 결제수수료 table shows it on every payment-method row, or "-" when not set. Open: the prototype shows a rate per payment method; one Toss rate cannot fill three rows without a per-method key.

## Conflicts and resolutions

Each conflict is resolved in docs/00-decisions.md (ADR-064 to ADR-086; ADR-055 to ADR-061 already cover commission, admin roles, seller 2FA, shipping fees, chat ownership, solution channel, ads).

| Conflict | Resolution |
|---|---|
| Blue palette, aurora, glass on white (ADR-030 rev.2/4/5) | ADR-064 rev.6: pink/black/white, glass on chrome only |
| ko canonical and ko launch order (ADR-029) | ADR-065: English default, 20-language switcher |
| Social login deferred to E24 (ADR-009) | ADR-066: Google and Apple in MVP; Kakao, Naver stay E24 |
| Toss-only methods, VA and easy pay in MVP (ADR-031) | ADR-067: MVP card, Korean card, bank transfer; VA and simple pay phase 2 |
| Purchase-proportional points vs spec | ADR-068: accrual off behind flag; review, OOTD, comment earn; 1,000P min; 50% cap owner gate |
| Chat and community phase placement | ADR-069: MVP per spec |
| Translation, PII and residency (ADR-029, ADR-037, ADR-038) | ADR-070: masking, placeholders, in-region or consent path, owner gate on vendor |
| review.autoApprove unread | ADR-071 |
| Seller center placement (ADR-005) | ADR-072: PC-first shell in existing app |
| Seller staff flat role (ADR-018) | ADR-073 |
| Admin roles, payout threshold (ADR-012) | ADR-056, ADR-074 |
| promo.stack_limit dead setting | ADR-075 |
| Sold-out penalty without ADR | ADR-076 (owner sign-off) |
| Settlement hold and 24h chat deadline missing from ADR-032 | ADR-077 |
| Referral cap and window (ADR-016/ReferralRules) | ADR-078 |
| Notification routing vs ADR-034 | ADR-079 |
| Tab bar and cart placement | ADR-080 |
| Emoji, line icons | ADR-081 |
| Coville brand typo, Kovil Admin label | ADR-082 |
| Red for danger, LIVE red | ADR-083 |
| Shadows vs glass, photo radius | ADR-084, ADR-085 |
| Calendar hours vs business hours (SupportSla) | ADR-086 |
| Commission 3% vs 10% default, PG fee | ADR-055 |
| Seller and admin 2FA, Finance PC-only, mfa flag | ADR-056, ADR-057 |
| Shipping fees, return fault | ADR-058 |
| Solution channel and ads | ADR-060, ADR-061 |

## Admin console (prototype v1.3, a-* screens)

Not defined in the prototype or in docs/spec; left open, not invented.

| ID | Gap | Prototype ref |
|---|---|---|
| A-MEMBERS-01 | Member country is not stored (users.locale is a UI language, not a country); needs a product definition (shipping address country, or phone country code) | a-members 국가 column |
| A-PAYFEE-01 | PG contract rate per payment method is not stored; the contract rate (Toss, unverified per ADR-032) is owner-gated | a-payfee PG 계약 요율 column |
