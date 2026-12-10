# User story map: prototype MVP stories to code and issues (2026-12-08)

Source: English translation of the prototype `user-stories.csv` (133 stories: C-01..C-74 consumer, S-01..S-35 seller, A-01..A-24 admin). Screen ids are prototype screen ids (`c-*`, `s-*`, `a-*`).

Status: **Missing** = no code path found by grep; **Partial** = screen or module exists but the story is not complete; **Done** = none in this set (closed issues are cited where the feature exists, e.g. #87 purchase confirm).

Code evidence: `apps/customer/app/(shop)`, `apps/customer/app/(seller)`, `apps/customer/src/*`, `apps/console/src/screens/*`, `backend/kovil-app/src/main/java/com/kovil/<module>`. Backend modules absent entirely: `community`, `chat` (translated chat), translation provider port.

Issue numbers: existing open issues are reused. New issues created for gaps with no match: #381 to #389.

Slice keys match the build slices in this document's header table (section "Build slices").

## Consumer app (C-01..C-74)

| ID | Story | Prototype screens | Code today | Status | Issues | Slice |
|---|---|---|---|---|---|---|
| C-01 | View product via share link without install | c-pwa-product, c-pwa-a2hs | No manifest, no SW (0 hits) | Missing | #299, #324 | c1-pwa-share-notifications |
| C-02 | Device language auto, changeable | c-lang-first, c-lang-sheet, c-settings | i18n exists, picker covers part of 21 locales | Partial | #285, #379 | i18n-english-default-locales |
| C-03 | Guest browsing | c-pwa-product, c-home-guest, c-community-guest, c-post-guest, c-my-guest | Tabs exist; community absent | Partial | #314, #223 | c1-onboarding |
| C-04 | Guest action → login → return to same screen | c-login-sheet, c-home-back | No resume-intent logic | Missing | #381 | c1-onboarding |
| C-05 | Guest cart merged on login | c-home-back, c-cart, c-cart-guest | Only `cart/math.ts` mentions merge | Missing | #381 | c1-onboarding |
| C-06 | Google, Apple or email signup | c-login-sheet, c-email-signup, c-login-email | Email sign-up in `(auth)/sign-up.tsx`; no social (ADR-064) | Partial | #283 | c1-onboarding |
| C-07 | Terms required/optional split, translated + original | c-terms, c-terms-doc | Not verified | Missing | #284 | c1-onboarding |
| C-08 | Block signup under 14 | c-age-block | No age gate found | Missing | #284 | c1-onboarding |
| C-09 | Email verification | c-email-signup, c-email-inbox | OTP ports exist (F01-02); no verification notice screen | Partial | #382 | c1-onboarding |
| C-10 | Email already registered another way | c-email-exists | No collision notice | Missing | #283 | c1-onboarding |
| C-11 | Password reset | c-login-email, c-forgot | No reset code (0 hits) | Missing | #382 | c1-onboarding |
| C-12 | Style survey (4 steps) | c-quiz-1..4 | No survey code (0 hits) | Missing | #282 | c1-onboarding |
| C-13 | Survey completion coupon | c-quiz-done | None | Missing | #282 | c1-onboarding |
| C-14 | Survey skipped → survey card on Home and My | c-home-skip, c-home, c-my | None | Missing | #282 | c1-onboarding |
| C-15 | Notification permission after first order | c-order-done, c-push-permission, c-pwa-a2hs | Expo push exists (F11-04); no permission prompt | Partial | #321, #299 | c1-pwa-share-notifications |
| C-16 | Recommended feed | c-home-guest, c-home | `recs/` module, `home/rails.ts`; feed not wired to 4-score ranking | Partial | #288, #209 | c1-browse-pdp |
| C-17 | Exploration tile | c-home | None | Missing | #288, #209 | c1-browse-pdp |
| C-18 | English and Korean search, typo correction | c-search, c-search-results | `search.tsx`, FTS (F12-01); no EN→KR term map, no typo fix | Partial | #302 | c1-browse-pdp |
| C-19 | Filters | c-category-list, c-search-results, c-filter-sheet | Partial filter set | Partial | #302 | c1-browse-pdp |
| C-20 | No results → similar products, ask community | c-search-empty, c-write-question | None | Missing | #249, #302 | c1-browse-pdp |
| C-21 | Wishlist, wishlist discount alert | c-wishlist, c-wishlist-empty, c-product-soldout, c-notif | `likes.tsx`, wishlist code in customer; no discount alert | Partial | #296, #386 | c1-browse-pdp |
| C-22 | Categories main/sub, sorting | c-category, c-category-list, c-sort-sheet | `browse.tsx`, catalog; taxonomy off-spec | Partial | #301 | c1-browse-pdp |
| C-23 | Translated details, original toggle | c-product, c-product-original | Product translation read, never written | Missing | #286 | c1-browse-pdp |
| C-24 | Detail image translation, original image toggle | c-product, c-product-original | None | Missing | #286, #342 | c1-browse-pdp |
| C-25 | Country size + measurements | c-quiz-3, c-product, c-product-size, c-option | `fit/`, `SizeChart`, usual size; no US/EU/UK/JP conversion | Partial | #287, #339 | c1-browse-pdp |
| C-26 | Colour name in my language + dot | c-product, c-product-beauty, c-option | None | Missing | #287 | c1-browse-pdp |
| C-27 | Cosmetics full ingredients, translated + original | c-product-beauty | None (0 hits) | Missing | #212, #286 | c1-browse-pdp |
| C-28 | Tagged OOTD and reviews on product | c-product-reviews, c-product-ootd, c-post | Reviews exist (`components/reviews`); OOTD absent | Partial | #289, #315, #316 | c3-community-points-my |
| C-29 | Sold-out options not selectable | c-option, c-product-soldout, c-cart-option | Stock per option paused (#234) | Missing | #386, #234 | c1-browse-pdp |
| C-30 | Share link | c-pwa-product, c-share, c-share-done | Share sends title and price only | Partial | #324 | c1-pwa-share-notifications |
| C-31 | Ask seller via chat from product card | c-claim-chat, c-chat-list, c-chat-empty, c-chat-room | Ask goes to public Q&A; no chat module | Missing | #310, #308 | c3-translated-chat |
| C-32 | Translate seller reply, view original | c-claim-approved, c-chat-list, c-chat-room, c-chat-original | None | Missing | #291, #309 | c3-translated-chat |
| C-33 | Photo attachment in chat | c-claim-4, c-chat-room, c-chat-photo | None | Missing | #213, #291 | c3-translated-chat |
| C-34 | No reply 24 h → Kovil contacts | c-claim-admin, c-chat-delayed | None | Missing | #312, #363 | c3-translated-chat |
| C-35 | Pay for multiple sellers at once | c-cart-added, c-cart, c-cart-option, c-cart-empty, c-checkout-multi | Server cart multi-seller split (F05-01) | Partial | #297, #220 | c2-cart-checkout-payments |
| C-36 | Overseas or Korean address search | c-checkout, c-address-list, c-address-search, c-address-form | Address module + juso (M-16) | Partial | #222 | c2-cart-checkout-payments |
| C-37 | English name, Korean mobile required | c-checkout, c-address-form | Not verified | Missing | #222 | c2-cart-checkout-payments |
| C-38 | Largest-discount coupon auto-selected | c-coupon-get, c-checkout, c-coupon-sheet | `coupons/couponMath.ts` exists; auto-best not wired | Partial | #221 | c2-cart-checkout-payments |
| C-39 | Points usable from 1,000P | c-checkout, c-checkout-points, c-checkout-pts-applied | Min-use rule missing | Missing | #227, #320 | c2-cart-checkout-payments |
| C-40 | Final amount summary | c-checkout, c-checkout-multi, c-checkout-pts-applied | Partial | Partial | #297 | c2-cart-checkout-payments |
| C-41 | Overseas card KRW, 3DS, refund notice | c-product, c-checkout, c-pay-3ds | Toss card flow exists; overseas card UX missing | Partial | #295, #218, #294 | c2-cart-checkout-payments |
| C-42 | Korean card or bank transfer, English identity guide | c-checkout-kr, c-checkout-bank, c-kr-guide, c-kr-pg | Bank transfer missing (M-13) | Missing | #219, #295 | c2-cart-checkout-payments |
| C-43 | Overseas approval failure reason + alternatives | c-pay-fail | Failure translation missing | Missing | #218 | c2-cart-checkout-payments |
| C-44 | Continue after leaving mid-payment | c-checkout-resume | None | Missing | #383 | c2-cart-checkout-payments |
| C-45 | Payment complete screen, push, email | c-order-done, c-email-receipt | `checkout/success.tsx`; no email receipt | Partial | #384, #321 | c2-orders-claims-refunds |
| C-46 | Instant cancel right after payment | c-order-paid, c-cancel-sheet, c-cancel-done | Cancel API done (#84); UI missing | Partial | #385 | c2-orders-claims-refunds |
| C-47 | Cancel request after preparation | c-order-preparing, c-cancel-requested | Partial | Partial | #385, #240 | c2-orders-claims-refunds |
| C-48 | Shipping notice, tracking lookup | c-order-shipped, c-tracking, c-exchange-shipped, c-notif | `orders/[id].tsx` (Track, Ask seller); `orders/tracking.tsx` with scan place and time; exchange waybill on `returns/[id].tsx`; push names the carrier | Done | #298 | c2-orders-claims-refunds |
| C-49 | Shipping delay notice | c-order-delayed, c-notif | `ShipDelayJob` flags groups past the dispatch deadline once and sends SHIPPING_DELAYED; delay banner with Ask seller and Request cancel | Done | #298, #321 | c2-orders-claims-refunds |
| C-50 | Sold-out immediate refund, coupon and point restore | c-order-soldout, c-notif | Single-seller sold-out refunds in full, coupons +7 days, buyer notice, similar items; seller sold-out button. Multi-seller and virtual-account sold-out still refused | Partial | #293, #333 | c2-orders-claims-refunds |
| C-51 | Overseas refund time, period, certificate | c-cancel-done, c-refund-missing, c-order-soldout | Missing | Missing | #294, #217 | c2-orders-claims-refunds |
| C-52 | Delivered, purchase confirmation | c-order-delivered, c-confirm-sheet, c-notif | Purchase confirm (#87, closed); review-points guidance missing | Partial | #317, #290 | c2-orders-claims-refunds |
| C-53 | Auto-confirm after 7 days | c-order-delivered | Timer (#87 closed); verify 7-day rule | Partial | #87 (closed), #298 | c2-orders-claims-refunds |
| C-54 | Exchange questionnaire → chat | c-claim-1, 2, 3, 5, c-claim-chat | `returns/` module and screens; no chat link | Partial | #292, #311 | c2-claims-refunds |
| C-55 | Change-of-mind return, buyer pays shipping | c-claim-1, 2, 3 | `returns/` module (#88) | Partial | #292 | c2-claims-refunds |
| C-56 | Defect or wrong item: photos required, seller pays | c-claim-1, 3, 4 | Partial | Partial | #292 | c2-claims-refunds |
| C-57 | Return address and method in my language | c-claim-approved, c-exchange-shipped | None | Missing | #292 | c2-claims-refunds |
| C-58 | Seller rejects → request help from Kovil | c-claim-rejected, c-claim-admin | None | Missing | #216, #363 | c2-claims-refunds |
| C-59 | Refund complete notice | c-cancel-done, c-refund-done, c-notif | Notification kinds lack refund | Missing | #321 | c2-claims-refunds |
| C-60 | Review write → points | c-product-reviews, c-confirm-sheet, c-community-reviews, c-review-write, c-review-done | Review write exists (`review/[productId]`); no points | Partial | #319, #317 | c3-community-points-my |
| C-61 | OOTD with tagged product → points | c-community, c-post, c-write-ootd, c-tag-picker, c-post-done | None | Missing | #289, #315, #317 | c3-community-points-my |
| C-62 | Daily comment points limit | c-post, c-comment-points, c-post-q | None | Missing | #225, #318 | c3-community-points-my |
| C-63 | Likes and saves | c-community, c-post | Product likes only | Missing | #224, #316 | c3-community-points-my |
| C-64 | Question posts, answers auto-translated | c-community-q, c-post-q, c-write-question | None | Missing | #289, #223 | c3-community-points-my |
| C-65 | Report and block | c-report-sheet | `ReportSheet.tsx` for reviews; community absent | Partial | #224, #323 | c3-community-points-my |
| C-66 | Edit or delete posts, points reclaimed | c-my-posts, c-delete-post | None | Missing | #318, #226 | c3-community-points-my |
| C-67 | Order history status filter | c-orders, c-orders-empty, c-order-paid, c-my | `orders/index.tsx`; filter partial | Partial | #298, #387 | c3-my |
| C-68 | Point balance, history, expiry | c-my, c-points | `points/index.tsx`; expiry and min rules missing | Partial | #320, #227, #387 | c3-my |
| C-69 | Coupon wallet, expiring soon | c-my, c-coupons | `CouponWallet.tsx`; expiring-soon group missing | Partial | #387 | c3-my |
| C-70 | Address list, default address | c-address-list, c-my | Address module, `AddressPicker.tsx` | Partial | #387, #222 | c3-my |
| C-71 | Per-kind notification settings | c-my, c-notif-settings | `settings/notifications.tsx`; per-kind toggles missing | Partial | #251, #321 | c3-my |
| C-72 | Language and style change | c-lang-sheet, c-my, c-settings | Partial | Partial | #285, #282 | c3-my |
| C-73 | View and edit personal info | c-my, c-account | Partial | Partial | #387 | c3-my |
| C-74 | Withdrawal blocked during orders, expiry notice | c-my, c-account, c-withdraw-blocked, c-withdraw | Guard not verified | Partial | #304 | c3-my |

## Seller center (S-01..S-35)

| ID | Story | Prototype screens | Code today | Status | Issues | Slice |
|---|---|---|---|---|---|---|
| S-01 | Seller application | s-apply, s-apply-done | `(seller)/onboarding/status.tsx`; form partial | Partial | #246 | seller-onboarding-staff-settlement |
| S-02 | Rejected for missing docs → reapply | s-apply-rejected | None | Missing | #246 | seller-onboarding-staff-settlement |
| S-03 | Approved → seller terms → first login | s-approved | Terms record missing | Missing | #246 | seller-onboarding-staff-settlement |
| S-04 | Staff invitation and permissions | s-staff | Seller staff split absent (flat role, ADR-071) | Missing | #344, #244 | seller-onboarding-staff-settlement |
| S-05 | Store settings | s-store | None | Missing | #343, #245 | seller-onboarding-staff-settlement |
| S-06 | Register in Korean, auto-translation | s-reg-1, s-reg-5 | `(seller)/products/wizard.tsx`; no translation | Partial | #341, #210 | seller-products-autoapproval-imagetranslate |
| S-07 | Korean size → conversion, measurements required | s-reg-2, s-reg-3 | None | Missing | #339, #211 | seller-products-autoapproval-imagetranslate |
| S-08 | Standard colours, free colour name linked | s-reg-2 | None | Missing | #339, #211 | seller-products-autoapproval-imagetranslate |
| S-09 | Edit translated product name | s-reg-5 | None | Missing | #341 | seller-products-autoapproval-imagetranslate |
| S-10 | Image original and translation side by side, re-translate | s-reg-4 | None | Missing | #342 | seller-products-autoapproval-imagetranslate |
| S-11 | Display info | s-reg-6 | Ambiguous screen; mapped to exposure attributes (not confirmed) | Partial | #236 | seller-products-autoapproval-imagetranslate |
| S-12 | Cosmetics required fields, block if empty | s-reg-done, s-reg-cosmetic | None (0 hits) | Missing | #340, #212 | seller-products-autoapproval-imagetranslate |
| S-13 | Immediate exposure after automatic check | s-reg-done | Manual review queue (F10-02) | Missing | #330, #231 | seller-products-autoapproval-imagetranslate |
| S-14 | Admin deletion reason, re-registration | s-alimtalk, s-deleted | Takedown queue exists in console; seller notice missing | Partial | #331, #360, #232 | seller-products-autoapproval-imagetranslate |
| S-15 | Edit stock and price directly, stop selling | s-products | `(seller)/products/index.tsx`; inline edit missing | Partial | #338, #234 | seller-orders-invoices-soldout |
| S-16 | Time-limited discount | s-products, s-discount | None | Missing | #338, #235 | seller-orders-invoices-soldout |
| S-17 | Today's tasks | s-today, s-today-mobile | None | Missing | #332, #237 | seller-orders-invoices-soldout |
| S-18 | New order AlimTalk | s-today, s-alimtalk, s-orders | SOLAPI adapter (F11-03) dormant; seller template missing | Missing | #322, #348, #252 | seller-orders-invoices-soldout |
| S-19 | Order confirmation → preparing | s-orders | `(seller)/orders/index.tsx` | Partial | #336 | seller-orders-invoices-soldout |
| S-20 | Tracking entry, bulk Excel | s-invoice | None | Missing | #335, #337, #239 | seller-orders-invoices-soldout |
| S-21 | Invalid tracking number rejected | s-invoice-error | None | Missing | #335, #239 | seller-orders-invoices-soldout |
| S-22 | Deadline approaching or exceeded | s-today, s-alimtalk | None | Missing | #336, #238 | seller-orders-invoices-soldout |
| S-23 | Sold-out cancel | s-soldout | None | Missing | #333, #240 | seller-orders-invoices-soldout |
| S-24 | Handle buyer cancel request | s-cancel-req | None | Missing | #240 | seller-orders-invoices-soldout |
| S-25 | Chat translated into Korean | s-chat | None | Missing | #345, #213 | seller-chat-claims-penalties |
| S-26 | Frequently used replies | s-chat | None | Missing | #345, #242 | seller-chat-claims-penalties |
| S-27 | Claim summary card | s-claim | `(seller)/returns/index.tsx` partial | Partial | #345, #242 | seller-chat-claims-penalties |
| S-28 | Approve or reject claim, reason required | s-claim, s-claim-reject, s-claim-approve | Partial | Partial | #345, #292 | seller-chat-claims-penalties |
| S-29 | Return confirmed → refund or exchange tracking | s-claim-approve, s-return-confirm | Returns module (#88) | Partial | #346, #217 | seller-chat-claims-penalties |
| S-30 | Admin joins chat | s-alimtalk, s-admin-joined | None | Missing | #312, #215 | seller-chat-claims-penalties |
| S-31 | Warnings; exposure limited after 3 | s-today, s-notices | None | Missing | #334, #241 | seller-chat-claims-penalties |
| S-32 | Sales graph | s-sales | `(seller)/money/index.tsx` partial | Partial | #347, #248 | seller-onboarding-staff-settlement |
| S-33 | Settlement scheduled and completed, per-order fees | s-settle | Settlement module (F08-01..05) | Partial | #347, #243 | seller-onboarding-staff-settlement |
| S-34 | Fee change notice 30 days ahead | s-notices | None | Missing | #349, #356 | seller-onboarding-staff-settlement |
| S-35 | Leave the platform | s-withdraw | None | Missing | #388 | seller-onboarding-staff-settlement |

## Admin console (A-01..A-24)

| ID | Story | Prototype screens | Code today | Status | Issues | Slice |
|---|---|---|---|---|---|---|
| A-01 | Admin permissions, 2FA, history | a-login, a-admins | RBAC module (F02-01), `auth/StepUpModal.tsx`; four roles missing | Partial | #358, #359 | admin-sellers-commission-fees-policy |
| A-02 | Onboarding review approve/reject | a-sellers, a-seller-reject | `screens/SellerApplications.tsx` | Partial | #361 | admin-sellers-commission-fees-policy |
| A-03 | Seller contact | a-seller-detail | `screens/Sellers.tsx` | Partial | #361, #259 | admin-sellers-commission-fees-policy |
| A-04 | Seller quality metrics and sanctions | a-sellers, a-seller-detail, a-seller-sanction | `trust/SanctionPanel.tsx`; metrics missing | Partial | #361, #334 | admin-sellers-commission-fees-policy |
| A-05 | Products registered today | a-dash, a-today | Dashboard partial | Missing | #360, #331 | admin-review-cs-finance-2fa |
| A-06 | Product deletion with reason | a-today, a-delete | `TakedownQueueScreen.tsx` | Partial | #360 | admin-review-cs-finance-2fa |
| A-07 | Reported products | a-reported | `screens/ReviewReports.tsx` (reviews only) | Partial | #233 | admin-review-cs-finance-2fa |
| A-08 | Sales commission rates by category | a-fee | Missing | Missing | #356 | admin-sellers-commission-fees-policy |
| A-09 | Payment commission by payment method | a-payfee | Missing | Missing | #357 | admin-sellers-commission-fees-policy |
| A-10 | Rate change notice and history | a-fee, a-fee-confirm, a-payfee | Missing | Missing | #356, #357, #349 | admin-sellers-commission-fees-policy |
| A-11 | Coupon creation | a-coupons | `promo/CouponAdminScreen.tsx` | Partial | #366, #255 | admin-sellers-commission-fees-policy |
| A-12 | Point policy | a-points | Loyalty admin missing | Missing | #367, #320 | admin-review-cs-finance-2fa |
| A-13 | Point reclaim | a-points, a-points-reclaim, a-community | Missing | Missing | #367, #318, #226 | admin-review-cs-finance-2fa |
| A-14 | Four tracking anomaly types | a-dash, a-invoice | Missing | Missing | #362, #239 | admin-review-cs-finance-2fa |
| A-15 | Seller unresponsive chats | a-dash, a-chats, a-claim | Missing | Missing | #363, #312 | admin-review-cs-finance-2fa |
| A-16 | Help-request claim mediation, forced refund | a-dash, a-claim, a-force-refund, a-refunds | Missing | Missing | #363, #258 | admin-review-cs-finance-2fa |
| A-17 | Order search | a-invoice, a-order-search | `screens/Orders.tsx` partial | Partial | #364, #257 | admin-review-cs-finance-2fa |
| A-18 | Overseas card refund lookup, certificate resend | a-order-search, a-refunds | Missing | Missing | #364, #217 | admin-review-cs-finance-2fa |
| A-19 | Weekly settlement | a-settle | `screens/Payouts.tsx` (payout, not weekly statement) | Partial | #364 | admin-review-cs-finance-2fa |
| A-20 | Reported posts, user sanctions | a-community | Community absent | Missing | #368, #323, #260 | admin-review-cs-finance-2fa |
| A-21 | Operator seed posts, pinning | a-seed | Missing | Missing | #368, #250 | admin-review-cs-finance-2fa |
| A-22 | Member search, PII masked, reveal log | a-members, a-member-reveal | `userLookup/RevealPanel.tsx` (reason-gated reveal exists) | Partial | #368, #260 | admin-review-cs-finance-2fa |
| A-23 | Consumer and seller notices | a-notices | Missing | Missing | #368, #349 | admin-review-cs-finance-2fa |
| A-24 | Recommendation weights, exploration tiles | a-reco | Missing; #372 is phase-2 but story is MVP | Missing | #260 | admin-review-cs-finance-2fa |

## Build slices

| Key | Stories | Issues |
|---|---|---|
| c1-onboarding | C-03..C-14 | 282, 283, 284, 314, 223, 381, 382 |
| c1-pwa-share-notifications | C-01, C-15, C-30 | 299, 324, 321, 251 |
| c1-design-system-glass-motion | design guide (no story) | 300, 70, 65, 75 |
| c1-browse-pdp | C-16..C-27, C-29 | 288, 209, 302, 249, 296, 301, 286, 287, 212, 386, 234 |
| c2-cart-checkout-payments | C-35..C-44 | 297, 220, 221, 222, 227, 320, 218, 219, 295, 294, 383 |
| c2-orders-claims-refunds | C-45..C-53 | 384, 385, 298, 293, 333, 317, 294, 217, 240, 87 |
| c2-claims-refunds | C-54..C-59 | 292, 311, 216, 363, 321 |
| c3-translated-chat | C-31..C-34 | 308, 309, 310, 291, 213, 312, 214 |
| c3-community-points-my | C-28, C-60..C-66 | 289, 315, 316, 317, 318, 319, 223, 224, 225, 226, 323 |
| c3-my | C-67..C-74 | 387, 304, 251, 320, 285, 282, 222 |
| seller-products-autoapproval-imagetranslate | S-06..S-14 | 341, 210, 339, 211, 342, 340, 212, 330, 231, 331, 232, 360, 236 |
| seller-orders-invoices-soldout | S-15..S-24 | 338, 234, 235, 332, 322, 348, 252, 336, 335, 337, 239, 333, 240, 238 |
| seller-chat-claims-penalties | S-25..S-31 | 345, 213, 242, 312, 215, 346, 334, 241, 313 |
| seller-onboarding-staff-settlement | S-01..S-05, S-32..S-35 | 246, 244, 344, 245, 343, 347, 248, 243, 349, 388 |
| admin-sellers-commission-fees-policy | A-01..A-04, A-08..A-11 | 358, 359, 361, 259, 334, 356, 357, 349, 366, 255 |
| admin-review-cs-finance-2fa | A-05..A-07, A-12..A-24 | 360, 331, 233, 367, 320, 318, 226, 362, 239, 363, 312, 258, 364, 257, 217, 368, 323, 260, 250 |
| i18n-english-default-locales | C-02, C-72 + all apps | 285, 379, 389, 230 |

## Coverage check

Every story appears once in the story tables above. Each slice lists the issues it closes. Shared issues appear in more than one slice and must be closed by the slice that finishes them.

## Duplicates to resolve

Older issues overlap the gap-analysis issues. Decide which set to keep:

- #207 (M-01) and #283 (C-MVP-02): social sign-up.
- #208 (M-02) and #282 (C-MVP-01): style survey.
- #213 (M-07) and #308 (A2-01): translated chat.
- #216 (M-10) and #311 (A2-04): claim chat.
- #215 (M-09) and #312 (A2-05): 24-hour deadline.
- #242 (M-36) and #345 (SC-16): seller chat and claims.
- #368 (ADM-13) and #323 (A2-16): moderation.
- #260 (M-54) and #372 (ADM-17): recommendation weights. #372 is labelled phase-2 but A-24 is an MVP screen.

## Open decisions for the owner

- S-11 "Display info": prototype screen unclear. Confirm meaning before slicing.
- Settlement hold and 24-hour chat deadline depend on ADR-075.
- Sold-out penalty depends on ADR-074 (owner sign-off).
- Translation vendor choice is owner-gated (ADR-068).
