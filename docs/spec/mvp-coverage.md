# MVP coverage audit (origin/main)

Source: `docs/spec/user-story-map.md` (133 stories). Method: presence checks on origin/main code (screen routes, backend modules, migrations, targeted greps). Not a runtime test. `Done` = screen/module and specific behaviour found. `Partial` = module or screen exists, some behaviour unverified or missing. `Missing` = no code evidence (0 hits or no screen).

Paths: `C:` = `apps/customer/app/(shop)/`, `CA` = `apps/customer/app/(auth)/`, `SL` = `apps/customer/app/(seller)/`... see per row. `B/` = `backend/kovil-app/src/main/java/com/kovil/`. `W/` = `apps/web/`. `K/` = `apps/console/src/`.

## Customer (C-01..C-74)

| ID | Status | Evidence |
|---|---|---|
| C-01 | Partial | `W/app/manifest.ts`, `W/components/PwaRegister.tsx`; share-link product page unverified |
| C-02 | Partial | `packages/i18n/locales/*.json` (21 locales); picker coverage unverified |
| C-03 | Partial | `C:(tabs)/index.tsx`, `community.tsx`; guest gating unverified |
| C-04 | Partial | `apps/customer/src/auth/AuthForm.tsx`, `validate.ts` (redirect-ish); no full resume-intent flow found |
| C-05 | Done | `B/cart/api/CartController.java` `POST /v1/cart/merge` (idempotent, max qty per sku, stock-clamped); `apps/customer/src/cart/CartProvider.tsx` merges guest lines on sign-in |
| C-06 | Partial | `CA/sign-up.tsx`; email only (social absent, ADR-064) |
| C-07 | Partial | `CA/terms.tsx`; required/optional split unverified |
| C-08 | Done | `apps/customer/src/auth/AgeBlock.tsx`, `validate.ts` (14+ check) |
| C-09 | Partial | `CA/verify-email.tsx`; OTP in backend |
| C-10 | Partial | `B/auth/internal/PasswordAuthService.java` duplicate-email error; no cross-method notice |
| C-11 | Partial | `apps/customer/src/auth/ForgotPassword.tsx`, `src/api/auth.ts`, `PasswordAuthServiceTest.java` |
| C-12 | Done | `C:style-quiz/{style,category,budget,size}.tsx`, `B/survey/api/StyleSurveyController.java`, `V1002__style_survey.sql` |
| C-13 | Done | `B/promo/internal/PromoService.java` survey coupon hits; `C:style-quiz/done.tsx` |
| C-14 | Partial | survey card on Home/My unverified |
| C-15 | Partial | `B/notify/internal/NotifyDispatcher.java`; permission prompt after first order unverified |
| C-16 | Partial | `B/recs/internal/FeedRanker.java`, `FeedService.java`; wiring to Home unverified |
| C-17 | Partial | exploration in `B/recs/internal/FeedService.java`, `FeedRanker.java`; Home tile unverified |
| C-18 | Partial | `C:search.tsx`, FTS; no EN-KR term map or typo fix found |
| C-19 | Partial | `C:search.tsx`, `C:category/`; filter set partial |
| C-20 | Partial | `C:search.tsx` empty state only; no similar-products or ask-community link |
| C-21 | Partial | `C:likes.tsx`, `C:deals.tsx`; discount alert absent |
| C-22 | Partial | `C:category/index.tsx`, `C:(tabs)/browse.tsx`; taxonomy off-spec |
| C-23 | Partial | translation module `B/translation/`; product read-only |
| C-24 | Missing | no image translation evidence |
| C-25 | Partial | `B/fit/internal/SizeRecommender.java`, `UsualSizeRow.java`; US/EU/UK/JP conversion not confirmed |
| C-26 | Partial | `B/catalog/internal/ColorStandard.java`; per-language colour name unverified |
| C-27 | Missing | 0 hits |
| C-28 | Partial | `B/review/`, `C:review/[productId].tsx`; OOTD in community |
| C-29 | Missing | stock per option paused (#234) |
| C-30 | Partial | share sends title and price only |
| C-31 | Partial | `B/chat/`, `C:inbox.tsx`, `W/app/[locale]/chat/`; product-card entry unverified |
| C-32 | Partial | chat module; seller reply translation unverified |
| C-33 | Missing | no chat attachment evidence |
| C-34 | Partial | `B/chat/internal/ReplyDeadlineService.java`, `ChatEscalationController.java`; buyer-facing flow unverified |
| C-35 | Partial | `B/cart/` server multi-seller split |
| C-36 | Partial | `B/address/` + juso |
| C-37 | Done | `apps/customer/src/address/validate.ts` + `phone.ts` (Korean mobile, English name OK); `B/address/api/AddressDtos.java` phone pattern; `phoneKrMobile` in en/ko |
| C-38 | Partial | `B/promo/` coupon math; auto-best not wired |
| C-39 | Partial | `B/loyalty/internal/LoyaltyPointsProperties.java`, `LoyaltyService.java` min-use rule unconfirmed |
| C-40 | Partial | checkout summary |
| C-41 | Partial | Toss card flow; overseas card UX missing |
| C-42 | Partial | `C:checkout/virtual-account.tsx` (virtual account, not bank transfer UX) |
| C-43 | Partial | `C:checkout/fail.tsx`; translated reason + alternatives missing |
| C-44 | Partial | `C:checkout/resume.tsx` |
| C-45 | Partial | `C:checkout/success.tsx`; email receipt unverified |
| C-46 | Partial | cancel API; instant-cancel UI in `C:orders/[id].tsx` unverified |
| C-47 | Partial | cancel after preparation |
| C-48 | Partial | `C:orders/[id].tsx`; tracking partial |
| C-49 | Partial | `B/notify/api/TemplateKey.java` delay template key |
| C-50 | Partial | sold-out refund + coupon/points restore exist (`OrderService.cancelSoldOut`, `SoldOutRefundIT`); coupon +7 day extension missing |
| C-51 | Missing | overseas refund certificate absent (`C:orders/refund-missing.tsx` is a separate flow) |
| C-52 | Partial | purchase confirm; review-points guidance missing |
| C-53 | Partial | auto-confirm timer (#87) |
| C-54 | Partial | `C:returns/`; chat link missing |
| C-55 | Partial | `B/returns/`, `C:returns/new.tsx` |
| C-56 | Partial | defect claim flow; photo rule unverified |
| C-57 | Missing | not found |
| C-58 | Partial | `B/chat/api/ChatEscalationController.java` (admin side); buyer-side help request missing |
| C-59 | Done | `InboxKind.REFUND` (V9502), `InboxLinks`, `customer/src/inbox` wallet icon; refund template in `TemplateCatalog` |
| C-60 | Partial | `C:review/[productId].tsx`; points not wired |
| C-61 | Partial | `B/community/`, `V2056__community.sql` OOTD; tagged-product points unverified |
| C-62 | Partial | `B/community/internal/CommunityService.java` daily limit |
| C-63 | Partial | community likes unverified (product likes only confirmed) |
| C-64 | Partial | `C:community/write-question.tsx`, `B/qna/` |
| C-65 | Partial | `ReportSheet` for reviews; community report via `B/community/` unverified |
| C-66 | Partial | `B/community/` delete path unverified |
| C-67 | Partial | `C:orders/index.tsx` filter partial |
| C-68 | Partial | `C:points/index.tsx`, `B/loyalty/internal/LoyaltyLedger.java` expiry in ledger |
| C-69 | Partial | `CouponWallet.tsx`; expiring-soon group unverified |
| C-70 | Partial | `B/address/`, `AddressPicker.tsx` |
| C-71 | Partial | `C:settings/notifications.tsx`; per-kind toggles unverified |
| C-72 | Partial | language/style settings |
| C-73 | Partial | personal info edit |
| C-74 | Missing | no account withdrawal flow (0 hits for withdraw/delete account in customer app); `C:settings/privacy.tsx` only |

## Seller (S-01..S-35)

| ID | Status | Evidence |
|---|---|---|
| S-01 | Partial | `SL/onboarding/status.tsx`, `SL/register.tsx` |
| S-02 | Missing | reapply path not found (`B/seller/internal/SellerApplicationStatus.java` states only) |
| S-03 | Missing | seller terms record not found |
| S-04 | Partial | `SL/staff/index.tsx`, `B/seller/internal/SellerRepository.java` (flat role, ADR-071) |
| S-05 | Partial | `B/seller/internal/StoreSettingsService.java`, `StoreSettingsRepository.java`; UI unverified |
| S-06 | Partial | `SL/products/wizard.tsx`; `B/translation/` |
| S-07 | Missing | size conversion for seller not found |
| S-08 | Missing | colour standard link not found in seller flow |
| S-09 | Missing | translated name edit not found |
| S-10 | Missing | image translation not found |
| S-11 | Partial | display info ambiguous |
| S-12 | Missing | 0 hits for cosmetics required fields |
| S-13 | Partial | `B/catalog/internal/ProductAutoApproval.java` exists; immediate exposure unverified |
| S-14 | Partial | `K/trust/TakedownQueueScreen.tsx`; seller notice unverified |
| S-15 | Partial | `SL/products/index.tsx`; inline edit unverified |
| S-16 | Partial | `SL/products/discount.tsx`; time-limited discount unverified |
| S-17 | Partial | `W/components/seller-m/SellerHome.tsx` (today tasks partial) |
| S-18 | Partial | `B/integration/solapi/` gateway; seller template dormant |
| S-19 | Partial | `SL/orders/index.tsx`, `W/components/seller-m/ConfirmOrderButton.tsx` |
| S-20 | Missing | 0 hits for bulk/xlsx tracking import |
| S-21 | Missing | tracking validation not found in seller UI |
| S-22 | Missing | deadline warnings not found |
| S-23 | Missing | sold-out cancel not found |
| S-24 | Missing | buyer cancel request handling not found |
| S-25 | Partial | `SL/chat/[threadId].tsx`, `W/app/[locale]/chat/`; Korean translation unverified |
| S-26 | Missing | frequently used replies not found |
| S-27 | Partial | `SL/returns/index.tsx` |
| S-28 | Partial | `SL/returns/index.tsx`; reason-required rule unverified |
| S-29 | Partial | `B/returns/` |
| S-30 | Partial | `B/chat/internal/ReplyDeadlineService.java` |
| S-31 | Missing | 0 hits for warnings/strikes in seller UI (`SellerPenaltyPolicy.java` exists, backend only) |
| S-32 | Partial | `SL/money/index.tsx` |
| S-33 | Partial | `SL/money/settlement.tsx`, `B/settlement/` |
| S-34 | Missing | fee-change notice not found |
| S-35 | Missing | leave-platform flow not found |

## Admin (A-01..A-24)

| ID | Status | Evidence |
|---|---|---|
| A-01 | Partial | `B/rbac/`, `K/auth/StepUpModal.tsx`; four roles missing |
| A-02 | Partial | `K/screens/SellerApplications.tsx` |
| A-03 | Partial | `K/screens/Sellers.tsx` |
| A-04 | Partial | `K/trust/SanctionPanel.tsx`; metrics missing |
| A-05 | Partial | `K/screens/Dashboard.tsx` |
| A-06 | Partial | `K/trust/TakedownQueueScreen.tsx` |
| A-07 | Partial | `K/screens/ReviewReports.tsx` (reviews only) |
| A-08 | Done | `settlement/api/AdminFeePolicyController.java`, `settlement/internal/FeePolicyAdminService.java` (step-up + RBAC), `apps/console/src/screens/Fees.tsx`, `V7025__fee_policy_admin.sql`, `FeePolicyAdminServiceTest` |
| A-09 | Done | same controller/service as A-08 (`/v1/admin/fee-policies/payment-methods`), `payment_method_fee_policy` table, `Fees.tsx` |
| A-10 | Partial | history via `GET /v1/admin/fee-policies/*`, 30-day increase notice in `FeeChangeRules`; no seller notice emitted on change |
| A-11 | Partial | `K/promo/CouponAdminScreen.tsx` |
| A-12 | Missing | no loyalty admin screen in `K/` |
| A-13 | Missing | point reclaim admin not found |
| A-14 | Partial | `B/order/internal/TrackingAnomalyService.java`; admin UI not found |
| A-15 | Partial | `B/chat/internal/ReplyDeadlineService.java`; `K/chat/ChatEscalationScreen.tsx` |
| A-16 | Partial | `K/chat/ChatEscalationScreen.tsx`; forced refund unverified |
| A-17 | Partial | `K/screens/Orders.tsx` |
| A-18 | Missing | overseas refund lookup/certificate resend not found |
| A-19 | Partial | `K/screens/Payouts.tsx` (payout, not weekly statement); `B/settlement/internal/PayoutBatchService.java` |
| A-20 | Missing | community moderation admin not found |
| A-21 | Missing | seed posts/pinning not found |
| A-22 | Partial | `K/userLookup/RevealPanel.tsx` (reason-gated reveal) |
| A-23 | Missing | notices admin not found |
| A-24 | Missing | recommendation weights admin not found |

## Totals

| Status | Baseline (user-story-map.md) | This audit |
|---|---|---|
| Done | 0 | 7 (C-05, C-08, C-12, C-13, C-37, A-08, A-09) |
| Partial | 58 | 94 |
| Missing | 75 | 32 |
| **Total** | 133 | 133 |

Baseline map status was stale: survey, age gate, forgot-password, PWA manifest, community/OOTD, and seller staff modules exist on main. Missing stories remaining (32): C-24, C-27, C-29, C-33, C-50, C-51, C-57, C-59, C-74, S-02, S-03, S-07, S-08, S-09, S-10, S-12, S-20, S-21, S-22, S-23, S-24, S-26, S-31, S-34, S-35, A-12, A-13, A-18, A-20, A-21, A-23, A-24.

Caveat: presence-based. Partial ratings for many stories are unverified against behaviour.
