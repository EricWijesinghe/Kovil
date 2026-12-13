# KOVIL requirements coverage matrix v2

Audited 2026-12-13 against origin/main `3878fde4a`. This document is read-only evidence: it records what main does today, it does not change code.

## Scope and sources

- **Spec = the company file set delivered 2026-12-13 only**: the final service plan v2 (SP), the improvement report (IR, the owner's Dec 9 answers), the design fix request (DF), the mockup-vs-app comparison (MD), the functional test guide and user-story checklist (TG), prototype v1.3 (screens, user stories, flows, design rules, per-screen JS), and the MVP/phase-2/phase-3 design guides with the logo and colour sheets (LG). The files themselves are private and are not in this repo; every row here is paraphrased. Short UI labels are quoted only where they identify a diff.
- **Plus the agent brief** for the four product surfaces: customer + seller app, seller PC web, role-gated console with developer section, and the manager mobile app (rows marked BRIEF).
- **Not requirements**: `docs/design/company/*`, `docs/spec/service-plan-v2.md`, `gap-analysis.md`, `mvp-coverage.md`, `user-story-map.md` and `docs/backlog.yaml` were used only to locate code. Where they are stale they are listed under each part's "newest company files vs repo docs".
- The two design fix request PDFs (the 개발 and 개발자 delivery variants) differ only in PDF timestamps and IDs; their text is identical, so they are one source (DF).
- The mockup-vs-app PDF screenshots could not be rendered on the audit host, so MD rows use the PDF's text captions.

## Status vocabulary

| Status | Meaning |
|---|---|
| DONE | Met on main, with file:line evidence |
| PARTIAL | Exists, but has the exact gap stated (labels, copy, order, spacing, colours and states all count) |
| MISSING | Not on main |
| OPEN-PR #n | Gap closed only by an open PR |
| OWNER-BLOCKED | Needs company accounts, a PG contract, legal work or a store |
| DEFERRED | Phase 2 or 3 per SP |

Evidence path prefixes are declared at the top of each part.

## Headline counts

| Surface | Screens | Stories | Other rows (flows, TG, DF, MD, IR, BRIEF) |
|---|---|---|---|
| Customer app + web/PWA | 126: 45 DONE / 72 PARTIAL / 9 MISSING | C-01..C-74: 31 / 41 / 2 MISSING | 82: 28 / 48 / 5 MISSING / 1 OWNER-BLOCKED |
| Seller PC web | 35: 1 DONE / 19 PARTIAL / 14 OPEN-PR / 1 MISSING | S-01..S-35: 4 DONE on both surfaces | see Part 2 |
| Seller mode in app | 35: 10 / 23 / 1 OPEN-PR / 1 MISSING | (as above) | see Part 2 |
| Console + developer + manager | 29: 4 / 12 / 13 OPEN-PR | A-01..A-24: 13 / 6 / 5 OPEN-PR | 36: 11 / 20 / 5 MISSING (manager app MISSING) |
| Backend rules | 90 SP rules: 32 DONE / 38 PARTIAL / 11 MISSING / 2 OWNER-BLOCKED / 7 DEFERRED | n/a | 113 TG/IR/design/logo rows: 61 / 37 / 12 / 3 OWNER-BLOCKED |

## Company files that disagree with each other (owner to confirm)

Where they conflict, this matrix follows IR, the newest owner answers.

1. **Review points.** IR: 5% of the amount paid, capped at 1,000P. Prototype and SP: fixed points per activity, and SP says points do not scale with the purchase. Affects PRs #596 and #598 and all points copy.
2. **Login methods.** IR: Google, Kakao, Apple, email, in that order. Prototype login sheet: Google, Apple, email.
3. **Foreign phone numbers.** IR: allowed, with a warning and a separate recipient field. Prototype address form: Korean number required.
4. **UI language.** Prototype first-run note: menus stay English and only content follows the chosen language. App: the full UI is translated into 21 locales. No decision covers this.
5. **Measurements.** IR 판-02: optional. Prototype: required. Main: required.
6. **Sold-out cancellation threshold.** IR 판-03: 10%. The backend already uses 10%; check all seller copy.
7. **Excel bulk product registration.** Asked for in IR 판-01; not in prototype v1.3.
8. **Who adds admins.** Prototype and SP: the super admin (총괄). PR #785: developer only.
9. **Password rule.** SP: 8+ characters, letters and numbers. App label: 8+. App validation: 10.

## Open PR verdicts (roll-up)

Each part has the full reasoning.

- **CONFLICTS-WITH-NEW-SPEC**:
  - #803: PC registration steps 5 and 6 differ from the prototype.
  - #658: builds a third seller surface in apps/web.
  - #825: logo lock pins assets that do not match the logo sheet. Fix the assets first, then re-pin.
- **SUPERSEDED (close)**: #670 and #624 (already covered on main), #621 (replaced by #813/#818 and #652).
- **STILL-NEEDED**:
  - Customer: #816, #687, #656, #654, #649, #647, #643, #598, #596, #594.
  - Seller: #818, #813, #806, #801, #777, #774, #769, #756, #660 (split it), #652 (drop its own terms table), #627, #595.
  - Console: #794, #792, #791, #785, #781, #775, #766, #764, #737 (fix scrim to 40%), #676 (its document-preview part is superseded), #674 (its seed/notices part is superseded).
  - Infra and docs: #824, #821.
- **HOLD**: #790 (owner hold on payout), #822 and #823 (deploy and cost: owner must be present), #158 (release-please; merge last, after acceptance).
- **Migration collisions**: #806, #813, #652, #794 and #785 all use V10393. Many PRs are numbered below main's max (V10392): #687, #654, #649, #598, #596, #594, #660, #627, #595, #676, #670, #624, #621. Renumber each above main's max immediately before merge.

---

## Part 1 — Customer app + web/PWA

_Coverage audit v2: Customer app + web/PWA (origin/main 3878fde4a, 2026-12-13)_

Source: only the company file set (prototype v1.3 js/csv, service plan v2, improvement report, design-fix request, mockup-vs-app comparison, test guide). Repo docs used only to locate code.
Path prefixes: `SH/` = apps/customer/app/(shop)/, `AU/` = apps/customer/app/(auth)/, `CS/` = apps/customer/src/, `WB/` = apps/web/, `I18N/` = packages/i18n/locales/, `BE/` = backend/kovil-app/src/main/java/com/kovil/.
Method: prototype labels from js/c1–c3 + core.js (tabs: Home · Category · Community · Chat · My). App labels were resolved by mapping every literal `t("key")` in customer code to the en dictionaries that CS/i18n/index.tsx actually imports.
Limits: the mockup-vs-app PDF screenshots could not be rendered (no pdftoppm on this host), so MD rows come from the PDF text captions. Nothing was run on a device. Statuses come from reading the code.

**Company files that conflict with each other (owner must confirm; the improvement report holds the owner's Dec 9 decisions, the prototype was not updated for them):**
- Review points: improvement report decision 관-02 = 5% of the paid amount, max 1,000P, text-only reviews under ₩10,000. Prototype v1.3 and plan 2.14 = fixed 100P text / 500P photo / 1,000P OOTD / 10P comment, and "no purchase-proportional accrual". This matrix follows 관-02 for the rule and flags the prototype copy (c-confirm-sheet, c-review-write, c-points, checkout "earn up to 1,500P").
- Login methods: 고-02 = Google, Kakao, Apple, Email (in that order). Prototype c-login-sheet shows Google/Apple/email only. Matrix follows 고-02.
- Foreign phone: 고-04 = foreign number allowed with a warning and a separate recipient field. Prototype c-address-form = Korean number required, red error. Matrix follows 고-04.
- Language: prototype c-lang-first note "Menus stay in English" (only product pages, chat and community follow the language). App translates the whole UI into 21 locales. Not resolved by any decision. Flagged.

### Customer app + web/PWA: screens

| Screen ID | Name (short English) | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| c-splash | Splash | DONE | apps/customer/app/index.tsx:8-22 black + inverse logo, 800 ms, first run → language else shop | |
| c-lang-first | First-run language | PARTIAL | Device locale preselected (CS/i18n/index.tsx:172-173), Continue saves (app/(onboarding)/language.tsx). Gaps: lists all 21 locales (CS/i18n/LanguageRows.tsx) vs prototype 6 (English, Tiếng Việt, 中文(简体), 日本語, Español, Монгол); no "Detected from your phone" sub-label; check-mark pill rows vs radio circles | |
| c-lang-sheet | Language sheet (EN chip) | PARTIAL | EN chip in home header (SH/(tabs)/index.tsx:51); CS/i18n/LanguageSheet.tsx. Gaps: label "Show prices in" vs "Show prices also in"; separate Apply button; prototype list has 5 languages | |
| c-pwa-product | Shared link product (mobile web) | PARTIAL | WB/app/[locale]/products/[id]/page.tsx: Open-in-app band, hidden 7 days on close (WB/components/OpenAppBanner.tsx:8), Translated/Original chip, size chart, seller info, OG preview. Gaps: read-only page. No buy, cart, heart, coupon or login sheet; only a plain "Get the app" text (page.tsx:105). No Details/Size/Reviews/OOTD tabs, no ≈US$ line. Plan 2.15 requires the same features as the app. Uses `.k-glass` panels with shadows and backdrop blur (WB/app/globals.css:114-125) and a blurred header (:178), which breaks the no-glass/shadow rule. The Expo web export (apps/customer/public/manifest.webmanifest, sw.js) has no Open-in-app band | |
| c-share | Share sheet | PARTIAL | CS/share/ShareSheet.tsx: Copy link + More; OG image WB/.../products/[id]/opengraph-image.tsx. Gaps: no preview card (photo, name, price) in the sheet; no Messages/Instagram targets. One-link app/web routing needs real AASA/assetlinks (WB/public/.well-known placeholders): OWNER-BLOCKED part | |
| c-share-done | Link copied toast | DONE | SH/product/[id].tsx toast `share.toastCopied` "Link copied" | |
| c-home-guest | Home (guest) | PARTIAL | Guest feed is public (BE/auth/internal/SecurityConfig.java:86). Gaps: no guest sign-up coupon band on home (GuestSignupBand is only used at SH/(tabs)/profile.tsx:69); sections are New arrivals / Under ₩x / Trending deals / Curated (SH/(tabs)/index.tsx:82-97) vs Trending now / Trending OOTD / New this week; no OOTD row; heart/chat open the full sign-in screen, not the sheet | #654 |
| c-login-sheet | Login sheet | PARTIAL | CS/auth/LoginSheet.tsx is used only in SH/search.tsx:137. Its copy is generic: "Sign in to save orders…", Sign in, Close. Prototype: "Sign up to continue", 20% offer, provider buttons, "Already have an account? Log in". Every other guest action opens the full-screen sign-in (SH/product/[id].tsx:131,253; SH/(tabs)/cart.tsx:40). Provider order follows 고-02 | #816 (chrome only) |
| c-terms | Terms agreement | PARTIAL | 3 required + 1 optional + Agree to all (CS/auth/termsAgreement.ts:2-12, TermsChecklist.tsx). Copy gaps: title "Agreements" vs "Almost done"; the line about overseas translation partners with "Details" is missing; button "Continue" vs "Agree and continue" (AU/terms.tsx) | |
| c-terms-doc | Terms full text (translation + original) | DONE | CS/auth/TermsDoc.tsx tabs + notice "This is a translation. The Korean original applies…" | |
| c-age-block | Under-14 block | DONE | CS/auth/AgeBlock.tsx copy identical, Keep browsing | |
| c-email-signup | Email sign-up | PARTIAL | AU/sign-up.tsx + CS/auth/AuthForm.tsx. Password rule is 10 chars, no composition (CS/auth/validate.ts:16-17), and the live rule shows only "At least 10 characters" (PasswordRules.tsx). Prototype: "8+ characters" + "Letters and numbers". Bug: the field label is "Password (8+ characters)" while validation needs 10. Name label "Name (as on passport)" vs "Name (as on your ID, English OK)". Button "Create account" vs "Send verification email". Extra confirm-password and date-of-birth fields | |
| c-email-inbox | Verification mail notice | PARTIAL | CS/auth/EmailInbox.tsx copy matches (Check your inbox / Resend in m:ss / Change email; 60 s resendTimer.ts). Missing the "I verified it" button | |
| c-email-exists | Email already registered | PARTIAL | AuthForm "Account found" with only "Log in with Kakao" / "Log in with email code". No masked email + provider line; no Google/Apple button for Google/Apple-registered emails | |
| c-login-email | Email login | DONE | AuthForm sign-in: CREDENTIALS_INVALID red line, "Forgot password?" link | |
| c-forgot | Password reset | DONE | CS/auth/ForgotPassword.tsx copy identical incl. "expires in 30 minutes", Back to log in | |
| c-quiz-1 | Quiz 1 style | PARTIAL | SH/style-quiz/style.tsx title/sub match. Progress shows "Step n of 4" (CS/quiz/QuizStep.tsx) vs "1 / 4" with a pink progress bar | #654 |
| c-quiz-2 | Quiz 2 categories | PARTIAL | SH/style-quiz/category.tsx copy matches; same progress-label gap | #654 |
| c-quiz-3 | Quiz 3 usual size | PARTIAL | SH/style-quiz/size.tsx has size system + Tops only. Missing Pants (waist) row and optional Height (cm/ft) | #654 |
| c-quiz-4 | Quiz 4 budget | PARTIAL | SH/style-quiz/budget.tsx: sub "Pick the range you usually spend." vs "Drag to set a range."; button "Finish" vs "Next"; the ≈ own-currency line under KRW is not verified | #654 |
| c-quiz-done | Quiz done coupon | PARTIAL | SH/style-quiz/done.tsx: WELCOME / 20% off / "First order · up to {cap}" / Start shopping. Missing "Expires <date>" and "Saved to My › Coupons" (shows "Your style answers are saved.") | #596 |
| c-home-skip | Skipped quiz → home band | PARTIAL | CS/home/SurveyBand.tsx:9-28 shows for members who have not finished. Copy "Take the 1-minute style survey for a welcome coupon" vs "Finish style quiz, get 20% off · Go ›". Skip is not recorded server side; no band on My | #654 |
| c-home-back | Return after sign-up + cart merge | PARTIAL | returnTo through sign-in/verify/terms (AU/sign-in.tsx:9-13, AU/terms.tsx:20). Merge toast CS/cart/CartMergeNotice.tsx "Your guest cart was added to your account." vs "Welcome, Mia! 2 items from before are in your cart." (no name, no count). With returnTo set, the quiz is skipped | |
| c-home | Home (member feed) | PARTIAL | Header DONE: logo, EN chip, bell, cart (SH/(tabs)/index.tsx:46-61). Discover badge DONE (CS/components/tileBadge.ts:7). Gaps: 2-column grid on phones (CS/home/layout.ts:7-9) vs 3; HeroCarousel tagline banner (CS/home/HeroCarousel.tsx) vs photo banner with "1 / 12"; no "Picked for you" / "Trending OOTD" / "More for you" sections; search placeholder "Search clothes, brands" vs "Search in English or 한국어"; search box is a `Glass` component | #654 |
| c-category | Category | DONE | CS/category/CategoryHome.tsx:12 vertical main list + photo-circle grid; route SH/(tabs)/browse.tsx | |
| c-category-list | Category list + sort | DONE | SH/category/[id].tsx: sub chips, My size/Price/Color/Free shipping, "{count} items", Sort by | |
| c-sort-sheet | Sort sheet | DONE | CS/category/categoryQuery.ts:4-10 six options in prototype order; CategorySortSheet.tsx | |
| c-search | Search (empty) | PARTIAL | CS/search/SearchEntryPanel.tsx Recent / Clear / Popular in Kovil. Placeholder "Search clothes, brands" vs "Search in English or 한국어" | |
| c-search-results | Results (typo, filters) | DONE | SH/search.tsx "Showing results for "…"" + "Search … instead"; My size default from survey (CS/search/useMySize.ts) | |
| c-filter-sheet | Filter sheet | PARTIAL | Category list: CS/category/CategoryFilterSheet.tsx has Category / My size / Color / Price / Free shipping / "Show {count} items" (DONE). Search results use CS/search/SearchFilterBar.tsx: no Category, no count on the button, extra Fit | |
| c-search-empty | No results | DONE | CS/search/SearchEmptyResults.tsx copy identical + Similar items | |
| c-wishlist | Wishlist | DONE | SH/likes.tsx → CS/likes/LikesList.tsx "{n} items", "{n} on sale now", sold-out tiles | |
| c-wishlist-empty | Wishlist empty | PARTIAL | Body + "Browse items" match. Missing the title "No saved items yet" and the line icon (LikesList.tsx empty) | |
| c-product | Product detail | PARTIAL | SH/product/[id].tsx. Gaps vs prototype + DF P1-1/4/5: (1) gallery is square inside page padding (CS/product/ProductGallery.tsx:66; [id].tsx imgW), not full-width 3:4 with dots; (2) no Details/Size/Reviews/OOTD/Q&A tab bar, everything is one scroll; (3) no ★ rating · reviews · OOTD count row; (4) no "≈ US$ · charged in KRW" line; (5) no info table (Size fits-most row, "Visa, Master, JCB, UnionPay OK", Shipping/ships-by, Points); (6) seller identity block sits under the price ([id].tsx:187) instead of a collapsed row at the bottom; (7) extra Add to cart button + heart in the body (:190-196); (8) header has back/share only, no cart count; (9) cards are GlassCard. The sticky bar is DONE: heart · "Ask a question" · Buy now (CS/product/StickyBuyBar.tsx). But Ask opens the Q&A form, not the chat room | #594, #687 |
| c-product-original | Original-language view | DONE | [id].tsx:178 title swap via showOriginal; CS/product/translationView.ts | |
| c-product-size | Size tab | PARTIAL | CS/components/SizeChartSheet.tsx + SizeChart.tsx (cm, "Inch values are for reference"). Gaps: modal instead of tab; no US↔KR conversion columns in the table; no "How to measure" block | #594 |
| c-product-reviews | Reviews tab | PARTIAL | CS/components/reviews/ReviewsSection.tsx, FitBar, "Point-rewarded review" label (ReviewCard.tsx). Gaps: shown as a section, not a tab; reviewer "height · usually US x" line and option line not shown; label "Point review" vs "Point-rewarded review" | |
| c-product-ootd | OOTD tab | MISSING | CS/product/TaggedOotd.tsx exists but is not rendered anywhere (no `<TaggedOotd`) | |
| c-product-beauty | Cosmetics detail (ingredients) | MISSING | CS/product/CosmeticsSection.tsx exists but is not rendered; no Ingredients tab, Use by, Made by. 고-15 notice "opened cosmetics can't be returned" also missing | #687 (notice only) |
| c-coupon-get | Product coupons sheet | PARTIAL | CS/coupons/ProductCouponSheet.tsx "Coupons for this item", "Get all (n)", "Received". Prototype: a Get pill per row and a "Saved" state | |
| c-option | Option sheet | PARTIAL | CS/components/VariantPicker.tsx in GlassSheet ([id].tsx:215-227), Sold out labels. Gaps: opened from a body button, not from Buy now; no colour dots; no quantity stepper; no "Total (coupon applied)"; no Add to cart (secondary) + Buy now (primary) inside the sheet (only Done); the "Converted from Korean sizes, for reference" note is missing | |
| c-cart-added | Added-to-cart toast | DONE | [id].tsx:121,255 toast "Added to cart" + View cart action (closes TG found-bug 11) | |
| c-product-soldout | All sold out | PARTIAL | CS/likes/StockAlertButton.tsx "Tell me when it is back". Prototype: a disabled bottom bar "Sold out · Notify me when restocked"; similar items titled "You may also like" vs "Similar items" | |
| c-cart | Cart (multi-seller) | PARTIAL | SH/(tabs)/cart.tsx + CS/cart/CartSellerGroup.tsx:30-42: seller groups, select all (n/m), delete selected, change option, free-shipping progress bar. Gaps: a sold-out line blocks checkout ("Remove sold-out items…", cart.tsx:31-32) instead of being auto-unchecked; no "Coupon (estimated)" line; "Free" vs "Free shipping" | |
| c-cart-option | Cart option sheet | DONE | CS/cart/CartOptionSheet.tsx "Change option", sold-out options disabled | |
| c-cart-guest | Guest cart | PARTIAL | Device cart + merge on login (CS/cart/CartProvider.tsx:11,44). Missing band "Log in to check out. Your cart stays."; button "Sign in to checkout" vs "Log in and checkout"; opens the full screen, not the sheet | |
| c-cart-empty | Empty cart | PARTIAL | Shows only "Your cart is empty". Missing Keep shopping button and Recently viewed | #816 |
| c-checkout | Checkout (overseas card) | PARTIAL | SH/checkout.tsx: overseas card listed first (CS/payment/methods.ts:75), KRW notice with More/3DS (CS/components/PaymentNotice.tsx), best coupon, points, delivery memo, "Pay {amount}", intermediary line. Gaps: phase-2 methods (Kakao/Naver/Toss pay, virtual account) appear in MVP (methods.ts:2-34); "You earn up to 1,500P…" line missing; radio list vs tiles | #643 |
| c-checkout-multi | Checkout multi-seller | DONE | CS/checkout/SellerCheckoutBlock.tsx shipping per seller | |
| c-checkout-points | Points input + error | DONE | CS/checkout/PointsInputBlock.tsx (Use all / Used all / "{n}P will be used · {left}P left"); CS/checkout/pointsMath.ts:2,23 BELOW_MIN 1,000P | |
| c-checkout-pts-applied | Points applied summary | DONE | SH/checkout.tsx subtotal / shipping / coupon / points / total | |
| c-coupon-sheet | Coupon select sheet | PARTIAL | CS/coupons/CouponSheet.tsx "Best discount is picked for you.", platform + seller slots. Unusable coupons only show "Spend X more"; no other reasons like "Not for this item" | |
| c-address-list | Address list | DONE | SH/account/addresses.tsx (Default, Edit, Add address); CS/components/AddressPicker.tsx in checkout | |
| c-address-search | Address search EN/KR | DONE | CS/address/AddressForm.tsx searchHint "Type in English or Korean: street, building or area." | |
| c-address-form | Recipient + detail (error) | PARTIAL | Foreign numbers are allowed with a warning + country code (AddressForm phoneForeign) per 고-04, which conflicts with the prototype's red error (company decision wins). Dong/ho numbers-only check (고-05) DONE. Label "Recipient" vs "Recipient name (English OK)" | |
| c-pay-3ds | Overseas card 3DS window | PARTIAL | Toss window (CS/payment/toss.ts). No KOVIL overlay with the KRW amount + "Verify with your bank" 3-D Secure guidance before or above the PG window | |
| c-pay-fail | Card declined | PARTIAL | SH/checkout/fail.tsx:5 fixed "Payment did not complete" + Back to cart. No translated PG reason, no "other reasons" list, no alternatives (another card / Korean card / bank) | #643, #687 |
| c-checkout-kr | Korean card selected | DONE | I18N/pending/c1-checkout-overseas-card-first.en.json:6 "The next screen is in Korean. We'll show you what to tap first." | |
| c-checkout-bank | Bank transfer selected | PARTIAL | Bug: BANK_TRANSFER maps to VIRTUAL_ACCOUNT (CS/payment/methods.ts:27-28), but virtual account is phase 2 (plan 1.3/관-11). No bank picker (KB…IBK) | #643 |
| c-kr-guide | Korean auth English guide | MISSING | No 4-step "what to tap" screen before the Korean PG window | #643 |
| c-kr-pg | Korean PG + help chip | MISSING | No English help chip over the PG | #643 |
| c-checkout-resume | Resume abandoned payment | PARTIAL | CS/checkout/ResumeBanner.tsx on home + SH/checkout/resume.tsx (re-checks stock/coupons/price). Copy "{amount} · waiting for payment" vs "coupon still applied"; no "Continue payment" that relaunches the PG | #643 |
| c-order-done | Order placed | PARTIAL | SH/checkout/success.tsx:56-76 green check, Paid amount, Ships by, receipt line, push card. Missing order number and the receipt email address; ship-by date is computed on the client | #654 |
| c-push-permission | Push permission (first order) | PARTIAL | No OS prompt at start (CS/notifications/pushRegistration.ts:45). The in-app card comes before the OS prompt (success.tsx:57-60). Not limited to the first order: shows after every order | #654 |
| c-pwa-a2hs | Add to Home Screen | PARTIAL | WB/components/AddToHomePrompt.tsx:23 from the 2nd visit (DONE). Missing the after-first-order trigger (no checkout on WB; the Expo web build has no prompt) and web push (none anywhere) | |
| c-email-receipt | Email receipt | DONE | BE/notify/api/EmailTemplateKey.java:14 ORDER_RECEIPT (content parity with prototype not checked) | |
| c-orders | Orders + status filter | PARTIAL | SH/orders/index.tsx:38-49 orderNo, status badge, date/amount. No status chips (All/Paid/Preparing/Shipped/Delivered/Cancelled); no row actions (Cancel, Details, Track, Confirm purchase, Problem with order, Refund details); no thumbnails | #649 |
| c-orders-empty | Orders empty | DONE | SH/orders/index.tsx:31-37 copy identical + Start shopping | |
| c-order-paid | Order paid (instant cancel) | PARTIAL | Instant mode CS/orders/status.ts:7-12; paidHint. Missing progress steps header, payment block (Visa •• 1234), seller chat link | #649 |
| c-cancel-sheet | Instant cancel sheet | PARTIAL | CS/orders/CancelSheet.tsx:12 four reasons in prototype order. Missing refund amount + "Coupon Returned (+7 days)" / points restore lines | #649 |
| c-cancel-done | Cancelled, overseas refund info | PARTIAL | CancelSheet done: time, cancel no., approval no., 3–10 days, certificate PDF, "Don't see the refund?". Raw key `c2.cancel.fxNote` (exchange-rate line) is shown as text: key missing from imported dictionaries. Coupon-returned line missing | |
| c-refund-missing | Refund not visible (3rd notice) | DONE | SH/orders/refund-missing.tsx steps, "Business day x of 10", help unlocks after 10 days, certificate | |
| c-order-preparing | Preparing (cancel request) | PARTIAL | Request mode CS/orders/status.ts:12. Raw key `c2.cancel.pendingHint` rendered (SH/orders/[id].tsx:103) | |
| c-cancel-requested | Cancel request sent / seller reply | PARTIAL | CancelSheet `c2.cancel.requestedTitle` / `requestedBody` render as raw keys: I18N/pending/c2-cancel-request-flow.en.json is not imported in CS/i18n/index.tsx. Seller outcomes (approved → refund, already shipped → return guidance) are not shown | |
| c-order-shipped | Order shipped | PARTIAL | [id].tsx:78 shows the raw `carrierCode` (not "CJ Logistics"); no copy button; no separate Shipping block | #647 |
| c-tracking | Tracking | PARTIAL | CS/shipping/OrderTimeline.tsx inline on order detail, not its own screen. Place names (EN + small KR) missing | #647 |
| c-order-delayed | Shipping delay notice | MISSING | No delay banner + chat shortcut on order detail; only the support "seller isn't responding" entry | #647 |
| c-order-soldout | Sold-out cancel refund | DONE | CS/orders/SoldOutNotice.tsx copy matches (refunded, coupon +days, points back, similar items); backend 7-day extension BE/promo/internal/PromoService.java:193 | |
| c-order-delivered | Delivered (confirm) | PARTIAL | [id].tsx:129-145 delivered date, auto-confirm date (7 days, 고-21), Confirm purchase, Problem with order. Confirm is an inline button, not the bottom bar | |
| c-confirm-sheet | Confirm purchase sheet | PARTIAL | CS/purchase/PurchaseConfirmButton.tsx: "After you confirm, exchanges and returns are not possible." + one points line. Prototype rows Text 100P / Photo 500P / OOTD 1,000P, which conflict with 관-02 (rate rule). Copy must follow the owner's rule | #596, #598 |
| c-claim-1 | Claim 1 item | DONE | CS/returns/ClaimQuestionnaire.tsx "Which item?" from SH/returns/new.tsx | |
| c-claim-2 | Claim 2 type | PARTIAL | CS/returns/claimSteps.ts:8 order Return, Exchange, Help vs prototype Exchange first; sub-lines (Different size or color…) not verified | |
| c-claim-3 | Claim 3 reason + cost | DONE | claimSteps.ts:31-33 buyer pays for size/changed mind, ₩6,000 (:6); 5 reasons incl. ARRIVED_LATE | |
| c-claim-4 | Claim 4 photos | PARTIAL | Photos are required for defective/wrong items (claimSteps.ts:41-42). But the step is skipped for other reasons (:46), so "Step n of 5" becomes "of 4"; the prototype always shows the step with optional photos + "Tell us more" | |
| c-claim-5 | Claim 5 desired outcome | DONE | ExchangeSizePicker + summary + "Send to seller" (SH/returns/new.tsx) | |
| c-claim-chat | Claim chat summary card | DONE | SH/returns/new.tsx:109 opens the thread with the summary (CS/returns/claimChat.ts) | |
| c-claim-approved | Seller approved, how to return | PARTIAL | CS/returns/ReturnAddressCard.tsx Korean address + fee on SH/returns/[id].tsx. Not a chat card; no How/By (pickup booking, deadline); no copy button for the pickup info (고-17) | |
| c-claim-rejected | Rejected → help from Kovil | DONE | CS/returns/ClaimRejectedPanel.tsx reason + "Get help from Kovil" + due date | |
| c-claim-admin | Kovil admin joins | DONE | CS/chat/ChatBubble.tsx adminLabel "Kovil" bubble | |
| c-refund-done | Refund complete | PARTIAL | CS/orders/RefundDoneNotice.tsx "Refund requested" + amount. Missing breakdown (item / return shipping / refunded / cancel no.), receipt PDF, line about reclaiming review/OOTD points | |
| c-exchange-shipped | Exchange item shipped | MISSING | No exchange waybill card in chat or order detail | #647 |
| c-chat-list | Chat list | DONE | SH/chat/index.tsx initial, last message, time, unread dot, "Kovil is contacting the seller" preview | |
| c-chat-empty | Chat empty | DONE | chat/index.tsx "No chats yet" + "Ask sellers anything in your language. We translate both ways." | |
| c-chat-room | Inquiry chat room | PARTIAL | SH/chat/[threadId].tsx translated bubbles, system line identical. Gaps: no pinned product card; no product → chat entry (product "Ask" goes to SH/qna/ask/[productId].tsx; threads are only created by claims); placeholder "Type a message" vs "Type in any language" | |
| c-chat-original | Bubble original | DONE | ChatBubble "See original" / "Hide original" / "Original" | |
| c-chat-photo | Photo attach | PARTIAL | Max 5 (CS/chat/buyerChat.ts:5) via the OS picker. No sheet with album grid, Camera button, "Send (n)" | |
| c-chat-delayed | Seller 24h no reply | PARTIAL | CS/chat/ChatRoomView.tsx:12 banner copy identical. Missing "Kovil support will reply here by <time>" | |
| c-community-guest | Community (guest) | PARTIAL | SH/(tabs)/community.tsx:7 guests read. Extra "Browsing as a guest" card; write → sign-in screen not sheet; no Reviews tab | |
| c-community | Community OOTD feed | PARTIAL | CS/community/CommunityFeed.tsx OOTD grid, PICK, likes. Tabs are only OOTD and Questions (prototype also has Reviews) | |
| c-community-q | Questions tab | DONE | CommunityFeed questions: topic chips, "{n} answers", Translated | |
| c-community-reviews | Reviews tab | MISSING | No community reviews feed | |
| c-post-guest | Post (guest) | PARTIAL | SH/community/post/[id].tsx:7 read; like/save/comment → sign-in screen (not sheet); no "Log in to comment" bar | |
| c-post | Post detail | DONE | CS/community/PostDetail.tsx photo, translated chip, Tagged items + Shop, comments, like/save (:42-48) | |
| c-comment-points | Comment points daily cap | DONE | CS/community/ootdRules.ts:10-25 earned / cap messages | |
| c-post-q | Question post | DONE | PostDetail "Translated from {lang}" | |
| c-write-ootd | Write OOTD | PARTIAL | CS/community/WritePost.tsx: ootdReward line, photo, tags (5). Missing optional height and the "Written in English · translated for readers" note | |
| c-tag-picker | Tag picker | DONE | CS/community/TagPicker.tsx copy identical | |
| c-post-done | OOTD posted + points | DONE | PostDetail `earned` toast "Posted! {points} added to your points" | |
| c-write-question | Write question | DONE | SH/community/write-question.tsx: topic + "Shown to everyone in their language…" | |
| c-review-write | Write review | PARTIAL | SH/review/[productId].tsx + CS/components/reviews/ReviewForm.tsx: rating, fit, height/weight opt-in, usual size. Gaps: no photo upload at all, so photo reviews are impossible; body optional with no 20-character counter; no points preview; button "Submit review" vs "Post review · +xP" | #598 |
| c-review-done | Review posted | MISSING | No points-earned screen with the OOTD prompt | |
| c-report-sheet | Report / block | DONE | CS/community/communityOptions.ts:7 five reasons incl. stolen photo; PostReportSheet block author | |
| c-my-posts | My posts | DONE | SH/my-posts.tsx + CS/community/MyPostCard.tsx earned, edit, delete | |
| c-delete-post | Delete post (points clawback) | DONE | MyPostCard deleteBodyPoints "You earned {points}P … {days} days ago…" | |
| c-my | My (member) | PARTIAL | CS/mypage/MyStats.tsx:31-49 Points/Coupons/Wishlist + status row (no counts). Menu (SH/(tabs)/profile.tsx:27-47): no "Orders" row; no survey band; no "Style quiz · Not done" row; extra rows not in prototype: Returns, Invite friends, Shops you follow, Inbox, Time deals, Fit profile, Help center, Settings, Seller mode, plus Newcomer kit / USIM (:10-11) | #649, #654 |
| c-my-guest | My (guest) | PARTIAL | profile.tsx:51-69 GuestSignupBand "Sign up, get 20% off" / Sign up vs card "Sign up · 20% off your first order" + "Save items, chat with sellers, earn points." + "Sign up or log in"; extra rows | |
| c-points | Points | PARTIAL | SH/points/index.tsx balance, how-to-earn rows. Extras with no source in any company file: "Earn {percent}% on purchases", spend cap, daily check-in, tier. Missing: "expires within 30 days" line, All/Earned/Used/Expired chips, Returned (−) rows | #649 |
| c-coupons | Coupon wallet | PARTIAL | CS/coupons/CouponWallet.tsx D-day, code entry, expiring notice. Missing Available n / Used / Expired chips and a Use button per coupon | #649 |
| c-notif | Notification inbox | DONE | SH/inbox.tsx + CS/inbox/InboxList.tsx icon + line + time, pink discount rate, mark all read | |
| c-notif-settings | Notification settings | PARTIAL | SH/settings/notifications.tsx. Raw keys `notify.kind.title` / `notify.kind.explain` (CS/notifications/KindRows.tsx), no `notify.kind.*` in imported dictionaries. Layout (service notices + topics + marketing channels) vs four toggles (Orders and shipping, Chat, Community, Deals) | |
| c-settings | Language & style | PARTIAL | SH/settings/index.tsx rows match (App language, Show prices in, Size system, Style survey, Budget). Title "Settings" vs "Language and style"; "Style survey" vs "Style quiz" | |
| c-account | Account & privacy | PARTIAL | SH/account/index.tsx: name + nationality only. Missing email + "Signed up with …", Korean phone, birth year, marketing checkbox, "Download my data" (it is in SH/settings/privacy.tsx); row "Leave the platform" vs "Delete account" | #656 |
| c-withdraw-blocked | Withdraw blocked | PARTIAL | SH/account/withdraw.tsx blocked counts for orders/claims. No list of the in-progress orders and no "View orders" button | #656 |
| c-withdraw | Withdraw confirm | PARTIAL | withdraw.tsx loss points/coupons + CS/privacy/DeleteAccountSection.tsx. Missing "Posts: Hidden" row, reason radios, "I understand…" checkbox, "Keep account" + red "Delete" pair (uses type-phrase + re-auth) | #656 |
| c-offline | Offline | PARTIAL | CS/network/NetworkBridge.tsx title matches; body "Connect to the internet and try again." vs "…Recently viewed items are still here."; no recently viewed grid. Expo web sw serves the cached home shell for every route (public/sw.js) | |
| c-error | Removed / hidden product | MISSING | Product not found shows "Could not load. Check your connection." + Retry (SH/product/[id].tsx:99-100), not "This item is no longer available" + See similar items | |

### Customer app + web/PWA: user stories

| ID | Requirement (<=12 words) | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| C-01 | Open shared link without install; add to home | PARTIAL | WB product page is view-only (no sign-up/buy); A2HS 2nd visit only; no web push | |
| C-02 | Device language auto, changeable | PARTIAL | Device preselect DONE (CS/i18n/index.tsx:172); 21 vs 6 languages; "menus stay English" conflict | |
| C-03 | Guest browsing | PARTIAL | Home/category/product/community readable; guest coupon band missing on home | |
| C-04 | Guest action → login → return | PARTIAL | returnTo works (AU/sign-in.tsx:9); bottom sheet only on search; elsewhere full screen | #816 |
| C-05 | Guest cart merges at login | DONE | CS/cart/CartProvider.tsx:11 mergeGuestCart; CartMergeNotice in app/_layout.tsx | |
| C-06 | Google · Kakao · Apple · email sign-up (고-02) | PARTIAL | Email DONE; social buttons render only when client IDs are configured (CS/auth/SocialSignIn.tsx:52-60): keys OWNER-BLOCKED; email-exists screen offers Kakao/email only | #816 |
| C-07 | Required/optional terms, translation + original | PARTIAL | Logic DONE (termsAgreement.ts); copy + overseas-transfer line gaps | |
| C-08 | Under 14 cannot sign up | DONE | CS/auth/validate.ts:47 + AgeBlock.tsx | |
| C-09 | Email verification | DONE | AU/verify-email.tsx link verify; resend 60 s (CS/auth/resendTimer.ts) | |
| C-10 | Email used by another method | PARTIAL | "Account found" lacks provider line and Google/Apple button | |
| C-11 | Password reset | DONE | ForgotPassword.tsx + ResetPassword.tsx | |
| C-12 | Style survey 4 steps | PARTIAL | Steps exist; size step lacks pants/height; progress label | #654 |
| C-13 | Survey-complete coupon | PARTIAL | done.tsx card; expiry/"Saved to coupons" missing; first-purchase coupon policy 관-01 | #596 |
| C-14 | Skipped survey → home + My card | PARTIAL | Home band only, copy differs; skip not recorded | #654 |
| C-15 | Push permission right after first order | PARTIAL | No start prompt (pushRegistration.ts:45); not first-order-only | #654 |
| C-16 | Recommendation feed | PARTIAL | 2 columns (CS/home/layout.ts:8) vs 3; section structure differs | #654 |
| C-17 | Discover slot | DONE | CS/components/tileBadge.ts:7 EXPLORATION → Discover badge | |
| C-18 | EN/KR search, typo fix | DONE | SH/search.tsx correctedFor/insteadOf | |
| C-19 | Filters | PARTIAL | Category filter sheet DONE; search filter lacks category + result count | |
| C-20 | No results → similar, ask community | DONE | CS/search/SearchEmptyResults.tsx | |
| C-21 | Wishlist + price-drop alert | PARTIAL | LikesList + inbox discount DONE; empty title, sold-out bar copy | |
| C-22 | Category main/sub, sort | DONE | CategoryHome.tsx:12; categoryQuery.ts:4-10 | |
| C-23 | Translated detail, original toggle | DONE | [id].tsx:178; WB chip page.tsx:77 | |
| C-24 | Translated detail images, original toggle | PARTIAL | translationView swaps images; no "See original image" control per image | |
| C-25 | My-country size + measurements, for reference | PARTIAL | sizeLabel + SizeChart (cm/inch); no US/KR table columns; Measured badge | #594 |
| C-26 | Colour name in my language + dot | PARTIAL | CS/catalog/colorName.ts names; no colour dots in option sheet | |
| C-27 | Cosmetics ingredients translated + original | MISSING | CosmeticsSection.tsx not mounted | |
| C-28 | Tagged OOTD and reviews | PARTIAL | Reviews DONE; TaggedOotd.tsx not mounted on product | |
| C-29 | Sold-out options not selectable | PARTIAL | VariantPicker/CartOptionSheet DONE; all-sold-out bar copy differs | |
| C-30 | Share link | PARTIAL | Copy link + OG DONE; preview card/targets; AASA placeholders (OWNER-BLOCKED) | |
| C-31 | Ask seller via product-card chat | PARTIAL | Chat exists for claims only; product Ask → Q&A, no pinned card | |
| C-32 | Seller reply translated, original | DONE | CS/chat/ChatBubble.tsx | |
| C-33 | Photo attachments | DONE | buyerChat.ts:5 (5 photos); claim photos claimSteps.ts:4 | |
| C-34 | 24h no reply → Kovil steps in | PARTIAL | Banner DONE (ChatRoomView.tsx:12); reply-by time missing | |
| C-35 | Multi-seller one payment | PARTIAL | Groups/progress DONE; sold-out blocks checkout; empty cart | #816 |
| C-36 | EN/KR address search | DONE | CS/address/AddressForm.tsx, address/search.ts | |
| C-37 | English name, phone rule (고-04) | DONE | Foreign number + warning per 고-04 (AddressForm phoneForeign); conflicts with prototype red error | |
| C-38 | Best coupon auto-selected | DONE | SH/checkout.tsx bestCombo; CouponSheet bestPicked | |
| C-39 | Points from 1,000P | DONE | CS/checkout/pointsMath.ts:2,23 | |
| C-40 | Final amount summary | DONE | SH/checkout.tsx subtotal/shipping/coupon/points/total | |
| C-41 | Overseas card KRW + 3DS, refund notice | PARTIAL | Notice DONE (PaymentNotice.tsx); no 3DS overlay; product "cards OK" row missing | |
| C-42 | Korean card / bank transfer English guide | PARTIAL | Korean-card line DONE; bank → VA bug; no guide/help chip | #643 |
| C-43 | Card decline reason + alternatives | PARTIAL | fail.tsx fixed message | #643, #687 |
| C-44 | Resume interrupted payment | PARTIAL | Banner + recheck DONE; no PG relaunch | #643 |
| C-45 | Order done screen, push, email | PARTIAL | success.tsx; order no./email missing; ORDER_RECEIPT DONE | |
| C-46 | Instant cancel after payment | PARTIAL | Logic DONE; raw key c2.cancel.fxNote; restore lines | #649 |
| C-47 | Cancel request after preparing | PARTIAL | Mode logic DONE (status.ts:12); requested/pending text renders raw keys | |
| C-48 | Waybill alert, tracking | PARTIAL | Raw carrier code; inline timeline; no place names | #647 |
| C-49 | Shipping delay notice, chat | MISSING | No delay banner | #647 |
| C-50 | Sold-out instant refund, coupon/points back | DONE | SoldOutNotice.tsx; PromoService.java:193 extension | |
| C-51 | Overseas refund time, period, certificate | PARTIAL | Cancel done + refund-missing + certificate DONE; fxNote raw key | |
| C-52 | Delivered, confirm purchase | DONE | PurchaseConfirmButton.tsx; [id].tsx:129-145 | |
| C-53 | Auto-confirm after 7 days | DONE | [id].tsx autoConfirmOn; 고-21 | |
| C-54 | Exchange questionnaire → chat | DONE | ClaimQuestionnaire + returns/new.tsx:109 | |
| C-55 | Change-of-mind return, buyer pays | DONE | claimSteps.ts:31-33 | |
| C-56 | Defect/wrong item photos required, seller pays | DONE | claimSteps.ts:41-42 | |
| C-57 | Return address/method in my language | PARTIAL | ReturnAddressCard; no pickup how/by, no copy button | |
| C-58 | Seller rejects → Kovil help | DONE | ClaimRejectedPanel.tsx; admin bubble | |
| C-59 | Refund complete notice | PARTIAL | RefundDoneNotice lacks breakdown/receipt | |
| C-60 | Review → points | PARTIAL | No photo upload; no done screen; points rule copy (관-02 vs prototype) | #596, #598 |
| C-61 | OOTD + bought-item tag → points | DONE | WritePost/TagPicker/ootdReward | |
| C-62 | Comment points daily cap | DONE | ootdRules.ts:10-25 | |
| C-63 | Like and save | DONE | PostDetail.tsx:42-48 | |
| C-64 | Questions, cross-language answers | DONE | CommunityFeed questions; PostDetail translatedFrom | |
| C-65 | Report and block | DONE | communityOptions.ts:7; PostReportSheet | |
| C-66 | Edit/delete posts, points clawback | DONE | MyPostCard.tsx | |
| C-67 | Order list status filter | PARTIAL | No chips; My has no Orders row | #649 |
| C-68 | Points balance, history, expiring | PARTIAL | No 30-day expiring line/filters; extra purchase-accrual/check-in/tier | #649 |
| C-69 | Coupon wallet, expiring soon | PARTIAL | D-day DONE; no status chips/Use | #649 |
| C-70 | Address book, default | DONE | SH/account/addresses.tsx | |
| C-71 | Per-type notification settings | PARTIAL | Raw keys notify.kind.*; structure differs | |
| C-72 | Change language and style | DONE | SH/settings/index.tsx + LanguageSheet | |
| C-73 | View/edit personal info | PARTIAL | Name/nationality only | #656 |
| C-74 | Withdraw (blocked if orders, loss notice) | PARTIAL | Blocked counts + loss DONE; list/reasons/checkbox | #656 |

### Customer app + web/PWA: flows / test-guide / design-fix / mockup-diff / improvement-report items

Numbering: FLOW-n = flows.csv customer flows in file order (1 link → first purchase, 2 first launch → search, 3 card fail → Korean card, 4 multi-seller cart, 5 instant cancel, 6 delivery → points, 7 size exchange, 8 reject → mediation, 9 sold-out refund, 10 chat → 24h, 11 seller onboarding (ends c-product), 12 confirm → waybill (ends c-order-shipped)). TG-P.n = test guide "problems to fix" n; TG-B.n = test guide "found on real screens" n; TG-S.Cxx = test guide checklist story line. DF = design-fix request item IDs as printed. MD-n = mockup-vs-app UX table row n (1–11). IR = improvement report item IDs.

| Source | Item | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| FLOW-1 | Link → sign-up → first purchase (17 steps) | PARTIAL | Blocked at step 1–2 on web: WB product has no buy/login. On app: login sheet (2), quiz (6–9), 3DS overlay (14) gaps; push not first-order-only (16); A2HS after order (17) missing | #654, #816 |
| FLOW-2 | First launch → guest browse → search (14) | PARTIAL | Steps 1–9 work; c-product tabs (10–14): OOTD tab missing, size/reviews not tabs | |
| FLOW-3 | Overseas fail → Korean card (7) | PARTIAL | Step 3 fixed message; steps 5–6 (guide, help chip) missing | #643 |
| FLOW-4 | Multi-seller cart → coupon/points → pay (11) | PARTIAL | Works except sold-out line blocks checkout (step 1) and 3DS overlay (10) | |
| FLOW-5 | Instant cancel + overseas refund notice (5) | PARTIAL | Step 1 no status chips; step 4 raw key c2.cancel.fxNote | #649 |
| FLOW-6 | Delivery → confirm → review/OOTD points (10) | PARTIAL | Step 2 tracking inline; step 5 no photo review; step 6 review-done missing | #647 |
| FLOW-7 | Size exchange claim (9) | PARTIAL | Steps 1–7 DONE; step 8 address card not in chat, no copy; step 9 exchange waybill card missing | #647 |
| FLOW-8 | Seller reject → Kovil mediation → refund (customer steps 1,2,6) | PARTIAL | Steps 1–2 DONE; step 6 refund breakdown missing | |
| FLOW-9 | Sold-out → instant refund (customer steps 3,4) | DONE | Inbox + SoldOutNotice.tsx | |
| FLOW-10 | Chat → 24h → admin (customer steps 1,2,3,5) | PARTIAL | Step 1→2 broken: product Ask opens Q&A, not chat | |
| FLOW-11 | Seller registration → instant listing (step 13 c-product) | PARTIAL | c-product PARTIAL (see screens) | |
| FLOW-12 | Invoice → shipped (step 6 c-order-shipped) | PARTIAL | Raw carrier code on order detail | #647 |
| TG-P.1 | Logged-in cart/order 500 (UUID sub parse) | DONE | BE/auth/internal/SubjectPrincipalConverter.java:38-41 maps public UUID → internal id before Actor.java:18 | |
| TG-P.3 | Cancel after preparing must be a request | PARTIAL | Client mode DONE (CS/orders/status.ts:7-12); request copy shows raw keys | |
| TG-P.6 | Order headline status stays SHIPPED | PARTIAL | List shows `order.status.${status}` from the server; not re-verified that the confirmed/refunded headline updates (backend) | |
| TG-B.1 | Bottom tabs not tappable (expo-router 58) | DONE | SH/(tabs)/_layout.tsx uses Tabs + flat LiquidTabBar (packages/ui/src/icons/LiquidTabBar.tsx:16); 5 tabs, cart hidden (href:null) | |
| TG-B.2 | Guest home feed fails (/v1/feed/home not public) | DONE | BE/auth/internal/SecurityConfig.java:86 | |
| TG-B.8 | Refresh logs out on web | DONE | CS/session/refreshStore.ts:5-8 localStorage refresh token | |
| TG-B.10 | Untranslated keys visible | PARTIAL | languageFirst.*, payment.method.koreanCard, pdp.* now present; still raw: c2.cancel.fxNote/pendingHint/requestedTitle/requestedBody (c2-cancel-request-flow.en.json not imported), notify.kind.title/explain. No CI check that customer keys exist in en (DF P0-1 asks for one) | |
| TG-B.11 | No feedback on add to cart | DONE | SH/product/[id].tsx:121,255 toast + View cart | |
| TG-S.C04 | Guest buy → login → return | PARTIAL | See C-04 | #816 |
| TG-S.C06 | Google/Apple sign-up absent | OWNER-BLOCKED | Code present (SocialSignIn.tsx); needs Google/Apple/Kakao client IDs | |
| TG-S.C38 | Auto-select best coupon | DONE | checkout bestCombo | |
| TG-S.C39 | Points from 1,000P | DONE | pointsMath.ts | |
| TG-S.C41 | Overseas refund notice before pay | DONE | PaymentNotice.tsx (3DS overlay still PARTIAL, see c-pay-3ds) | |
| TG-S.C43 | Decline reason + alternatives | PARTIAL | fail.tsx | #643, #687 |
| TG-S.C47 | Request cancel after preparing | PARTIAL | Raw keys | |
| TG-S.C50 | Sold-out refund + coupon 7-day extension | DONE | PromoService.java:193 + SoldOutNotice | |
| TG-S.C51 | Overseas refund timing/receipt | PARTIAL | fxNote raw key | |
| TG-S.C57 | Return address/method in my language | PARTIAL | See C-57 | |
| TG-S.C58 | Get help from Kovil button | DONE | ClaimRejectedPanel.tsx | |
| TG-S.C60 | Review → points connected | PARTIAL | No photo upload; rule per 관-02 not on main | #596, #598 |
| TG-S.C74 | Account deletion | PARTIAL | SH/account/withdraw.tsx exists; see C-74 | #656 |
| DF P0-1 | No raw i18n keys; CI check for missing en keys | PARTIAL | See TG-B.10; no build check found | |
| DF P0-2 | No interstitial ad before language | DONE | CS/launchAd/ removed on main | |
| DF P0-3 | Fonts actually loaded; logo as image | PARTIAL | Native loads Pretendard (app/_layout.tsx:23, CS/fonts.ts); web passes `{}` to useFonts and relies on CS/webFontFaces.ts (not verified in browser) | |
| DF P0-4 | BEST black/white, NEW pink | DONE | CS/product/ProductBadges.tsx, components/tileBadge.ts (not checked visually) | |
| DF P0-5 | Flat tab bar, pink count badge | DONE | LiquidTabBar.tsx:16 flat; tabs Home · Category · Community · Chat · My | |
| DF P0-6/7 | No empty banner/grey circles; photos only | PARTIAL | HeroCarousel uses a text tagline fallback (CS/home/HeroCarousel.tsx) instead of hiding | |
| DF P0-8 | Session survives refresh | DONE | refreshStore.ts | |
| DF P1-1 | Bottom bar heart(count) · Ask · black Buy now | PARTIAL | StickyBuyBar DONE; heart count missing; extra body Add to cart | |
| DF P1-2 | Buy now → option sheet with Add to cart + Buy now | MISSING | Buy now goes straight to checkout ([id].tsx:127-131); sheet has only Done | |
| DF P1-3 | Added-to-cart toast; header share + cart(count) | PARTIAL | Toast DONE; header has no cart icon | |
| DF P1-4 | PDP order seller›chip→title→rating→price→US$→size; seller info collapsed bottom | PARTIAL | See c-product (3)(4)(5)(6) | #594, #687 |
| DF P1-5 | Full-width 3:4 photos, header not on photo | PARTIAL | Square, padded gallery; back/share in Glass circles | |
| DF P1-6 | Overseas card default first, coupon/points rows, pink Pay | PARTIAL | Order DONE; phase-2 methods shown | #643 |
| DF P1-7 | Login bottom sheet + 20% headline, hide unconfigured social | PARTIAL | Social hidden when unconfigured DONE; sheet only on search | #816 |
| DF P1-8 | Quiz pink progress, Skip, coupon card | PARTIAL | Skip DONE; progress label/bar differ | #654 |
| DF P2-1 | Home order logo→banner→circles→quiz band→Picked 3-col | PARTIAL | Order differs (band above hero), 2 columns; Newcomer/USIM moved to My (DONE) | #654 |
| DF P2-2 | Cart per-seller groups, checkboxes, 3:4 photos, progress, sticky total | PARTIAL | Groups/progress DONE; thumbnails 3:4 not verified | |
| DF P2-3 | My: 3 counts + order status row + menu | PARTIAL | Row exists without counts; menu differs | |
| DF P2-4 | Flat white tab bar, 5 tabs, pink chat dot | DONE | (tabs)/_layout.tsx | |
| DF P2-5 | Inner screens centred 17/700 title + back | PARTIAL | Many screens use LargeTitle/left title (SH/orders/index.tsx:30, inbox.tsx:28) | |
| DF P3 | No shadow/glass; pills only for chips; pink ≤10% | PARTIAL | Native: no blur/shadow found in CS or packages/ui (names Glass*/kind="glass" remain but are flat). Web: WB/app/globals.css:114-125,178 shadows + backdrop blur | |
| MD-3 | Checkout: overseas default + refund notice + points | PARTIAL | Bank→VA bug; phase-2 methods | #643 |
| MD-4 | PDP trust items: chip, US$, my size, cards-OK row | PARTIAL | Chip + size DONE; US$ and cards-OK row missing | #687 |
| MD-6 | Login as sheet with 20% | PARTIAL | See c-login-sheet | #816 |
| MD-9 | Tabs Home·Category·Community·Chat·My | DONE | (tabs)/_layout.tsx | |
| MD-10 | My counts + status row | PARTIAL | See c-my | |
| MD-11 | Login kept on refresh | DONE | refreshStore.ts | |
| IR 고-01 | Overseas/visitor notice only at payment step | DONE | Notices live in checkout (PaymentNotice.tsx) | |
| IR 고-02 | Kakao login, order Google, Kakao, Apple, Email | PARTIAL | Kakao present (AU/kakao.tsx); button order not verified on main; #816 keeps the stated order | #816 |
| IR 고-03 | Store in English, translate on first view | PARTIAL | Client shows translated/original; server storage rule not in customer scope | |
| IR 고-04 | Foreign number + warning + recipient | DONE | AddressForm countryCode/phoneForeign/recipient | |
| IR 고-05 | English address search + numeric dong/ho | DONE | AddressForm detailNumbersOnly; address/search.ts | |
| IR 고-06 | Korean delivery-memo chips + entrance code | DONE | CS/checkout/DeliveryMemoBlock.tsx | |
| IR 고-07 | Bank-app line above Pay; reason "didn't get code" | PARTIAL | bankAppNotice line DONE (SH/checkout.tsx); fail reasons missing | #643, #687 |
| IR 고-08 | Size table + measurements when present | PARTIAL | SizeChart exists; "Measured" badge/basis note missing | #594 |
| IR 고-11 | 0-review products show measurements/model info high | MISSING | — | #594 |
| IR 고-13 | My › Help + Chat with Kovil + contacts | DONE | SH/support/index.tsx helpTitle, openNew "Chat with Kovil", customer center | |
| IR 고-14 | Coupon max discount only | DONE | done.tsx couponTerms "up to {cap}"; CouponWallet | |
| IR 고-15 | Cosmetics + checkout "opened can't be returned" | MISSING | Neither place | #687 (detail only) |
| IR 고-16 | KRW + customer currency + USD (tile 2 lines, detail 3) | MISSING | Detail shows only "Charged in KRW" ([id].tsx:180) | #687 |
| IR 고-17 | Pickup info copy button; return fee from refund | PARTIAL | Fee deducted in quote (SH/returns/new.tsx quoteShipping); no copy button | |
| IR 고-18 | Help "seller isn't responding" | DONE | SH/orders/[id].tsx support.sellerSilent | |
| IR 고-19 | Pro-rata refund line on refund screen | DONE | SH/returns/new.tsx refundProRata | |
| IR 고-20 | English Alimtalk else email + install guide | PARTIAL | Backend/notify scope; customer email fallback note in notification settings only | |
| IR 고-21 | Auto-confirm 7 days | DONE | autoConfirmOn | |
| IR 공-01 | Fit rating separate from stars | DONE | ReviewForm fitQuestion; FitBar | |
| IR 공-04 | Review report reason "someone else's photo" + clawback | PARTIAL | Community has STOLEN_PHOTO (communityOptions.ts:7); review ReportSheet reasons lack it (CS/components/reviews/ReportSheet.tsx:9) | #598 |
| IR 관-08 | Seller info collapsed at PDP bottom; intermediary line at checkout | PARTIAL | Checkout line DONE (mailOrderIntermediary); PDP block not collapsed/bottom | #594 |
| IR 관-02 | Review points 5%, max 1,000P, text-only <₩10k | MISSING | Main copy still fixed 100P/500P (PurchaseConfirmButton reviewPoints) | #596, #598 |

### Customer app + web/PWA: newest company files vs repo docs

- docs/design/company/prototype-screens.md and user-stories.md match screens.csv / user-stories.csv IDs exactly (126 c- screens, 74 C- stories). But they carry the prototype's fixed points (100/500/1,000), Google/Apple-only login and Korean-phone-required rule, and they do not record that improvement report decisions 관-02, 고-02 and 고-04 override those screens.
- docs/spec/service-plan-v2.md has a "Superseded by improvement report" banner (line 9) but its body tables (2.14 points, 2.15 PWA) still read as the plan-v2 rules. Treat the improvement report as the newer source.
- docs/spec/mvp-coverage.md is stale: the test guide quotes it as 5 done / 93 partial / 35 missing, and many of those rows have since changed on main (e.g., C-57/C-74 now exist as PARTIAL).
- The code comment in CS/i18n/resolve.ts:17 ("First visit … never the device locale", ADR-029) contradicts both the company spec (c-lang-first preselects the device language) and the actual code (CS/i18n/index.tsx:173 uses the device locale). The company file wins; the comment and ADR text are stale.
- ADR-029 lists 21 locales for the customer app. The prototype shows 6 languages and says menus stay English. No company decision covers this; the owner must confirm.
- ADR-051 (bank transfer = ACCOUNT_TRANSFER) is right per the company files (virtual account is phase 2), but main's CS/payment/methods.ts:27-28 still maps bank transfer to VIRTUAL_ACCOUNT.

### Customer app + web/PWA: open PR verdicts

| PR | Verdict | Why (one line) |
|---|---|---|
| #816 | STILL-NEEDED | Cart empty state (Keep shopping + recently viewed) and sign-in chrome are not on main. Partial only: the login bottom sheet with the 20% headline is still missing |
| #687 | STILL-NEEDED | 고-16 three-currency prices and 고-15 notice are missing on main. Overlaps #643 on checkout/fail.tsx; migration V10374 is below main's max V10392, so it must be renumbered |
| #656 | STILL-NEEDED | C-73 sign-up method/phone and C-74 blocker list are missing on main (account shows name/nationality only). Migration V10396 is fine today; recheck before merge |
| #654 | STILL-NEEDED | Survey skip record + My card, 3-column feed and first-order-only push are missing. "No OS prompt at sign-in" is already merged-equivalent (pushRegistration.ts:45). V10371 must be renumbered |
| #649 | STILL-NEEDED | Order status chips, points 30-day expiring, coupon wallet status are missing. V10370 must be renumbered |
| #647 | STILL-NEEDED | Tracking screen with place names, delay notice (C-49) and exchange waybill (c-exchange-shipped) are missing on main. Check its migration number before merge |
| #643 | STILL-NEEDED | Fixes the bank→VA mapping bug, Korean-card guide, fail reasons and PG resume. Must be reconciled with #687 (both edit fail.tsx) |
| #598 | STILL-NEEDED | Rate-based review points match improvement report 관-02 and the review "someone else's photo" reason (공-04) is missing on main. It conflicts with the prototype's fixed-point copy (owner to confirm) and duplicates #596's review-points change. V10386 must be renumbered |
| #596 | STILL-NEEDED | Benefits policy (관-01/관-02) is not on main. It overlaps #598 (both rewrite review points), so land one and rebase the other. V10387/V10388 must be renumbered |
| #594 | STILL-NEEDED | Collapsed seller-info row (관-08), Measured badge (고-08), zero-review specs (고-11) are not on main. V10384 must be renumbered |

### Customer app + web/PWA: prioritised work list

- P0 — Customer app — import I18N/pending/c2-cancel-request-flow.en.json (+ko) and add the `notify.kind.*` keys. Cancel-request, cancel-done FX line and notification settings currently show raw keys (C-46, C-47, C-51, C-71, TG-B.10)
- P0 — Customer app — add a CI check that every literal and template `t()` key used in apps/customer resolves in the imported en dictionaries (DF P0-1)
- P0 — Customer app — fix bank transfer mapping to ACCOUNT_TRANSFER with a bank picker. Bank transfer currently creates a phase-2 virtual account (c-checkout-bank, C-42) [PR #643]
- P0 — Customer app — password rule mismatch: label says 8+ but validation needs 10. Align to the spec (8+ characters, letters + numbers) or fix the label; owner to pick (c-email-signup, C-09)
- P0 — Web/PWA — make the shared-link product page able to sign up, add to cart and buy (or route share links to the Expo web build), per plan 2.15 (c-pwa-product, C-01, FLOW-1)
- P0 — Customer app — review form needs photo upload, a 20-character minimum and a points preview. Photo reviews are impossible today (c-review-write, C-60) [PR #598]
- P1 — Customer app — product detail rebuild per DF P1-1..P1-5: full-width 3:4 gallery, Details/Size/Reviews/OOTD/Q&A tabs, rating row, info table (cards OK, shipping, points), Buy now → option sheet with Add to cart + Buy now, header cart count, seller info collapsed at bottom (c-product, c-option, C-23..C-29) [PR #594, #687]
- P1 — Customer app — mount TaggedOotd (OOTD tab) and CosmeticsSection (Ingredients) + 고-15 notice on detail and checkout (c-product-ootd, c-product-beauty, C-27, C-28) [PR #687]
- P1 — Customer app — login bottom sheet for all guest actions (heart, chat, buy, write, checkout) with the 20% headline and Google/Kakao/Apple/Email (c-login-sheet, C-04, C-06) [PR #816]
- P1 — Customer app — product "Ask" must open a chat thread with the product card pinned; placeholder "Type in any language" (c-chat-room, C-31, FLOW-10)
- P1 — Customer app — Korean-card English guide, PG help chip, translated decline reasons + alternatives, resume relaunch (c-kr-guide, c-kr-pg, c-pay-fail, c-checkout-resume, C-42..C-44) [PR #643, #687]
- P1 — Customer app — order list status chips + row actions; order detail progress header, payment block, carrier name, tracking screen with place names, delay banner, exchange waybill card (c-orders, c-order-*, c-tracking, c-order-delayed, c-exchange-shipped, C-48, C-49, C-67) [PR #649, #647]
- P1 — Customer app — home: 3-column "Picked for you", photo banner "1 / 12", Trending OOTD row, guest coupon band, quiz band copy "Finish style quiz, get 20% off", search placeholder (c-home, c-home-guest, c-home-skip, C-14, C-16) [PR #654]
- P1 — Customer app — first-order-only push offer; order number + receipt email on order done (c-order-done, c-push-permission, C-15, C-45) [PR #654]
- P1 — Customer app — review points rule per 관-02 and update all points copy (confirm sheet, checkout earn line, points screen). Remove purchase-accrual %, check-in and tier from the points screen unless the owner wants them (C-60, C-68) [PR #596, #598]
- P1 — Customer app — account screen fields (email + method, phone, birth year, marketing), withdraw blocked list + View orders, withdraw reasons + checkbox + Keep/Delete (c-account, c-withdraw*, C-73, C-74) [PR #656]
- P1 — Customer app — community Reviews tab; review-done screen with OOTD prompt; refund-done breakdown + receipt (c-community-reviews, c-review-done, c-refund-done, C-59, C-60)
- P1 — Customer app — removed-product error screen "This item is no longer available" + See similar items (c-error)
- P1 — Customer app — cart: sold-out lines auto-unchecked instead of blocking checkout; Coupon (estimated) line; guest band + "Log in and checkout"; empty cart recently viewed (c-cart, c-cart-guest, c-cart-empty, C-35) [PR #816]
- P1 — Customer app — 3-currency price lines per 고-16 (C-41) [PR #687]
- P1 — Web/PWA — remove `.k-glass` shadows and backdrop blur and the blurred sticky header (WB/app/globals.css:114-125,178) per DF P3
- P1 — Web/PWA — A2HS after first order + web push for installed PWA; email fallback otherwise (c-pwa-a2hs, C-01, C-15)
- P1 — Customer app — hide phase-2 payment methods (easy pay, virtual account) in MVP checkout (c-checkout, plan 1.3)
- P2 — Customer app — first-run language list (6 languages + "Detected from your phone", radio style) and the "menus stay English" policy: owner decision needed (c-lang-first, C-02)
- P2 — Customer app — copy alignment: terms ("Almost done", overseas-transfer line, "Agree and continue"), quiz progress "n / 4" + pink bar, quiz size pants/height, quiz done expiry line, merge toast with name/count, wishlist empty title, sold-out bar copy, settings title, notification settings 4-toggle layout, My menu (Orders row, quiz row, drop extra rows) (c-terms, c-quiz-*, c-home-back, c-wishlist-empty, c-product-soldout, c-settings, c-notif-settings, c-my, c-my-guest)
- P2 — Customer app — claim flow: Exchange first, always show the photos step (optional) so "of 5" is stable; approved card in chat with pickup how/by + copy button (c-claim-2, c-claim-4, c-claim-approved, C-57, 고-17)
- P2 — Customer app — search filter sheet with category + result count; coupon sheet unusable reasons; coupon wallet status chips + Use; points chips + 30-day expiring line (c-filter-sheet, c-coupon-sheet, c-coupons, c-points) [PR #649]
- P2 — Customer app — chat photo sheet (album grid, Camera, Send (n)); 24h banner reply-by time; offline screen copy + recently viewed (c-chat-photo, c-chat-delayed, c-offline)
- P2 — Customer app — share sheet preview card + targets; real AASA/assetlinks for one-link routing (OWNER-BLOCKED: app IDs) (c-share, C-30)

---

## Part 2 — Seller (PC web + seller mode in app)

_Coverage audit v2: Seller (origin/main 3878fde4a, 2026-12-13)_

Scope: company files only the company file set. Rows inherited from the old cov-seller.md that came
only from repo docs (SC-*, SP-*, S2-*, S3-*, P2-*) are dropped per owner clarification.

Path prefixes (repo root):
- SA = apps/seller/src (PC seller center, Vite)
- C = apps/customer/src (KOVIL app; seller mode in C/seller)
- CA = apps/customer/app/(seller)
- B = backend/kovil-app/src/main/java/com/kovil
- MIG = backend/kovil-app/src/main/resources/db/migration (main max = V10392)
- L = packages/i18n/locales (shared dictionaries; SA reads the `sellerCenter.*` subtree)
- P = zip1/kovil-mvp-prototype (js/seller.js, js/core.js SNAV)

Where: PC = SA, APP = seller mode in C, BOTH = both. When the two surfaces differ, the Status cell gives both (`PC: x / APP: y`).

Cross-cutting facts (cited below instead of repeating):
- X1 role gate APP: CA/_layout.tsx:11-16 (no SELLER role -> redirect to profile; applicants may open onboarding/status
  and payout-account only). Profile entry for seller mode only when SELLER: apps/customer/app/(shop)/(tabs)/profile.tsx:42-43.
  A customer who is not a seller has NO entry point to apply in the app (OnboardingWizard is reachable only by URL).
- X2 role gate PC: SA/router.tsx:25-35 + SA/session.ts:37-38 (no session -> /login, non-SELLER -> /apply/status).
- X3 PC language: Korean default, SA/i18n.tsx:10-12 (DONE). APP seller mode follows the app locale (English default);
  prototype seller screens are Korean (README: seller center Korean). No forced ko in C/seller/shell.
- X4 PC sidebar: SA/ui/SellerShell.tsx:11-19 matches P SNAV order/icons (오늘 할 일, 상품, 주문·배송, 채팅·클레임,
  매출·정산, 스토어 설정, 공지), but 상품 and 공지 go to `/soon/*` placeholder (SA/screens/Placeholder.tsx). Badges: no
  `today` badge; `orders` badge uses invoiceMissing (SA/todayRules.ts:33-36) while the prototype badge is new orders.
  Sidebar foot shows user name + language/sign-out instead of "store name / 대표 · name" (P core.js:117).
  Layout is fixed `grid-cols-[220px_1fr]` (SellerShell.tsx:43): not responsive.
- X5 PC dashboard endpoint: SA/api.ts:106-107 calls GET /v1/seller/dashboard/summary which does NOT exist on main
  (only B/console/api/AdminDashboardController.java). Today screen and sidebar badges always fail. Backend in PR #756.
- X6 APP nav: C/seller/shell/nav.ts:21-71 has 6 groups/19 items (extra: dashboard twice, integration, coupons, qna,
  reviews, payout-account, money/status), not the prototype's 7 flat items; nav item path "" routes to `/(seller)`
  (C/seller/shell/SellerSidebar.tsx:23) but there is no CA/index.tsx -> unmatched route.
- X7 APP visual: seller screens use GlassCard / `kind="glass"` buttons (e.g. C/seller/screens/index.tsx:1,18,
  C/seller/wizard/OnboardingWizard.tsx:68) against the no-glass rule.
- X8 Staff authority: invitations exist (B/rbac/api/SellerStaffController.java; SA/store/StaffScreen.tsx;
  C/seller/screens/staff/index.tsx) but SellerAccessGuard is used only by B/solution/internal/SolutionIntegrationService.java;
  orders/products/settlement controllers resolve the caller's own userId (B/order/api/SellerOrderController.java:103,111),
  so a staff member cannot act for the store, and neither client hides menus by role (plan 2.7 permission column).

### Seller: screens

| Screen ID | Name (short English) | Where | Status | Evidence or exact gap | PR |
|---|---|---|---|---|---|
| s-apply | Seller application form | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/onboarding/ApplyScreen.tsx:75-114: no 4-step stepper (사업자 정보/담당자·정산/서류 업로드/제출); has extra 사업자 유형 + 사업장 주소; lacks 담당자 휴대폰 + 담당자 이메일 (single "담당자 연락처"), 정산 계좌, 사용 중인 통합 관리 솔루션 select, 사업자등록번호 확인 button, 임시 저장; documents not on the form (only after submit on status screen, SA/onboarding/DocumentUploadPanel.tsx) and no 통장 사본 slot (L ko sellerCenter.apply.documents.slot has 2 slots); header lacks 입점 문의 e-mail. Upload is broken for real applicants: B/media/internal/MediaPolicy.java:55-58 requires SELLER role for SELLER_DOC and :63 allows only jpeg/png/webp (UI promises PDF). APP C/seller/wizard/OnboardingWizard.tsx:66-101 same field gaps + no entry point (X1) + same upload 403 | #806 |
| s-apply-done | Submitted, under review | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/onboarding/ApplyStatusScreen.tsx:69-74 title + 접수일 + 접수번호 OK; body omits "알림톡과 이메일" (L sellerCenter.apply.pendingBody), no 담당자 row. APP status card C/seller/screens/money/status.tsx (not prototype layout, English by default) | — |
| s-apply-rejected | Rejected for missing docs, reapply | BOTH | PC: PARTIAL / APP: PARTIAL | PC ApplyStatusScreen.tsx:46-50 shows one reviewNote + "다시 신청하기" (prototype "재신청하기"); no per-document red line, no per-slot 다시 올리기, reapply opens an empty form. APP C/seller/wizard/RejectionNotice.tsx reason only; no per-document reason (admin has no per-doc refuse) | #652 |
| s-approved | Approved, agree seller terms, first login | BOTH | PC: OPEN-PR / APP: OPEN-PR | Main has no terms endpoint/screen; PC ApplyStatusScreen.tsx:58-62 says terms screen not ready (L sellerCenter.apply.approvedBody). Needs 3 required rows (판매자 이용약관; 수수료 고지 3% + 3.4/2.2/1.5%; 개인정보 처리 위탁) + 1 optional + 동의하고 시작하기 -> Today | #813 + #818 (PC); #652 (APP, rebase on #813) |
| s-today | Today's tasks (home) | BOTH | PC: OPEN-PR / APP: PARTIAL | PC SA/screens/Today.tsx: endpoint missing (X5) -> always "정보를 불러오지 못했어요"; 6 cards (SA/todayRules.ts:14-21) without 삭제된 상품 (red); cards are not links and have no sub-line (주문 확인 대기, 내일 마감, 가장 오래된 19시간, 교환 1 · 반품 1, 사유 확인); subtitle is the date only, not "처리할 일 N건"; 발송 기한 임박 table and 알림 list hard-coded empty (Today.tsx:39-46). APP C/seller/dashboard/logic.ts:104-130 four tiles (newOrders, invoiceMissing, questions, lowStock) instead of the 7; no deadline table, no warning/fee/deletion alerts; raw key `sellerDash.sales.title` shown (C/seller/dashboard/SalesChart.tsx:18, key absent in L en/ko); home nav route broken (X6) | #756 (PC counts; still no deleted count, no due list), #658 (wrong surface), #660 (APP alerts) |
| s-today-mobile | Today's tasks on phone browser | BOTH | PC: MISSING / APP: PARTIAL | PC not responsive (X4): no card-list layout at phone width, no "Seller" mobile header. APP is mobile-native but tiles/cards differ (see s-today); no order card with 송장 입력 / chat card with 답장 | #658 (apps/web, wrong surface) |
| s-alimtalk | AlimTalk (new order / deadline / deletion / admin joined) | BOTH (backend) | PARTIAL | New order: B/notify/internal/SellerNewOrderListener.java (template SELLER_NEW_ORDER). Deletion: B/notify/internal/ProductTakedownNotifications.java. Missing: 발송 기한 D-1 message, 관리자 채팅 참여 message. Kakao sender/template registration OWNER-BLOCKED | #627 (deadline), #660 (admin joined) |
| s-products | Product list, inline stock/price | BOTH | PC: OPEN-PR / APP: PARTIAL | PC sidebar 상품 -> placeholder (X4). APP C/seller/screens/products/index.tsx:68-93 + listView.ts:18-19 tabs 전체/판매중/품절/판매중지/삭제됨 and inline edit (InlineEditCell.tsx), search, category, download: no tab counts, no row checkboxes + 선택 판매중지/선택 품절 footer, no "변경은 바로 저장돼요" | #777 |
| s-reg-1 | Registration 1: basic info (Korean only) | BOTH | PC: OPEN-PR / APP: PARTIAL | PC none on main. APP C/seller/registration/registrationSteps.ts:30-90 has 9 steps (basics, categoryBrand, photos, options, sizeMeasure, imageTranslation, translationPreview, cosmetic, exposure) vs prototype 6 (기본 정보, 옵션·사이즈, 실측, 이미지, 번역 확인, 노출 정보); step 1 lacks per-product 발송 기한 and 배송비 selects; no 임시 저장 | #801 |
| s-reg-2 | Registration 2: KR size -> conversion, standard colours | BOTH | PC: OPEN-PR / APP: DONE | APP C/seller/registration/SizeMeasureRegStep.tsx, registrationSteps.ts (colour linking errors); B/catalog/internal/ColorStandard.java. Order differs (options step separate) | #801 (PC; verify standard-colour linking + conversion preview are in it) |
| s-reg-3 | Registration 3: measurements (required, error) | BOTH | PC: OPEN-PR / APP: DONE (spec conflict) | APP SizeMeasureRegStep.tsx; B/catalog/internal/ProductDraftValidator.java:139-155 requires chest/length/shoulder/sleeve. Conflicts with improvement report 판-02 (measurements optional; required = price, options, main photo) | #801 |
| s-reg-4 | Registration 4: image original/translation side by side | BOTH | PC: OPEN-PR / APP: DONE | APP C/seller/registration/ImageTranslationRegStep.tsx -> B/catalog/api/SellerTranslationController.java:51; "번역 안 함" per image not verified | #803 (PC step 4 is image upload only) |
| s-reg-5 | Registration 5: translation preview, edit name | BOTH | PC: OPEN-PR (conflicting) / APP: DONE | APP C/seller/registration/TranslationPreviewRegStep.tsx -> SellerTranslationController.java:33,41 (English override wins). PC #803 step 5 edits the Korean title, not the English override | #803 (needs rework) |
| s-reg-6 | Registration 6: exposure info | BOTH | PC: OPEN-PR (conflicting) / APP: DONE | APP C/seller/registration/ExposureRegStep.tsx (style/season/target/body/material/tags). PC #803 step 6 = price, compare-at, fit, origin: not the prototype chips; compare-at (정가) contradicts s-discount "직전 판매가 고정" | #803 (needs rework) |
| s-reg-done | Result: auto-check pass / fail | BOTH | PC: OPEN-PR / APP: DONE | APP C/seller/registration/RegistrationDone.tsx, RegistrationRejected.tsx; B/catalog/internal/ProductAutoApproval.java | #803 (SubmittedScreen) |
| s-reg-cosmetic | Cosmetics required fields | BOTH | PC: OPEN-PR / APP: PARTIAL | APP C/seller/registration/CosmeticRegStep.tsx; B/catalog/internal/RequiredLabelRule.java:10. Missing 판-12 "minimum remaining shelf life" field | #801 (LabellingStep), #595 |
| s-discount | Period discount | BOTH | PC: OPEN-PR / APP: PARTIAL | APP C/seller/screens/products/discount.tsx (rate, period, pre-discount price, seller-borne note). Discount price not floored to 10 KRW (B/promo/internal/PeriodDiscountRules.java:33-35 -> 64,400 x 18% = 52,808, prototype ₩52,800) | #777 (PC), #774 |
| s-deleted | Deleted by admin, reason | BOTH | PC: OPEN-PR / APP: DONE | APP C/seller/screens/products/deleted.tsx (reason, memo, in-flight orders note, 고쳐서 다시 등록) | #777 |
| s-orders | Order list, order confirm | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/screens/OrderList.tsx + SA/ui/OrderTabs.tsx:7: tabs lack counts and the 취소·품절 tab; no 최근 7일 filter or search; columns lack 결제수단, 구매자, 발송 기한 and show 판매금액 instead of 결제금액 (L sellerCenter.orders.colAmount); order id shown as shortId, not 20261208-0001; no footnote (name/contact English, address Korean, amount before coupon/points). Confirm works (B/order/api/SellerOrderController.java:67). APP C/seller/screens/orders/SellerOrdersScreen.tsx card list, confirm works, same column gaps | — |
| s-invoice | Tracking entry, Excel bulk | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/screens/Invoice.tsx:72-110: carrier is a free-text "택배사 코드" field (placeholder "cj"), not a carrier select; "cj" -> uppercased "CJ" -> B/shipping/internal/OrderShippedListener.java:30-36 422 (test-guide bug still live; only "cj_logistics" works); no 받는 분/주소 column, no row status (조회 성공 / 기한 D-1); no 엑셀 양식 / 엑셀 일괄 등록. APP SellerOrdersScreen.tsx:85-87 same free-text carrier (C/seller/shipment.ts:4). Backend courier CSV B/order/internal/ShippingLabelCsv.java:13 exists but no client downloads it | #627 (APP only; CSV paste, not Excel) |
| s-invoice-error | Invalid tracking rejected | BOTH | PC: PARTIAL / APP: PARTIAL | Format check B/shipping/internal/ShipmentService.java:52-55 and duplicate rule B/order/internal/CombinedPacking.java:9-19 (판-05 same buyer/address allowed: DONE). Missing carrier-API lookup ("배송조회에서 찾을 수 없는 번호"); PC shows raw server code (L sellerCenter.invoice.rejected "{code}") instead of the reason sentence; no "N건 저장 못함 / 나머지 배송중" banner wording | #627 |
| s-soldout | Sold-out cancel | BOTH | PC: PARTIAL (broken) / APP: PARTIAL | PC SA/api.ts:80-81 posts no body; B/order/internal/SoldOutReasons.java:16-21 requires reasonCode -> every PC sold-out is 422. PC panel has no reason radios (재고 부족/입고 지연/불량 발견/기타), no sold-out-rate line. APP C/seller/screens/orders/SellerOrdersScreen.tsx:99-109 reason chips OK; sold-out-rate warning copy must say 10% (판-03; B/seller/internal/SellerPenaltyPolicy.java:15 = 10) and show current rate | — |
| s-cancel-req | Buyer cancel request | BOTH | PC: PARTIAL (broken) / APP: DONE | PC SA/screens/CancelRequests.tsx:53-70: reject posts no body (SA/api.ts:92-93) but B/order/api/SellerOrderController.java:115-123 requires CancelRejectRequest.trackingNo -> 400; no 거절 사유 select / 송장번호 panel; shows raw reasonCode instead of translated reason; no 상품 / 상태 columns. APP C/seller/screens/orders/cancelRequests.tsx:51-77 tracking required. Backend PREPARING -> request: B/order/internal/OrderService.java:177-186 | — |
| s-chat | Inquiry chat (reply in Korean) | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/screens/chat/*: thread tabs 전체/답장 대기/클레임 (ThreadList.tsx), original toggle (Conversation.tsx:42), translated composer hint OK; missing quick-reply chips + 자주 쓰는 답변 관리 (Composer.tsx has none), header language + 응답 기한 countdown, side panels 문의 상품 and 구매자 (국가·언어, 주문/클레임 건수) (SidePanel.tsx:8-16 shows order/reply/last only). APP C/seller/screens/chat/index.tsx original toggle + quick replies (C/seller/QuickReplies.tsx) OK; no product/buyer side info | — |
| s-claim | Claim summary card, approve/reject | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/screens/chat/ClaimSummary.tsx:22-30: lacks 상품·옵션, 원하는 처리, 메모(번역), buyer photo, 비용 부담 panel (사유 -> 부담, 왕복 배송비); approve note says next step is seller-entered return waybill (L sellerCenter.claim.approveNotice) instead of auto-sent return address/method in buyer language. APP C/seller/ReturnCard.tsx, ReturnDecision.tsx similar gaps | — |
| s-claim-reject | Claim reject, reason required | BOTH | PC: PARTIAL / APP: DONE | PC ClaimForms.tsx: free-text reason required + help notice OK; no reason radios (착용 흔적/택 제거/반품 기한 지남/기타). APP ReturnDecision.tsx:27-37 quick reasons + required text + help notice | — |
| s-claim-approve | Claim approved, awaiting return | BOTH | PC: PARTIAL / APP: PARTIAL | PC flow = seller enters return carrier/tracking (L sellerCenter.claim.approve.*), not the prototype's return-shipment status card; no "N일까지 확인하지 않으면 자동 환불"; no 3-business-day auto refund job in B/returns/internal (BusinessDays used only for help escalation, ReturnViews.java:30). APP same | #660 |
| s-return-confirm | Return confirmed -> refund / exchange waybill | BOTH | PC: PARTIAL / APP: PARTIAL | PC ClaimForms.tsx: 도착 확인 -> 검수 통과/불통과; exchange only "added to order" (L sellerCenter.claim.confirm.passExchange), no segment 교환품 보내기/환불하기 with carrier + tracking. APP C/seller/InspectionActions.tsx:26-29 pass/fail only; no exchange waybill form | #660 |
| s-admin-joined | Admin joins chat | BOTH | PC: PARTIAL / APP: MISSING | Backend B/chat/api/ChatEscalationController.java:58 (admin posts), DTO fromAdmin. PC Conversation.tsx:49 shows "구매자가 코빌에 도움을 요청했어요" line, but no "코빌 관리자 참여 중" header chip, no "코빌 관리자" bubble label, no claim side panel (관리자 검토 중, 판매자 의견 기한). APP C/api/sellerChat.ts:16 fromAdmin unused by C/seller/screens/chat | #660 |
| s-sales | Sales graph | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/settlement/SalesScreen.tsx:23-77 day/week/month + daily bars + footnote OK; KPI cards are 결제금액/주문/상품 조회·전환율 instead of 결제금액 (전주 대비)/주문 (객단가)/취소·품절 (품절률); no 최근 14일 select. APP C/seller/screens/money/sales.tsx + C/seller/dashboard/SalesChart.tsx (raw key, see s-today) | — |
| s-settle | Settlement (scheduled/completed, per-order fees) | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/settlement/SettleScreen.tsx:83-101: KPIs 정산 예정/정산 완료/지급 완료 누적 instead of 다음 정산 (date)/이번 달 지급 완료/보류 (집하 없는 배송완료); lines (L sellerCenter.settle.col*) lack 구매확정 date and 결제수단 columns; 정산서 download OK. Money bug: paidOut sums only SENT (B/settlement/internal/SellerBalanceService.java:26) and payouts finish as COMPLETED (B/settlement/... setStatus "COMPLETED") -> "지급 완료 ₩0" (test-guide bug 9); PC payout list labels anything not "PAID" as 지급 예정 (SettleScreen.tsx:101) though statuses are SENT/COMPLETED. APP C/seller/money/SettlementLines.tsx lines OK; dashboard payoutSent counts only SENT (C/seller/dashboard/logic.ts:50) -> ₩0 | — |
| s-store | Store settings | BOTH | PC: PARTIAL / APP: PARTIAL | PC SA/store/StoreScreen.tsx + StoreForm.tsx + StoreTabs: tabs 기본 정보/직원·권한/탈점 (no 정산 계좌 tab); missing 발송 기한 field (backend has it: B/seller/internal/StoreSettingsService.java:68,149); intro English preview is a hint, not a live preview. APP C/seller/screens/store/index.tsx has intro preview, shipping, dispatch, returns, AlimTalk, settlement link (DONE content) but English by default (X3), glass styling (X7) | — |
| s-staff | Staff invitation, permissions | BOTH | PARTIAL | PC SA/store/StaffScreen.tsx/StaffTable.tsx invite by phone (prototype by e-mail list: 이름/이메일/권한/매출·정산/상태), no 매출·정산 column, no 초대 대기 status; APP C/seller/screens/staff/index.tsx. Permission enforcement missing (X8) | #652 |
| s-withdraw | Leave platform | BOTH | PC: DONE / APP: DONE | PC SA/store/WithdrawScreen.tsx (checklist, hide note, disabled submit); label "정산 보류" vs prototype "정산 대기 (amount, date)" minor. APP C/seller/screens/withdraw/index.tsx; B/seller/api/SellerWithdrawalController.java:26,32 | — |
| s-notices | Notices, fee change preview, warnings | BOTH | PC: OPEN-PR / APP: PARTIAL | PC sidebar 공지 -> placeholder (X4). APP C/seller/screens/notices.tsx (fee notices + warnings history, B/seller/api/SellerWarningController.java:26, B/settlement/internal/FeeChangeRules.java); no general policy notices list, no 1/3 warning meter wording check | #769 (PC), #660 (APP) |

### Seller: user stories

| ID | Requirement (<=12 words) | Where | Status | Evidence or exact gap | PR |
|---|---|---|---|---|---|
| S-01 | Apply to sell; submitted, under review | BOTH | PC: PARTIAL / APP: PARTIAL | See s-apply/s-apply-done. B/seller/api/SellerApplicationController.java:33,42. Applicant doc upload 403/PDF 400 (MediaPolicy.java:55-63). APP has no entry point (X1) | #806 |
| S-02 | Rejected for missing documents, fix and reapply | BOTH | PARTIAL | Whole-application reason + reapply only (SA ApplyStatusScreen.tsx:46-50; C RejectionNotice.tsx); no per-document reason/re-upload. Test guide lists S-02 as not implemented | #652 |
| S-03 | Approved, agree terms and fee notice, first login | BOTH | OPEN-PR | No consent endpoint/screen on main | #813 + #818 (PC), #652 (APP) |
| S-04 | Invite staff with role permissions | BOTH | PARTIAL | Invites exist; enforcement and role-based menus missing (X8) | #652 |
| S-05 | Store settings | BOTH | PC: PARTIAL / APP: DONE | See s-store (PC lacks 발송 기한 and 정산 계좌) | — |
| S-06 | Register in Korean, auto translation | BOTH | PC: OPEN-PR / APP: DONE | APP C/seller/registration/RegistrationWizard.tsx; B/catalog/api/SellerTranslationController.java:33,41 | #801/#803 |
| S-07 | KR size conversion preview, measurements required | BOTH | PC: OPEN-PR / APP: DONE (spec conflict) | ProductDraftValidator.java:146-155; IR 판-02 makes measurements optional | #801 |
| S-08 | Standard colours, free colour name linked | BOTH | PC: OPEN-PR / APP: DONE | registrationSteps.ts colour errors; B/catalog/internal/ColorStandard.java | #801 |
| S-09 | Edit translated product name | BOTH | PC: OPEN-PR / APP: DONE | TranslationPreviewRegStep.tsx -> SellerTranslationController.java:41 | #803 (rework) |
| S-10 | Image original vs translation, retranslate | BOTH | PC: OPEN-PR / APP: DONE | ImageTranslationRegStep.tsx -> SellerTranslationController.java:51 (test guide lists S-10 as missing on Dec 9; now present) | #803 |
| S-11 | Exposure info | BOTH | PC: OPEN-PR / APP: DONE | ExposureRegStep.tsx | #803 (rework) |
| S-12 | Cosmetics mandatory fields block registration | BOTH | PC: OPEN-PR / APP: PARTIAL | CosmeticRegStep.tsx; RequiredLabelRule.java; 판-12 min-remaining-shelf-life missing | #801, #595 |
| S-13 | Auto-check pass -> exposed immediately | BOTH | PC: OPEN-PR / APP: DONE | B/catalog/internal/ProductAutoApproval.java; RegistrationDone.tsx | #803 |
| S-14 | Admin deletion reason, fix and re-register | BOTH | PC: OPEN-PR / APP: DONE | C/seller/screens/products/deleted.tsx; ProductTakedownNotifications.java | #777 |
| S-15 | Inline stock/price edit, stop selling | BOTH | PC: OPEN-PR / APP: PARTIAL | APP ProductRow.tsx inline + stop/resume; no bulk select actions, no tab counts | #777 |
| S-16 | Time-limited discount | BOTH | PC: OPEN-PR / APP: PARTIAL | discount.tsx; 10 KRW floor missing (PeriodDiscountRules.java:33-35) | #777, #774 |
| S-17 | Today's tasks (PC + phone browser) | BOTH | PC: OPEN-PR / APP: PARTIAL | X5; APP 4 of 7 tiles (logic.ts:104-130) | #756 |
| S-18 | New-order AlimTalk | BOTH (backend) | DONE (code) / OWNER-BLOCKED (sender) | SellerNewOrderListener.java; Kakao sender + template approval needs company account | — |
| S-19 | Order confirm -> preparing, no instant buyer cancel | BOTH | DONE | SellerOrderController.java:67; SA OrderList.tsx confirm; OrderService.java:177-186 (post-confirm cancel becomes request; test-guide issue 3 fixed) | — |
| S-20 | Tracking entry per row or Excel bulk | BOTH | PARTIAL | Per-row only; free-text carrier code -> 422 for "cj" (OrderShippedListener.java:30-36); no Excel upload on either surface | #627 (APP CSV) |
| S-21 | Invalid or duplicate tracking rejected with reason | BOTH | PARTIAL | Format + duplicate only; no tracking-API lookup; PC shows raw code | #627 |
| S-22 | Dispatch deadline approaching/exceeded alerts | BOTH | MISSING | No deadline reminder job/AlimTalk, no deadline per order exposed (seller_orders has no deadline column per #756 body), Today due list empty | #627 (backend + APP); PC Today needs list |
| S-23 | Sold-out cancel with reason, instant refund | BOTH | PC: PARTIAL (broken) / APP: DONE | PC 422 (no reasonCode, SA/api.ts:80-81); APP reason chips; backend B/order/internal/SoldOutReasons.java | — |
| S-24 | Handle buyer cancel request | BOTH | PC: PARTIAL (broken) / APP: DONE | PC reject 400 (no trackingNo body); APP cancelRequests.tsx:51-77 | — |
| S-25 | Chat translated to Korean, reply auto-translated | BOTH | DONE | SA Conversation.tsx/Composer.tsx; C/seller/screens/chat/index.tsx; B/chat/internal/ChatService.java | — |
| S-26 | Frequently used replies | BOTH | PC: MISSING / APP: DONE | No quick replies in SA/screens/chat/Composer.tsx; APP C/seller/QuickReplies.tsx -> B/chat/api/QuickReplyController.java | — |
| S-27 | Claim questionnaire as Korean summary card | BOTH | PARTIAL | ClaimSummary.tsx:22-30 / ReturnCard.tsx lack option, desired outcome, translated memo, photo | — |
| S-28 | Approve/reject claim, reason required | BOTH | PC: PARTIAL / APP: DONE | Backend B/returns/api/SellerReturnsController.java:51,57; PC no reason radios, approve leads to seller-entered return waybill | — |
| S-29 | Return confirmed -> refund or exchange waybill | BOTH | PARTIAL | Refund on inspection pass works (test guide passed); no exchange waybill entry; no 3-business-day auto refund | #660 |
| S-30 | Admin joins chat, label + AlimTalk | BOTH | PC: PARTIAL / APP: MISSING | ChatEscalationController.java:58; no 코빌 관리자 label/chip; no admin-joined AlimTalk | #660 |
| S-31 | Warnings; 3 warnings -> 14-day new-product exposure limit | BOTH | PC: OPEN-PR / APP: PARTIAL | B/seller/internal/SellerPenaltyPolicy.java:15-24 (10%, 3, 14 days); APP notices.tsx history; not on Today alerts | #769, #660 |
| S-32 | Sales graph day/week/month | BOTH | PARTIAL | SA SalesScreen.tsx (KPI set differs); APP sales.tsx (raw key) | — |
| S-33 | Settlement scheduled/completed, per-order fees | BOTH | PARTIAL | Lines OK (B/settlement/api/SellerSettlementController.java:41,61); missing 결제수단/구매확정 columns on PC; 지급 완료 ₩0 bug (SellerBalanceService.java:26; C/seller/dashboard/logic.ts:50) | — |
| S-34 | Fee change notice 30 days ahead | BOTH | PC: OPEN-PR / APP: DONE | B/settlement/internal/FeeChangeRules.java; C/seller/notices/FeeNoticeList.tsx; PC placeholder | #769 |
| S-35 | Leave the platform | BOTH | DONE | SA/store/WithdrawScreen.tsx; C/seller/screens/withdraw/index.tsx; B/seller/internal/SellerWithdrawalService.java | — |

### Seller: flows / test-guide / design-fix / mockup-diff / improvement-report items

Numbering: FLOW-n = flows.csv flow order (1..14), step = 단계. TG-prep-n = test guide "개발자에게 부탁할 것" list;
TG-tip-n = 요령 list; TG-R-n = "고쳐야 할 문제" 1-7; TG-X-n = "추가로 찾은 문제" 1-11; TG-CL = checklist line (story IDs);
TG-NI = "아직 구현 안 된 스토리" table. DF-x = design fix request item ID as printed (P0-1, P4-1...). MD-n = mockup-vs-app
"판매자 센터·관리자 콘솔 차이" paragraphs in order + "고칠 순서" item. IR-x = improvement report decision ID (판-nn, 고-nn, 5장/6장).

| Source | Item (seller side) | Where | Status | Evidence or exact gap | PR |
|---|---|---|---|---|---|
| FLOW-9 s1-2 | Order list -> sold-out cancel -> buyer refund | BOTH | PC: PARTIAL (broken) / APP: DONE | PC 422 (no reasonCode) | — |
| FLOW-10 s4 | Seller answers chat before 24h | BOTH | PARTIAL | Reply deadline B/chat/internal/ReplyDeadlineService.java; PC shows 응답 지연 dot but no countdown | — |
| FLOW-11 s1-3 | Apply -> rejected -> reapply -> under review | BOTH | PARTIAL | Doc upload blocked for applicants (#806); no per-doc reason (#652); APP no entry (X1) | #806, #652 |
| FLOW-11 s4-5 | Approved -> terms -> Today | BOTH | OPEN-PR | Terms missing; PC Today endpoint missing | #813, #818, #756 |
| FLOW-11 s6-12 | Registration 1-6 -> result -> exposed | BOTH | PC: OPEN-PR / APP: PARTIAL | APP 9-step order differs; PC placeholder | #801, #803 |
| FLOW-12 s1-3 | AlimTalk -> Today -> order confirm | BOTH | PARTIAL | New-order notice + confirm OK; PC Today broken | #756 |
| FLOW-12 s4-5 | Tracking entry / invalid rejected | BOTH | PARTIAL | Carrier free text (422), no Excel, no API lookup | #627 |
| FLOW-13 s4-6 | Deletion AlimTalk -> s-deleted -> re-register | BOTH | PC: OPEN-PR / APP: DONE | ProductTakedownNotifications.java; deleted.tsx | #777 |
| FLOW-14 s4-5 | Fee notice -> settlement at old rate | BOTH | PC: OPEN-PR / APP: DONE | FeeChangeRules.java; order-time rate snapshot (MIG V10364 comment); PC notices placeholder | #769 |
| TG-prep-4 | Approved seller test account | — | OWNER-BLOCKED | stg environment + accounts are ops work | — |
| TG-prep-6 | Bypass 24h payout-account hold for testing | BOTH | MISSING | No documented test override; PC has no 정산 계좌 tab at all (store tabs) | — |
| TG-tip-1 | stg tracking ending in D auto-delivers | backend | DONE (per guide) | B/integration/carrier mock adapter (not re-verified) | — |
| TG-tip-3 | 58,000 order -> seller net 54,810 at 4% | backend | DONE (rate now 3%) | MIG V10364__launch_commission_3pct.sql (3% + 1.5%): expected net is now 58,000 − 1,740 − 870 = 55,390 for new orders; test guide figure is stale | — |
| TG-R-1 | Login token UUID vs numeric id -> 500 on seller apply | backend | DONE | B/auth/internal/SecurityConfig.java:175,201 SubjectPrincipalConverter maps sub (UUID) to account | — |
| TG-R-3 | After confirm, buyer cancel must be a request | backend | DONE | B/order/internal/OrderService.java:177-186 | — |
| TG-R-4 | Sales commission must be 3% | backend | DONE | MIG V10364__launch_commission_3pct.sql | — |
| TG-X-3 | Seller ship 422: app lowercase vs server uppercase carrier code | BOTH | PARTIAL | Server uppercases (B/order/internal/SellerOrderService.java:146-148) but free-text code still fails for anything except exact enum (PC placeholder "cj" -> 422). Needs carrier select from CarrierCode (B/integration/carrier/api/CarrierCode.java) | #627 |
| TG-X-9 | Seller dashboard shows 지급 완료 ₩0 after payout | BOTH | MISSING (bug live) | SellerBalanceService.java:26 sums SENT only; payouts end COMPLETED; C/seller/dashboard/logic.ts:50 same; SA SettleScreen.tsx:101 checks "PAID" | — |
| TG-X-10 | Raw i18n keys visible | APP | MISSING | `sellerDash.sales.title` absent from L en/ko, used at C/seller/dashboard/SalesChart.tsx:18 | — |
| TG-CL S-17 | New order visible on seller Today | BOTH | PC: OPEN-PR / APP: DONE | PC X5; APP newOrders tile | #756 |
| TG-CL S-19 | Order confirm -> 배송준비 | BOTH | DONE | SellerOrderController.java:67 | — |
| TG-CL S-20/21 | Enter tracking (ends D); bad/duplicate blocked | BOTH | PARTIAL | Duplicate + format only; carrier code 422 trap | #627 |
| TG-CL C-50/S-23 | Seller sold-out cancel -> instant full refund | BOTH | PC: PARTIAL (broken) / APP: DONE | PC 422 | — |
| TG-CL C-47/S-24 | Post-confirm cancel becomes request; seller decides | BOTH | PC: PARTIAL (broken reject) / APP: DONE | PC reject 400 | — |
| TG-CL S-27/28 | Seller approves or rejects return with reason | BOTH | DONE (function) | SellerReturnsController.java:51,57 | — |
| TG-CL S-29 | Pickup -> arrival -> inspection pass -> refund | BOTH | DONE (refund path) | SellerReturnsController.java:76,82; exchange path missing (S-29 row) | #660 |
| TG-CL payout account | Seller registers payout account (24h hold) | BOTH | PC: MISSING / APP: DONE | APP CA/money/payout-account.tsx; PC no 정산 계좌 tab | — |
| TG-CL S-33 | Per-order sale amount, commission, PG fee, expected net | BOTH | PARTIAL | See S-33 | — |
| TG-CL settle paid | After payout: balance 0, paid amount = net | BOTH | MISSING (bug) | = TG-X-9 | — |
| TG-CL S-32 | Sales graph day/week/month | BOTH | DONE (function) | SalesScreen.tsx:23-42; KPI copy diff in s-sales | — |
| TG-CL statement | Download settlement statement | BOTH | PC: DONE / APP: PARTIAL | SA SettleScreen (정산서 다운로드 CSV); APP statement download not verified | — |
| TG-NI S-02/S-03 | Reapply; terms after approval | BOTH | PARTIAL / OPEN-PR | see stories | #652, #813, #818 |
| TG-NI S-20/S-21/S-22 | Excel bulk; reject screen; deadline alerts | BOTH | PARTIAL / PARTIAL / MISSING | see stories | #627 |
| TG-NI S-23/S-24 | Sold-out screen; cancel request | BOTH | PC broken / APP DONE | see stories | — |
| TG-NI S-31/S-34/S-35 | Warnings; fee notice; withdrawal | BOTH | APP DONE-ish / PC OPEN-PR; S-35 DONE | see stories | #769 |
| DF-P0-1 | Raw key sellerDash.sales.title; add build check for missing keys | APP | MISSING | Key absent in L en/ko | — |
| DF-P3 (style) | No shadow/glass anywhere | BOTH | PC: DONE (only inset tab underline, SA/ui/Tabs.tsx:11) / APP: PARTIAL | X7 | — |
| DF-P4-1 | Seller center = separate PC web 1280px, black sidebar, Today first, order table, Korean | PC | PARTIAL | SA exists, Korean default, black sidebar (SellerShell.tsx:44), Today at "/"; Today broken (X5), 2 of 7 menus placeholder, not responsive. Note: DF-P4-1 calls seller-in-app "wrong"; owner brief keeps APP seller mode too (owner decision wins over DF for scope) | #756, #777, #769 |
| DF-P4-4 | No "Demo role" selector / developer e-mail in sidebar | PC | DONE | SellerShell.tsx foot shows session name only | — |
| DF-check s-today | Capture s-today side by side with prototype in PR | PC | MISSING | Today not matching (no data) | — |
| MD-1 | No separate seller center; only mobile seller mode in app | PC | PARTIAL | SA now exists; gaps per screens table | — |
| MD-2 | Seller dashboard raw key; "Could not load the dashboard"; orders "Something went wrong" | BOTH | PARTIAL | Raw key still present; PC Today still errors (X5) | #756 |
| MD-3 | Seller screens are English; prototype Korean | BOTH | PC: DONE / APP: PARTIAL | X3 | — |
| MD-fix-8 | Seller center (PC) Korean + prototype menu structure | PC | PARTIAL | Menu order DONE (X4); placeholders for 상품/공지 | #777, #769 |
| IR-판-01 | Product registration by Excel (template + upload) | BOTH | OPEN-PR (APP only) | Not on main; listed by IR among items for owner re-check (2장) | #595 |
| IR-판-02 | Measurements optional; required = price, options, main photo | BOTH | CONFLICT | Main requires measurements (ProductDraftValidator.java:146-155; APP sizeMeasure). Prototype/plan (Dec 8) say required; IR (Dec 9) is newer -> owner to confirm, default follow IR | #595 (makes optional) |
| IR-판-03 | Sold-out warning threshold 10% (was 5%) | BOTH | PARTIAL | Backend 10% DONE (SellerPenaltyPolicy.java:15); prototype copy (s-soldout "5%", s-notices "기준 5%") must be rendered as 10% in both clients | — |
| IR-판-05 | Same buyer + address may share a waybill | backend | DONE | CombinedPacking.java:9-19 | — |
| IR-판-06 | Status and waybill per item | BOTH | PC: MISSING / APP: PARTIAL | Line-level ship API (C/api/commerce.ts:100); PC Invoice is group-level only | — |
| IR-판-07 | MVP stock edited by hand (sync is phase 2) | BOTH | DONE | Inline stock edit (APP); PC via #777 | — |
| IR-판-08 | Delivered + 7 days confirm + weekly settlement | backend | DONE | B/shipping/internal/PurchaseConfirmationJob.java | — |
| IR-판-09/10/11 | Seller terms state measurement basis, per-method fees, fault cost table | BOTH | OWNER-BLOCKED | Legal text needed; terms screen itself in #813/#818 | #813, #818 |
| IR-판-12 | Cosmetics: min remaining period + responsible seller fields | BOTH | PARTIAL | Responsible seller present (RequiredLabelRule.java:10); min remaining period missing | #595 |
| IR-판-13 | Supported carrier list in seller guide; others checked by admin | BOTH | PARTIAL | CarrierCode enum (8 carriers) exists; clients use free text, no list shown | #627 |
| IR-고-05/06 | Order Excel in courier upload format incl. Korean delivery message | BOTH | PARTIAL | B/order/internal/ShippingLabelCsv.java:13 (수령인,연락처,우편번호,주소,상세주소,배송메시지) + endpoint SellerOrderController.java:57-64; no download button in SA or APP | — |
| IR-고-17 | 회수 접수 정보 복사 button on seller returns screen | BOTH | PC: MISSING / APP: DONE | C/seller/ReturnPickupCopy.tsx; nothing in SA/screens/chat | — |
| IR-5장 | Seller coupons and solution integration are phase 2 | APP | PARTIAL | APP nav exposes coupons + integration in MVP (nav.ts:40-52); should be flag-gated (DEFERRED phase 2) | — |

### Seller: newest company files vs repo docs

- Improvement report (Dec 9) post-dates prototype v1.3 / plan v2 (Dec 8) and changes seller rules: measurements optional
  (판-02), sold-out threshold 10% (판-03), product registration by Excel (판-01), cosmetics min-shelf-life field (판-12),
  per-item status/waybill (판-06), 회수 접수 정보 복사 (고-17). Repo docs that still state measurements required or 5%
  (docs/design/company/screens.md / prototype-screens.md / user-stories.md copies of s-reg-3, s-soldout, s-notices, and
  docs/spec/service-plan-v2.md 2.11/2.13) are stale on these points.
- Seller ads/live (old S3-*, phase 3) are removed in all phases by IR 5장; old cov-seller.md S3-01..S3-14 rows were
  repo-doc-only and are dropped. Seller coupons and solution integration are phase 2 (IR 5장), not MVP.
- Test guide (Dec 9) bug list is newer than repo gap docs: carrier-code 422 and 지급 완료 ₩0 are real and still live on main;
  docs/spec/mvp-coverage.md does not list them.
- Test guide fee example (4% -> 54,810) is stale vs main (3% since V10364); repo docs quoting 4% are stale.
- Design fix request P4-1 / mockup diff say seller belongs in a separate Korean PC web; ADR-005/072 (seller center inside
  the customer app) conflict with the company files; owner brief resolves it as BOTH surfaces, so the ADR wording is stale.
- Prototype s-apply includes 정산 계좌, 통합 관리 솔루션 and 통장 사본; repo docs that describe the application as
  business info + address only are stale.

### Seller: open PR verdicts

| PR | Verdict | Why (one line) |
|---|---|---|
| #818 | STILL-NEEDED | PC s-approved terms screen + sign-in gate; CONFLICTING and stacked: merge after #813, then rebase; check copy = 3 required + 1 optional rows and fee line (3%, 3.4/2.2/1.5%). KEEP (with #813). |
| #813 | STILL-NEEDED | Single source for the terms backend (GET/POST /v1/seller/terms/consent). KEEP. Migration V10393 collides with #806 and #652; renumber above main max at merge. |
| #806 | STILL-NEEDED | P0: #808's document upload fails on main for applicants (SELLER-only MediaPolicy) and for PDFs; renumber V10393 (collides with #813). |
| #803 | CONFLICTS-WITH-NEW-SPEC | PC steps 4-6: step 5 edits the Korean title (prototype: English override), step 6 is price/compare-at/fit/origin (prototype: style/season/target/body/material/tags; compare-at contradicts s-discount). Rework, then merge after #801. |
| #801 | STILL-NEEDED | PC registration steps 1-3 + labelling; CONFLICTING (contains #777 files); rebase on #777; add price/발송 기한/배송비 to step 1, standard-colour linking + conversion preview to step 2; align measurement rule with IR 판-02. |
| #777 | STILL-NEEDED | PC products list, inline edit, deleted, discount (sidebar 상품 is a placeholder on main). KEEP; merge first in the products stack. |
| #774 | STILL-NEEDED | 10 KRW floor for period discount (main gives 52,808, prototype 52,800); small, backend only. |
| #769 | STILL-NEEDED | PC 공지 screen + GET /v1/seller/notices; overlaps #660's notices part (V10383) — keep #769 for notices, strip notices from #660; copy must say 10% (IR 판-03). |
| #756 | STILL-NEEDED | P0: PC Today and sidebar badges call /v1/seller/dashboard/summary which is missing on main; add deletedProducts count and a due-soon list (needs a ship-deadline column) to meet s-today. |
| #670 | SUPERSEDED | S-05/06/07 in APP already on main (store dispatch StoreSettingsService.java:68,149; translation override SellerTranslationController.java:41; measurement gate ProductDraftValidator.java:146). Migration V10040 far below max. Duplicate of #624: keep neither; close both. |
| #624 | SUPERSEDED | Same scope as #670 and already covered on main; V10040/V10041 would break Flyway order. Close. |
| #660 | STILL-NEEDED | Backend for S-29 (exchange waybill endpoint, 3-business-day auto refund), S-30 (admin label, admin-joined notice), S-31 home alert; APP only. Must drop apps/web files, drop notices (keep #769), renumber V10381/V10383. Large (72 files): split. |
| #658 | CONFLICTS-WITH-NEW-SPEC | Builds a third seller surface in apps/web (seller-mobile); owner surfaces are PC responsive + APP seller mode. Salvage nothing that #756/#627 do not already cover; close. |
| #652 | STILL-NEEDED | APP S-02 per-document rejection (admin endpoint + console control) and S-04 staff invitations/authority; remove its own terms table (V10393 terms) and call #813's endpoint; renumber V10393-V10395. KEEP over #621. |
| #627 | STILL-NEEDED | S-20/21/22: courier bulk import, carrier normalisation (fixes 422 class), tracking validation, deadline alerts; APP only — PC needs the Excel upload + carrier select too; prototype says Excel, not CSV paste; renumber V10377. Keep over #658 for deadline alerts. |
| #621 | SUPERSEDED | Terms + reapply + staff: terms superseded by #813/#818, reapply/staff by #652; V10030 migration far below max. Close. |
| #595 | STILL-NEEDED | Matches IR 판-01/판-02/판-12 (Excel product registration, measurements optional, cosmetics fields); APP only, PC needs the same; renumber V10385; owner to confirm IR over prototype on measurements. |

Duplicate sets, keep: terms -> #813 + #818 (close #621; strip terms from #652). Store/translation -> close #670 and #624.
Today/deadline -> #756 (PC counts) + #627 (deadline alerts); close #658. Notices -> #769 (strip from #660).

### Seller: prioritised work list

- P0 — Seller PC — Today + badges call a missing endpoint, always error (S-17, s-today) [PR #756]
- P0 — Seller PC — sold-out cancel sends no reasonCode -> 422 every time; add reason radios + 10% rate line (S-23, s-soldout)
- P0 — Seller PC — cancel-request reject sends no body -> 400; add 거절 사유 + 송장번호 panel (S-24, s-cancel-req)
- P0 — Seller BOTH — "지급 완료 ₩0": balance counts SENT only, payouts end COMPLETED; app logic.ts:50 same; PC list checks "PAID" (S-33, TG-X-9)
- P0 — Seller BOTH — carrier free-text code -> 422 ("cj"); replace with carrier select from CarrierCode (S-20, TG-X-3) [PR #627]
- P0 — Seller BOTH — applicant document upload 403 (SELLER-only) and PDF refused (S-01, s-apply) [PR #806]
- P0 — Seller BOTH — seller terms consent step missing (S-03, s-approved) [PR #813, #818; APP via #652]
- P1 — Seller PC — products group placeholder: list, inline edit, deleted, discount (S-14..S-16) [PR #777]
- P1 — Seller PC — registration wizard 6 steps + cosmetics + result (S-06..S-13) [PR #801, #803 rework]
- P1 — Seller PC — 공지 placeholder: notices, fee change, warning meter (S-31, S-34) [PR #769]
- P1 — Seller BOTH — dispatch deadline alerts + Today due list + deadline AlimTalk (S-22, s-alimtalk) [PR #627]
- P1 — Seller BOTH — Excel bulk tracking upload + 엑셀 양식 + carrier-API lookup with reason text (S-20, S-21) [PR #627]
- P1 — Seller BOTH — exchange waybill on return confirm + 3-business-day auto refund + approve shows return status (S-29) [PR #660]
- P1 — Seller BOTH — admin-joined label/chip/side panel + AlimTalk (S-30) [PR #660]
- P1 — Seller BOTH — staff authority: act for store by role, hide menus per plan 2.7 (S-04) [PR #652]
- P1 — Seller BOTH — per-document rejection + re-upload (S-02) [PR #652]
- P1 — Seller APP — no entry point for customers to apply; add "become a seller" row for non-sellers (S-01, X1)
- P1 — Seller APP — Today tiles to the prototype 7 + alerts; fix raw key sellerDash.sales.title; fix "" home route (S-17, DF-P0-1, X6)
- P1 — Seller PC — responsive phone layout (card lists for Today/orders/chat) (s-today-mobile)
- P1 — Seller PC — application form fields/stepper/통장 사본/임시 저장 per s-apply (S-01)
- P1 — Seller PC — chat quick replies + product/buyer side panels + deadline countdown (S-26, s-chat)
- P1 — Seller BOTH — claim summary card fields (option, desired outcome, memo, photo, cost panel) + reject reason radios (S-27, S-28)
- P1 — Seller PC — orders: tab counts, 취소·품절 tab, period/search, 결제수단/구매자/발송 기한 columns, 결제금액 label (s-orders)
- P1 — Seller PC — store: 발송 기한 field + 정산 계좌 tab; payout-account 24h hold UI (S-05, TG-CL payout account)
- P1 — Seller BOTH — owner decision: measurements optional (IR 판-02) vs required (prototype); Excel product registration (판-01) [PR #595]
- P1 — Seller BOTH — period discount 10 KRW floor (S-16) [PR #774]
- P2 — Seller PC — settlement KPIs (다음 정산 date / 이번 달 지급 / 보류) + 구매확정 & 결제수단 columns; sales KPI set (s-settle, s-sales)
- P2 — Seller BOTH — courier-format order CSV download button; 회수 접수 정보 복사 on PC (IR 고-05/06, 고-17)
- P2 — Seller BOTH — cosmetics min-remaining-shelf-life field (IR 판-12) [PR #595]
- P2 — Seller APP — Korean default for seller mode, remove glass styling, flatten nav to 7 items, flag-gate coupons/integration (phase 2) (X3, X6, X7, IR-5장)
- P2 — Seller APP — products bulk select actions + tab counts (S-15)
- P2 — Seller PC — sidebar today badge, orders badge = new orders, foot shows store name / 대표 (X4)
- P2 — Repo — close #670, #624, #621, #658; renumber migrations of #806/#813/#652/#660/#627/#595 above V10392 at merge

---

## Part 3 — Console + developer section + manager app

_Coverage v2: Console + developer + manager app (origin/main 3878fde4a, 2026-12-13)_

Path prefixes: C = apps/console/src/, B = backend/kovil-app/src/main/java/com/kovil/, M = backend/kovil-app/src/main/resources/db/migration/, I = packages/i18n/.
Spec sources (only): P = zip1 prototype v1.3 (screens.csv, user-stories.csv, flows.csv, js/admin.js, js/core.js ANAV/pc(), app.css); SP = final service plan v2 (2.5 admin stories, 2.8 console menu/permission table, 2.9, 2.14); TG = functional test guide; DF = design fix request; MD = mockup vs app; IR = improvement report. BRIEF = agent brief (developer section, manager app).
Rows inherited from the old cov-admin.md that came only from repo docs (A2-*, A3-*, ADM-*, gap-analysis rows) are dropped.

Console chrome, applies to every screen row below (counted once here, not repeated):
- Sidebar: colour/items/active match P (`.a .side` #1F1F1F, #bbb, #ffffff1f: C/index.css:66-71; C/ui/Shell.tsx:34-46). ADMIN chip colour #D92D20 (C/index.css:72) vs P `.adm` #F04438 (app.css:222).
- Menu set/order/labels DIFFER from P ANAV (core.js:113: 13 items 대시보드, 오늘 등록 상품, 판매자, 수수료, 쿠폰·포인트, 주문·송장 감시, 채팅·클레임, 환불·정산, 커뮤니티, 회원, 추천 설정, 공지, 관리자 계정). Main C/ui/navItems.ts:4-39 has 34 items in dev-feature order: 검토 대기열 (/review, not /products/today), 쿠폰 and 포인트 split, 주문, 고객지원 큐 (/support), 반품, 정산 지급, 재무, 리뷰 신고 검토, 사용자 + 사용자 조회, 커뮤니티 운영, 판매자 신청 심사, 콘텐츠, 퍼널, 언어, 감사 로그, 정산 대사 불일치, 기능 플래그, 타임딜 관리, 사기 거래 검토, 일일 브리핑, 신뢰·안전, 삭제 요청, 이미지 검수, 채팅 에스컬레이션, 설정, 시스템 상태, 보안 설정. No 공지 entry. Chat badge (P `cs` badge) absent.
- Sidebar footer: P shows "name · role / 2단계 인증 완료"; main shows name, role label, copyright, language toggle, sign out (C/ui/Shell.tsx:47-63). Role label for FINANCE renders the raw key `roles.FINANCE` (missing in I/locales/en.json and ko.json; ko roles.ADMIN = 오너, not 총괄).
- Top bar: 60px white bar with title (C/ui/primitives.tsx:64-71, #736) DONE; P bell icon with pink dot (core.js:117) missing.
- Korean default DONE (C/i18n/index.ts:65). No glass/blur: `.glass` is now a flat white card (C/index.css:116-120) DONE; class names remain.
- Modal scrim: P `.pdim` #0006 = 40% black, modal radius 14px, width 480 (app.css:290).

### Console: screens

| Screen ID | Name (short English) | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| a-login | Admin login, 2FA | PARTIAL | Passkey/TOTP step C/auth/LoginPage.tsx:62-77,141-166 -> B/auth/api/StaffAuthController.java:43-50. Diffs: P is one 2FA card (title 2단계 인증, sub "인증 앱의 6자리 코드를 입력하세요", 6 OTP boxes, 확인, footnote "이 기기 기억하지 않음 · 모든 처리는 누가 언제 했는지 기록돼요"); main has email + Turnstile step first, title 콘솔 로그인, single 6자리 코드 field, 21-locale language select above the card, footnote "직원 계정은 다단계 인증이 필요해요". First-time enrolment only for DEVELOPER bootstrap (see TG-R5). | #737 (select styling) |
| a-dash | Dashboard | PARTIAL | C/screens/Dashboard.tsx:44-60, C/dashboard/AlertTiles.tsx:10-31, C/dashboard/CommerceCharts.tsx:9-32 -> B/console/api/AdminDashboardController.java:21. Diffs: tile labels 응답 지연 판매자 채팅 / 클레임 중재 / 배송 추적 이상 vs P 기한 초과 채팅 / 도움 요청 클레임 / 송장 이상; no pink (#E5226F) / amber (#B54708) number accents (app.css:231); claim sub-line "판매자 거절 이의 n" missing; claim tile opens /support, product tile opens /review (P: a-claim, a-today); extra "오늘" heading, trend chart and widget-customise section not in P. | |
| a-admins | Admin accounts and roles | OPEN-PR #785 | Table name/email/role/2FA/last action + history C/screens/AdminAccounts.tsx:78-110 -> B/rbac/api/RoleController.java:42, B/audit/api/AuditController.java:32. Gaps on main: no 관리자 추가 button; role change is per-role buttons not a dropdown; roles 오너/직원/재무(raw key)/개발자 instead of 총괄/검수/CS/재무; 2FA badge 설정 전 uses saffron tone. | #785, #781 |
| a-sellers | Seller list, onboarding review | OPEN-PR #766 | Main: plain card list with KYC badge C/screens/Sellers.tsx:13-35; applications on a separate route/nav C/screens/SellerApplications.tsx:30-96. Gaps: no tabs 입점 심사 n / 판매 중 / 노출 제한 / 정지 with counts; no table (신청일, 상호, 사업자번호, 솔루션, 서류 n/3); no document preview pane; no 통장 사본 doc type at all (B/seller/internal/SellerDocumentService.java:18 BUSINESS_REG, SALES_REG only); list not sortable by quality. | #766, #764, #676 |
| a-seller-reject | Reject application (reason) | PARTIAL | ReasonModal with presets 서류 누락/상호 불일치/판매 금지 품목/기타 C/screens/SellerApplications.tsx:70-81, C/ops/opsRules.ts:11 -> B/seller/api/AdminSellerController.java:77. Diffs: title lacks shop name ("입점 반려 · {상호}"); confirm button is red danger, P uses black (k). | #766 (shop name) |
| a-seller-detail | Seller detail: contact, metrics, sanctions | OPEN-PR #791 | Contact + metrics + warning history C/screens/SellerDetail.tsx, C/screens/SellerMetricsPanels.tsx -> B/seller/api/AdminSellerController.java:51,57. Gaps: no 평균 응답 and 발송 지연 tiles (copy says not collected), no 복사 button, layout not P (담당자 + 제재 top row, 5 KPI tiles). | #791 |
| a-seller-sanction | Sanction confirm modal | OPEN-PR #791 | C/screens/SellerSanctionPanel.tsx:10-50 -> B/trust/api/AdminSanctionController.java:34. Gaps: actions 경고/판매 정지/계정 정지 vs P 경고 / 신규 상품 노출 제한 (14일) / 판매 정지 (no exposure restriction); all three red (P: only 판매 정지 red); body lacks open-order count. | #791 |
| a-today | Today's products (review) | PARTIAL | Route /products/today C/screens/TodayProducts.tsx:34-115 -> B/catalog/api/AdminProductController.java:54. Diffs: not in sidebar (nav 오늘 등록 상품 slot opens 검토 대기열 /review); 수정됨 tab has no count; no 카테고리 전체 / 판매자 전체 selects; no note "자동 검사 통과 후 즉시 노출된 상품이에요"; card shows one title, P shows original + translated title and registration time. | #775 |
| a-delete | Delete product (reason) | DONE | Six reasons C/ops/productDeleteRules.ts:2; memo, amber warning, red 삭제 C/ops/DeleteProductButton.tsx -> B/catalog/api/AdminProductController.java:92; alimtalk B/notify/internal/ProductTakedownNotifications.java. Minor: warning omits open-order count. | |
| a-reported | Consumer-reported products | DONE | Tab in today screen; columns 신고일/상품/판매자/사유/신고 수, 유지/삭제 C/trust/ReportedProductsTab.tsx:12,50,75 -> B/trust/api/AdminTrustController.java:39,46 | |
| a-fee | Commission by category | PARTIAL | C/screens/Fees.tsx:52-150,300-325 -> B/settlement/api/AdminFeePolicyController.java:44,50; increase min date 30 days C/screens/Fees.tsx:320; rule B/settlement/internal/FeeChangeRules.java. Diffs: native date input instead of month calendar with disabled days; note "주문에는 주문 시점 요율이 저장돼요" missing; unknown categories show "카테고리 #id". | |
| a-fee-confirm | Save confirm + auto notice | DONE | Confirm modal table + 판매자 공지·알림톡 미리보기 + 저장·발송 (I/console/ko.json fees.confirmTitle/noticePreview/confirm); notice B/settlement/internal/FeePolicyAdminService.java:100,126 | |
| a-payfee | Payment fee by method | DONE | Columns 결제수단/PG 계약 요율/현재 부과/새 요율/적용일 and footnote (fees.col.*, fees.payNote) C/screens/Fees.tsx -> B/settlement/api/AdminFeePolicyController.java:60-82 | |
| a-coupons | Coupon create and status | PARTIAL | C/promo/CouponAdminScreen.tsx -> B/promo/api/PromoAdminController.java:56,83. Gaps: no 대상 (audience) field (B/promo/api/PromoDtos.java:74-89); name not marked auto-translated; status table lacks 비용 column; button 쿠폰 만들기 vs 발급 시작; extra 판매자 쿠폰 검토 tab and seller funding (funding/sellerUserId) contradict "coupons admin-only, cost borne by KOVIL"; coupons and points are separate screens, P has one 쿠폰·포인트 screen with tabs. | #775 |
| a-points | Points policy, member history | PARTIAL | Policy, totals, member history C/screens/Points.tsx:18-112, C/points/MemberPoints.tsx -> B/loyalty/api/AdminPointsController.java:45-82. Diffs: form fields instead of inline-edit table (활동/지급/조건); totals 적립 vs 이번 달 발행; separate nav entry (P tab inside 쿠폰·포인트). | #775 |
| a-points-reclaim | Manual points reclaim | PARTIAL | Reclaim confirm with reason C/points/MemberPoints.tsx:59-67 -> B/loyalty/api/AdminPointsController.java:82. Gaps: title not "포인트 회수 · {회원}", no target-post line, button labels differ. | #791 |
| a-invoice | Order/tracking monitor (4 anomalies) | PARTIAL | Tabs with counts, search bar, footnote C/screens/Orders.tsx:14-45, C/orders/AnomalyList.tsx -> B/order/api/AdminOrderController.java:58,65. Diffs: page title 주문 vs 주문·송장 감시; seller column shows "#sellerId" (C/orders/AnomalyList.tsx:48), not shop name; tracking column lacks carrier (C/api/types.ts:75-85). | |
| a-order-search | Order search and detail drawer | PARTIAL | C/screens/OrderSearch.tsx, C/orders/OrderDetailPanel.tsx -> B/order/api/AdminOrderController.java:37-51, B/payment/api/AdminOrderPaymentController.java:33. Diff: four separate inputs (주문번호, 송장번호, 판매자 ID, 회원 ID) instead of one box; member shown as id, not "name (M-id)". Drawer content matches. | |
| a-chats | Overdue chats | OPEN-PR #792 | List + join + call seller C/chat/ChatEscalationScreen.tsx:29-31,86 -> B/chat/api/ChatEscalationController.java:43. Gaps: card list, not tabs 기한 초과 n / 도움 요청 n / 전체 with table (문의 시각, 구매자, 판매자, 첫 메시지 번역, 초과); title 채팅 에스컬레이션 vs 채팅·클레임; join opens read-only thread (C/chat/ChatThreadScreen.tsx:14); backend POST :58 unused. | #792 |
| a-claim | Claim mediation | OPEN-PR #792 | History with 원문 보기, questionnaire C/claims/ClaimScreen.tsx:26,44,48,59. Gaps: no left claim queue pane, no admin message box (both-language translation), no 판매자 의견 요청, no 판단 panel layout. | #792 |
| a-force-refund | Discretionary refund request | OPEN-PR #792 | Inline form C/claims/DiscretionaryRequest.tsx:10 -> B/returns/api/AdminDiscretionaryRefundController.java:38. Gaps: P is danger modal with kv (주문 + 금액, 환불 수단 card brand/last4, 판매자 정산 차감), button 승인 요청; main has editable amount + 재무 승인 요청. | #792 |
| a-refunds | Refund history, resend, approvals | OPEN-PR #790 | Order-id lookup, PG check, resend, approvals C/screens/Finance.tsx:18-120, C/claims/DiscretionaryApprovals.tsx:9 -> B/payment/api/AdminRefundController.java:35-50. Gaps: no recent-cancellations table (취소 일시, 주문, 수단, 금액, 승인번호, 도움 요청 10영업일 경과); no tabs 환불 / 직권 환불 승인 n / 정산; screen gated ADMIN so FINANCE (재무) cannot open it (C/auth/policy.ts:54). | #790 (owner hold) |
| a-settle | Weekly statement and payout | OPEN-PR #790 | C/screens/Finance.tsx:142-200 -> B/settlement/api/AdminSettlementController.java:56,66,79; batch button C/screens/Payouts.tsx:49,62. Gaps: one all-seller aggregate, no per-seller rows (건수, 판매금액, 수수료, 보류, 지급액); week is a date input not "12/14 (월) 지급분 · 12/1–12/7 구매확정" select; buttons 명세서 생성/정산서 저장/지급 배치 제안 vs 정산서 생성/지급 처리 (n곳); FINANCE blocked (ADMIN gate; no finance:settlement:write). | #790 (owner hold) |
| a-community | Community reports, sanctions | OPEN-PR #794 | C/screens/Community.tsx:19-88 -> B/community/api/AdminCommunityController.java:41-83. Gaps: no tabs 신고 n / 자동 숨김 n / 운영 계정 글; no 포인트 column or 삭제·회수 label; labels 복원/7일 게시 제한/게시 정지 vs 복구/작성자 글쓰기 제한 (7일)/작성자 정지; title 커뮤니티 운영 vs 커뮤니티. | #794 |
| a-seed | Operator seed posts, pin | OPEN-PR #794 | MISSING on main: no seed/pin endpoint (B/community/api/AdminCommunityController.java has none), no screen | #794 |
| a-members | Member search (masked) | PARTIAL | Columns 회원번호/이름/이메일/전화/국가/가입/주문 + 개인정보 보기 C/userLookup/UserLookupScreen.tsx:27,87 -> B/user/api/AdminUserController.java:71. Gaps: 탈퇴 처리 missing; nav label 사용자 조회 (plus separate 사용자 role screen) vs 회원. | #674 |
| a-member-reveal | PII reveal reason | OPEN-PR #674 | Reveal with reason C/userLookup/RevealPanel.tsx:24-58 -> B/user/api/AdminUserController.java:102. Gaps: free-text reason, P has radio presets 배송 문의 응대 / 결제·환불 확인 / 수사기관 요청 / 기타 with 열람 button; extra step-up code. | #674 |
| a-notices | Notice composer (consumer/seller) | OPEN-PR #794 | MISSING on main: no route in C/router.tsx:110-155, no admin notice controller in B/ | #794 (delivery not wired), #674 |
| a-reco | Reco weights, explore slot | PARTIAL | C/reco/RecoSettingsScreen.tsx:34-97 -> B/recs/api/AdminRecoController.java:29,35. Diffs: 같은 판매자 and 인기도 상한 are fixed text (C/reco/RecoSettingsScreen.tsx:97), P shows them as fields; preview footer "클릭률 (7일) · 탐험 칸" missing. | #794 |

### Console: user stories

| ID | Requirement (<=12 words) | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| A-01 | Add admin with 총괄/검수/CS/재무, 2FA, action history | PARTIAL | 2FA login + Security enrolment C/auth/LoginPage.tsx:62-77, C/screens/Security.tsx:31,120; audit C/screens/Audit.tsx. Gaps: roles STAFF/FINANCE/ADMIN/DEVELOPER only (C/auth/policy.ts:3), no 검수/CS split; no add-admin flow; newly granted non-developer staff cannot complete first 2FA enrolment (B/auth/internal/StaffLoginService.java:131-137 only TOTP-enrolled staff get a challenge; enrolment session only for DEVELOPER bootstrap B/auth/internal/OtpLoginService.java:76-78) | #785, #781 |
| A-02 | View documents, approve/reject with reason | OPEN-PR #764 | Approve/reject C/screens/SellerApplications.tsx:57-81 -> B/seller/api/AdminSellerController.java:71,77. Gap: KYC summary only, no document view; #808 seller upload merged but no staff read path | #764, #766, #676 |
| A-03 | Seller contact phone and email | DONE | C/screens/SellerMetricsPanels.tsx (ops.sellers.contact.*) -> B/seller/api/AdminSellerController.java:51 | #791 |
| A-04 | Quality metrics; warn, exposure limit, suspend | OPEN-PR #791 | Metrics B/seller/api/AdminSellerController.java:57; sanctions B/trust/api/AdminSanctionController.java:34. Gaps: no avg response time, no shipping delay, no exposure-restriction sanction | #791 |
| A-05 | Products by date with translation and size conversion | PARTIAL | C/screens/TodayProducts.tsx:56-115 -> B/catalog/api/AdminProductController.java:54. Gap: no original vs translated title pair; screen not reachable from sidebar | #775 |
| A-06 | Delete with reason, hidden, seller alimtalk, orders kept | DONE | C/ops/DeleteProductButton.tsx -> B/catalog/api/AdminProductController.java:92; B/notify/internal/ProductTakedownNotifications.java (alimtalk send needs SOLAPI keys: OWNER-BLOCKED) | |
| A-07 | Reported products: delete or keep | DONE | C/trust/ReportedProductsTab.tsx:12,50,75 -> B/trust/api/AdminTrustController.java:39,46 | |
| A-08 | Commission per category, date, increase after 30 days | DONE | C/screens/Fees.tsx -> B/settlement/api/AdminFeePolicyController.java:44,50; launch 3% M/V10364__launch_commission_3pct.sql | |
| A-09 | Payment fee per method, same rules | DONE | B/settlement/api/AdminFeePolicyController.java:60-82 | |
| A-10 | Auto notice and change history | DONE | B/settlement/internal/FeePolicyAdminService.java:100,126; history tab C/screens/Fees.tsx (fees.history) | |
| A-11 | Coupon: target, fixed/percent, min order, period, quantity | PARTIAL | B/promo/api/PromoAdminController.java:56. Gap: audience (전체/신규/설문 완료/카테고리/판매자) absent in CreateCouponRequest B/promo/api/PromoDtos.java:74-89; IR 관-01 first-purchase coupon cap/min editable only as a normal coupon | |
| A-12 | Points per activity, daily limit, validity | DONE | C/screens/Points.tsx:18-28 -> B/loyalty/api/AdminPointsController.java:45,51 (IR 관-02 % rule not reflected: see IR-1) | #775 |
| A-13 | Auto reclaim on hide/delete, manual reclaim | DONE | B/loyalty/internal/LoyaltyListeners.java:63-70; manual B/loyalty/api/AdminPointsController.java:82 | #791 |
| A-14 | Four tracking anomaly lists | DONE | C/screens/Orders.tsx:23-45 -> B/order/api/AdminOrderController.java:58,65 | |
| A-15 | 24-business-hour overdue chats, join, call seller | OPEN-PR #792 | B/chat/internal/ReplyDeadlineService.java:35; list C/chat/ChatEscalationScreen.tsx. Gap: admin cannot post in the chat (read-only C/chat/ChatThreadScreen.tsx:14) | #792 |
| A-16 | Mediate help request; discretionary refund with finance approval | PARTIAL | Request/approve B/returns/api/AdminDiscretionaryRefundController.java:38-67; UI C/claims/*. Gaps: approvals live in /finance which is ADMIN-gated (C/auth/policy.ts:54), so 재무 cannot approve in the console; P layout (#792) | #792 |
| A-17 | Order search by number, member, seller, tracking | DONE | C/screens/OrderSearch.tsx -> B/order/api/AdminOrderController.java:37-51 | |
| A-18 | Cancel approval no./time, resend certificate | PARTIAL | B/payment/api/AdminRefundController.java:35-50; C/screens/Finance.tsx (fin.refunds.*); also drawer C/orders/OrderDetailPanel.tsx. Gap: per-order lookup only, no refund history list; FINANCE gated out | #790 |
| A-19 | Weekly statement (paid − fees), payout | PARTIAL | B/settlement/api/AdminSettlementController.java:56-85; maker-checker B/settlement/internal/PayoutService.java:25. Gaps: aggregate statement, no per-seller rows; FINANCE lacks finance:settlement:write (M/V10365__finance_payout_maker_checker.sql:4-9) and /finance screen | #790 (owner hold) |
| A-20 | Reported posts hide/delete, write restriction, suspension | DONE | B/community/api/AdminCommunityController.java:41-83; C/screens/Community.tsx (labels: see a-community) | #794 |
| A-21 | Operator seed posts, pin to top | OPEN-PR #794 | Missing on main | #794 |
| A-22 | Member search, masked PII, reveal with reason, logged | DONE | C/userLookup/RevealPanel.tsx:24-58 -> B/user/api/AdminUserController.java:71,84,102 | #674 |
| A-23 | Consumer (auto-translated) and seller notices | OPEN-PR #794 | Missing on main. #794 stores notices but does not deliver (no inbox fan-out, no seller alimtalk) | #794 |
| A-24 | Reco weights, explore ratio, new-product window | DONE | C/reco/RecoSettingsScreen.tsx:34-97 -> B/recs/api/AdminRecoController.java:29,35 | |

### Console: flows / test-guide / design-fix / mockup-diff / improvement-report items

Numbering: FLOW-n.s = flows.csv flow n (document order 1-14), step s. TG-R# = test guide "requests to developer" list 1-6; TG-B# = "problems to fix" list 1-7; TG-U# = "found on actual screens" list 1-11; TG-K = checklist section 7 / not-implemented table. DF-P4-# = design fix P4 rows; DF-P0-1. MD-# = mockup-vs-app console findings in document order. IR-# = improvement-report admin items in document order. BRIEF-D# developer section, BRIEF-M# manager app.

| Source | Item | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| FLOW-8.3-8.5 | Rejected claim -> a-claim -> a-force-refund -> a-refunds | PARTIAL | API path complete (B/returns/api/AdminDiscretionaryRefundController.java:38-67); finance approval UI ADMIN-gated; screen diffs in a-claim/a-force-refund/a-refunds | #792, #790 |
| FLOW-10.6-10.7 | Overdue chat -> a-chats -> a-claim (admin joins) | PARTIAL | Admin cannot send a message in the joined chat | #792 |
| FLOW-11.2 | Admin rejection reason shown verbatim to seller | DONE | Reason stored as reviewNote B/seller/api/AdminSellerController.java:77; ReasonModal copy says so C/screens/SellerApplications.tsx:72-74 | |
| FLOW-13.1-13.4 | a-dash -> a-today -> a-delete -> seller alimtalk | PARTIAL | Delete + notification DONE; a-today not reachable from dashboard tile (opens /review) or sidebar; alimtalk delivery OWNER-BLOCKED (SOLAPI keys) | #775 |
| FLOW-14.1-14.3 | a-fee -> a-fee-confirm -> a-payfee -> seller notice | DONE | C/screens/Fees.tsx; B/settlement/internal/FeePolicyAdminService.java:100,126; seller read B/settlement/api/SellerSettlementController.java:55 | |
| TG-R3 | stg 연동 설정: Toss test_ck/test_sk, mode test | DONE | C/settings/integrations/IntegrationsScreen.tsx:114 (VendorCard); keys B/system/registry/SettingCatalog.java:237-238 (+ secret_key, payout keys); encrypted B/system/IntegrationSecrets.java:92. stg itself OWNER-BLOCKED (no AWS) | |
| TG-R4 | Four test accounts incl. 2 admins (propose vs approve) | PARTIAL | Roles grantable from C/screens/Users.tsx:50-66; no add-admin flow; second admin cannot enrol 2FA (TG-R5); stg OWNER-BLOCKED | #785 |
| TG-R5 | Admin 2FA (OTP or passkey) enrolment for admin accounts | PARTIAL | Signed-in enrolment C/screens/Security.tsx:31-118 -> B/auth/api/StaffMfaController.java:26,32; first sign-in enrolment only DEVELOPER (B/auth/internal/OtpLoginService.java:76-78, StaffLoginService.java:131-137). Newly granted ADMIN/FINANCE/STAFF are locked out | none |
| TG-R6 | Way to skip 24h new payout-account hold for testing | MISSING | Hard-coded B/settlement/internal/PayoutPolicy.java:19; no stg/dev setting | none |
| TG-B4 | Launch commission 3% not 4% | DONE | M/V10364__launch_commission_3pct.sql | |
| TG-B5 | 재무 role can process refunds and payouts | PARTIAL | Backend payout propose/approve + refund read granted (M/V10365__finance_payout_maker_checker.sql:4-9). Gaps: console /finance and /fees min ADMIN (C/auth/policy.ts:53-54); FINANCE lacks finance:settlement:write for weekly statement and payout-batch (B/settlement/api/AdminSettlementController.java:67,81) | none |
| TG-TIP | Payout: admin A proposes, admin B approves, same person blocked | DONE | B/settlement/internal/PayoutService.java:25 (four-eyes); C/screens/Payouts.tsx:26-62 | |
| TG-U4 | Console login (cookie vs token) | DONE | Bearer from memory + refresh cookie C/api/client.ts:40-62, C/auth/staffToken.ts:1-34 | |
| TG-U5 | 지급 묶음 만들기 button | DONE | C/screens/Payouts.tsx:49,62 -> B/settlement/api/AdminPayoutController.java:59; weekly C/screens/Finance.tsx:194 | |
| TG-U6 | Admin OTP enrolment screen | PARTIAL | See TG-R5 | |
| TG-U7 | Dashboard "문제가 발생했어요" | DONE | B/console/api/AdminDashboardController.java:21 serves C/screens/Dashboard.tsx:23 (not live-verified) | |
| TG-U10 / DF-P0-1 / MD-1 | No raw i18n keys (cn.adminChip, fees.title, fin.title, lang.title, st.PROPOSED) | PARTIAL | All static console keys resolve in en and ko (scripted check, 0 missing); listed keys present. Remaining: dynamic `roles.FINANCE` missing in I/locales/en.json, ko.json (AdminAccounts, Users, Shell footer) | none |
| TG-K A-01/A-02/A-17/A-18/A-19 | Checklist section 7 + 6 | see stories | A-01 PARTIAL, A-02 OPEN-PR, A-17 DONE, A-18 PARTIAL, A-19 PARTIAL | |
| TG-K not-impl | A-08..A-13, A-18, A-20, A-21, A-23, A-24 listed as missing | see stories | Now DONE: A-08, A-09, A-10, A-12, A-13, A-20, A-24; still open: A-18, A-21, A-23 | |
| DF-P4-2 | Console Korean, dark sidebar, logo, ADMIN chip, menu order as P | PARTIAL | Korean, sidebar, chip DONE (chrome notes); menu set/order/labels not P; chip #D92D20 vs #F04438 | #775 (merges coupon/points nav only) |
| DF-P4-3 / MD-2 | Dashboard KPI cards + 14-day charts; fix dashboard API | PARTIAL | Cards and charts present (a-dash); label/accent/target diffs listed in a-dash | |
| DF-P4-4 / MD-3 | No "Demo role" picker, no developer e-mail in sidebar | DONE | Shell has neither (C/ui/Shell.tsx:47-63); no demo module in C/ | |
| MD-4 | No glass, gradients, pink-filled active menu in console | DONE | C/index.css:110-124 flat; active #ffffff1f | #737 |
| MD-5 | Logo, not "K KOVIL" | DONE | C/ui/KovilWordmark.tsx in sidebar and login | |
| IR-1 (관-01, 관-02) | 혜택 정책 screen: first-purchase coupon %, cap, min, dup toggle; review/OOTD points 5% of payment, max 1,000P, <10,000 KRW text only; change log; monthly cost vs commission line | MISSING | Points policy is fixed amounts (B/loyalty/api/LoyaltyAdminDtos.java:18-27), no % / cap / threshold; no cost-vs-revenue line. Note: P a-points and SP 2.14 still show fixed amounts; IR says plan v3 pending. Owner to confirm which wins | none |
| IR-2 (관-07) | Admin home: this month's translation cost | MISSING | Not in AdminDashboard; only budget settings ai.monthly_budget_krw in B/system/registry/SettingCatalog.java | none |
| IR-3 (관-10) | Review report -> up to 30-day temp hide -> appeal -> admin decision | PARTIAL | Review report queue C/screens/ReviewReports.tsx -> B/review/api/AdminReviewController.java:39-56; no 30-day temporary hide or review appeal step | none |
| IR-4 (관-06) | Stronger onboarding checklist | PARTIAL | Reject presets only; no review checklist on applications (C/screens/SellerApplications.tsx) | #766 |
| IR-5 (고-13) | Help / Chat with Kovil linked to admin CS list | PARTIAL | Support queue exists C/support/SupportQueueScreen.tsx; not in P menu; customer side out of scope | |
| IR-6 (판-13) | Admin manual-check list for unsupported carriers | MISSING | No admin view of orders with unsupported carriers | none |
| IR-7 (확-01/04) | Seller coupon and KOVIL coupon never stack | PARTIAL | Stacking is an admin toggle (C/promo/StackingRuleToggle.tsx, setting coupon.stacking_mode); IR decides fixed no-stack (phase 2 item, seller coupons are phase 2) | |
| BRIEF-D1 | Developer-only section, role-gated DEVELOPER > ADMIN > STAFF | PARTIAL | Flags DEVELOPER (C/auth/policy.ts:64), critical settings DEVELOPER only (C/auth/policy.ts:22-24, B/system/CriticalGuard.java); but no grouped "개발자" section: settings/integrations/health/security mixed into the 34-item ops menu, gated ADMIN (C/auth/policy.ts:59-61) | |
| BRIEF-D2 | Integrations: encrypted, write-only/masked keys | PARTIAL | FieldCipher envelope + last4 only (B/system/IntegrationSecrets.java:92-106; C/settings/integrations/integrations.ts:16-26); live-mode typed confirm. Vendors present: Toss (incl. payout, webhook), SOLAPI (SMS/AlimTalk), juso, Kakao Local, Kakao/Google/Apple login (B/system/IntegrationVendor.java). Missing: Turnstile (site key is env-only B/system/live/PublicConfigService.java:42), translation provider, object storage, courier tracking, email (SES), push (Expo/FCM/APNs) | |
| BRIEF-D3 | App branding: logo, app name, social/store links, support contacts, terms/privacy URLs, allowed colours | PARTIAL | Present: store.name, store.support_email/phone, brand.primary_color/action_color, brand.logo_asset_id, brand.theme_preset (B/system/registry/SettingCatalog.java:67-84). Gaps: defaults are old palette #5B3FD6 / #FFB547 and preset "kovil-glass" (contradict v1.3 pink #FF3E8A / black #111, no glass); no logo upload widget; no social links, App Store/Play links, terms/privacy URLs; no allowed-colour list | |
| BRIEF-D4 | Feature flags | PARTIAL | C/screens/Flags.tsx -> B/system/api/FeatureFlagController.java:31,37 (DEVELOPER). No flag is exposed to clients (LiveAudience flag sets empty, B/system/live/LiveAudience.java:12-36) | |
| BRIEF-D5 | Public runtime config read by clients, no rebuild | PARTIAL | /v1/config/public + SSE B/system/api/PublicConfigController.java (ETag 30 s). Customer app reads only Toss client key and Turnstile key (apps/customer/src/payment/toss.ts:38, apps/customer/src/turnstile/index.ts:11); store.name/brand colours exposed but not applied by any client; seller center and web do not consume brand/links | |
| BRIEF-D6 | Reference PLAN-final "setup cards" parity: per-integration card with test, first save by developer, notify second person, bundle check | PARTIAL | Vendor cards with test probe (B/system/api/IntegrationController.java:41) and change-request cooldown (B/system/api/ChangeRequestController.java:53,75). Missing: second-person notification of developer actions, CI check that customer/seller bundles contain no /v1/admin paths, app-store/domain link cards | |
| BRIEF-M1 | KOVIL Manager mobile app (Expo, iOS+Android, role-gated) | MISSING | apps/ has console, customer, seller, web only; console is a PWA (apps/console/vite.config.ts:15), not Expo. Needed sections: see manager list below | none |

Manager app sections it needs (same APIs; SP 2.8 permission column; SP says console is PC web with CS screens responsive, so mobile scope centres on CS):
1. Sign-in with passkey/TOTP (StaffAuthController), session refresh, push registration.
2. Dashboard KPI cards (all roles): /v1/admin/dashboard.
3. Today's products + delete with reason (총괄, 검수): /v1/admin/products/registered, /{id}/takedown; reported products keep/delete (/v1/admin/trust/reports).
4. Seller applications approve/reject with reason and document view (총괄): /v1/admin/seller-applications/*; seller detail call/e-mail (총괄, CS): /v1/admin/sellers/{id}/kyc.
5. Invoice monitor + order search/detail (CS): /v1/admin/orders, /anomalies, /anomalies/counts, /{id}, /{orderId}/payments.
6. Overdue chats: list, join and reply, call seller (CS): /v1/admin/chat/escalations/*.
7. Claim mediation + discretionary refund request (CS): /v1/admin/returns/{id}, /discretionary-refunds.
8. 재무: discretionary refund approve/reject, payout approve/reject with step-up, refund lookup/resend (/v1/admin/discretionary-refunds/*, /v1/admin/payouts/{id}/approve, /v1/admin/refunds/*). Owner to confirm finance on mobile (SP: console is PC web).
9. Community reports hide/delete/restrict (CS): /v1/admin/community/*.
10. Member search + PII reveal with reason (총괄): /v1/admin/users/search, /pii-reveal.
11. Notices publish (총괄) once A-23 lands.
Exclude from mobile: fees, coupons, points policy, reco weights, settings/integrations/flags/branding (developer), audit, analytics.

### Console: newest company files vs repo docs

- docs/00-decisions.md ADR-065 (English default in every app incl. console, lines 350, 676) contradicts DF P4-2 and MD (console and seller center Korean). Company wins; main already defaults Korean (C/i18n/index.ts:65).
- ADR-056/ADR-074 role model (STAFF, FINANCE, ADMIN, DEVELOPER; ADMIN labelled 오너) vs SP 2.5/2.8 four admin roles 총괄, 검수, CS, 재무 with per-menu permissions; SP gives 재무 결제수수료 and 환불·정산, which main gates to ADMIN.
- docs/spec/mvp-coverage.md (cited by the test guide as "133 items, done 5") is stale: A-08..A-10, A-12, A-13, A-20, A-24 are built; it lists A-12 missing (line 141).
- Old cov-admin.md ADM-24 called Korean default a bug; it is required. Its A-19 DONE and A-16 DONE ignored the FINANCE gate (TG-B5).
- Seller-funded coupons and the 판매자 쿠폰 검토 tab (docs ADR-075, phase-2 docs) contradict P/SP MVP "coupons issued by admin only, cost borne by KOVIL"; IR 확-01/04 makes seller+KOVIL stacking forbidden, so the stacking toggle should not be a free choice.
- docs/design/company/prototype-screens.md lists the same 29 a- screens (no new IDs in the Dec 13 prototype). Repo docs do not record IR 관-02 (points as 5% of payment) or IR 관-07 (translation cost on admin home).

### Console: open PR verdicts

| PR | Verdict | Why (one line) |
|---|---|---|
| #794 | STILL-NEEDED | Only path to A-21/A-23 and a-community tabs; CONFLICTING, migrations V10393-V10395 collide with #785 V10393 and must be renumbered; notice delivery (inbox + seller alimtalk) still unwired. |
| #792 | STILL-NEEDED | Closes a-chats/a-claim/a-force-refund layout and admin reply (A-15); MERGEABLE; body says "no backend change" but diff touches chat/returns backend, so re-review before merge. |
| #790 | STILL-NEEDED | Owner hold. a-refunds/a-settle tabs needed; its own body says settlement stays one all-seller row, which still misses P per-seller rows; CONFLICTING. |
| #791 | STILL-NEEDED | A-04 avg response, open orders, exposure restriction (owner-scoped); CONFLICTING; migration V10396 must stay above main max at merge. |
| #785 | STILL-NEEDED | 검수/CS presets + 재무 map SP roles; MERGEABLE; but add-admin is DEVELOPER-only while P/SP let 총괄 add admins, migration V10393 clashes with #794, and it does not fix first-time 2FA enrolment. |
| #781 | STILL-NEEDED | Implicit ADMIN/DEVELOPER grants keep new permissions reachable; MERGEABLE; merge before #785 (both edit RolePermissionService). |
| #775 | STILL-NEEDED | One 쿠폰·포인트 screen with tabs and 수정됨 count match P nav; CONFLICTING and stacked on #772. |
| #766 | STILL-NEEDED | a-sellers tabs, counts, split pane; CONFLICTING; depends on #764; P 통장 사본 doc still absent. |
| #764 | STILL-NEEDED | Staff KYC document view (step-up, audit, 5-min links) is the A-02 gap; CONFLICTING; must also serve #808 SELLER_DOC uploads. |
| #737 | STILL-NEEDED | Modal radius and select control fit P, but scrim set to #00000080 (50%) while P app.css:290 `.pdim` is #0006 (40%); fix value before merge. |
| #676 | STILL-NEEDED | S-35 admin withdrawal completion still needed; its A-02 document preview is SUPERSEDED by #764/#766; migration V10390 is below main max V10392, renumber. |
| #674 | STILL-NEEDED | Diff now only console member tools (reveal presets, reveal log, withdrawal = a-members 탈퇴 처리 + a-member-reveal); body still describes seed/notices backend no longer in the diff (SUPERSEDED by #794). |

### Console: prioritised work list

- P0 — console — first-time 2FA enrolment for newly granted ADMIN/FINANCE/STAFF (invite or email-code enrolment session); today only DEVELOPER bootstrap can enrol (A-01, TG-R5, TG-U6, TG-R4)
- P0 — console — 재무 role: open /finance (refunds, discretionary approvals, weekly statement) and payout-batch for FINANCE; grant finance:settlement:write; fees screen 결제수수료 for 재무 per SP 2.8 (TG-B5, A-16, A-18, A-19)
- P0 — console — add `roles.FINANCE` (en, ko) and a test that every Role has a label (TG-U10, DF-P0-1)
- P0 — backend/developer — configurable 24h payout-account hold for stg/test (TG-R6)
- P1 — console — sidebar = P ANAV 13 items, order and labels; nav 오늘 등록 상품 -> /products/today; move dev/ops screens under a DEVELOPER/ADMIN section (DF-P4-2, MD, BRIEF-D1) [#775 partial]
- P1 — console — notices composer with consumer auto-translate preview, inbox fan-out and seller alimtalk (A-23, a-notices) [#794]
- P1 — console — seed posts and pinning; community tabs/labels/points column (A-21, A-20, a-seed, a-community) [#794]
- P1 — console — seller list tabs/counts/table + KYC document preview incl. 통장 사본 (A-02, a-sellers, a-seller-reject) [#764, #766]
- P1 — console — admin reply in joined chat, chat tabs/table, claim 3-pane, force-refund modal (A-15, A-16, a-chats, a-claim, a-force-refund) [#792]
- P1 — console — seller metrics avg response/shipping delay, 신규 상품 노출 제한 (14일) sanction (A-04, a-seller-detail, a-seller-sanction) [#791]
- P1 — console — per-seller weekly settlement rows, refund history list, finance tabs (A-18, A-19, a-refunds, a-settle) [#790 owner hold]
- P1 — console — 검수/CS role presets, 관리자 추가 by 총괄, role dropdown, Korean role names (A-01, a-admins) [#785, #781]
- P1 — console — coupon audience target; remove seller funding/review from MVP coupon screen; 비용 column (A-11, a-coupons)
- P1 — developer — integrations: Turnstile secret+site key, translation, storage, tracking, email, push vendors (BRIEF-D2)
- P1 — developer — branding: v1.3 defaults (#FF3E8A/#111, no kovil-glass), logo upload, app name, social/store links, terms/privacy URLs, allowed colours; expose in public config and apply in customer, seller, web (BRIEF-D3, BRIEF-D5)
- P1 — developer — expose client feature flags in public config and read them in apps (BRIEF-D4)
- P1 — manager app — new Expo app (iOS/Android) with role-gated CS/dashboard/approval sections listed above (BRIEF-M1)
- P1 — console — IR 관-02 혜택 정책 screen and IR 관-07 translation cost tile; owner confirms % vs fixed points (IR-1, IR-2)
- P1 — console — review report 30-day temporary hide + appeal (IR-3)
- P1 — console — member 탈퇴 처리, reveal preset reasons (a-members, a-member-reveal) [#674]
- P1 — console — a-today: original + translated title, category/seller filters, 수정됨 count (A-05) [#775]
- P2 — console — dashboard tile labels/accents/targets, claim objection sub-line (a-dash)
- P2 — console — invoice monitor title, shop name and carrier columns; order search single box (a-invoice, a-order-search)
- P2 — console — login card per P (2단계 인증 title, 6 OTP boxes, footnote) (a-login)
- P2 — console — ADMIN chip #F04438, top-bar bell, sidebar footer "2단계 인증 완료", modal scrim #0006 (chrome) [#737 needs value fix]
- P2 — console — a-fee calendar + order-time note; a-points inline table; a-reco same-seller/popularity fields and CTR line; a-points-reclaim title/target line (a-fee, a-points, a-reco, a-points-reclaim)
- P2 — console — admin list of orders with unsupported carriers; onboarding checklist (IR-6, IR-4)

Counts. Screens (29): DONE 4, PARTIAL 12, OPEN-PR 13, MISSING-only-on-main 0 (a-seed, a-notices counted as OPEN-PR #794). Stories (24): DONE 13, PARTIAL 6, OPEN-PR 5. Section 3 (38 rows): DONE 11, PARTIAL 20, MISSING 5, plus 2 TG-K cross-reference rows (not counted).

---

## Part 4 — Backend rules + test guide + design system

_Coverage v2: Backend + test guide + design system (origin/main 3878fde4a, audited 2026-12-13)_

Sources (company only, per binding clarification): SP = txt/코빌 서비스 최종 기획안.txt (cite "SP §x.y" + txt line), IR = txt/코빌_개선리포트.txt (decision codes 고-/판-/관-/공-/확-), TG = txt/코빌 기능 테스트 가이드 & 유저 스토리 체크리스트.txt, DM = zip1/kovil-mvp-prototype/kovil-design-mvp.md v1.3, LG = zip2/코빌_디자인/브랜드/로고_시안.html. IR overrides SP where they differ (IR is the owner's later answer sheet).
Path prefixes: `B` = backend/kovil-app/src/main/java/com/kovil, `M` = backend/kovil-app/src/main/resources/db/migration, `R` = backend/kovil-app/src/main/resources, `CU` = apps/customer, `SE` = apps/seller, `CO` = apps/console, `WE` = apps/web, `UI` = packages/ui.
Old cov-rules.md rows R-01..R-06 were re-cited from the company txt and re-checked; R-04 changed PARTIAL -> DONE (notify listener now on main).

### Backend: service-plan rules

| ID | Rule (<=14 words, cite plan section) | Phase | Status | Evidence or gap | PR |
|---|---|---|---|---|---|
| BR-01 | Sales commission 3% default, every category (SP §1.5 L588-595, §2.9 L1862) | MVP | DONE | M/V10364__launch_commission_3pct.sql:4-5 (300 bp row supersedes V14 400 bp); TG bug 4 closed | - |
| BR-02 | Commission set per category and applied at settlement (SP §1.5, §2.8 판매수수료, A-08) | MVP | PARTIAL | FeePolicyRepository.java:20-28 can pick a category row, but B/settlement/internal/SettlementService.java:56 always calls `policies.current(null, …)`, so category rates are never used | - |
| BR-03 | PG fee per payment method (overseas/Korean card/transfer), separate from commission (SP §1.5, §2.9 L1860-1866) | MVP | PARTIAL | Per-method rates exist M/V7025__fee_policy_admin.sql:24-27 (340/220/150 bp, placeholders) but B/settlement/internal/FeeCalculator.java:12 uses flat `pgPassThroughBp` (150 bp, V10364:5); `payment_method_fee_policy` never read at settlement. Real rates OWNER-BLOCKED (Toss contract) | - |
| BR-04 | Both rates snapshotted at order; settlement uses snapshot (SP §1.5 L594, §2.9 L1868) | MVP | PARTIAL | Snapshot written per seller line at payment confirm (SettlementService.java:56-61 `insertPending(..., policy, split)`), but values inherit BR-02/BR-03 errors | - |
| BR-05 | Rate decrease immediate, increase only after 30-day notice (SP §1.5, §2.9, A-08) | MVP | DONE | B/settlement/internal/FeeChangeRules.java:11,19-32 used by FeePolicyAdminService | - |
| BR-06 | Fee change auto-notifies sellers (notice + AlimTalk) and keeps history (SP §2.8, A-10, S-34) | MVP | PARTIAL | Listener B/notify/internal/FeeChangeNotifications.java:31-51 enqueues COMMISSION_CHANGED / PAYMENT_FEE_CHANGED to sellers with LIVE products; AlimTalk template codes OWNER-BLOCKED (Kakao approval); seller notice board (공지) not on main | #769 |
| BR-07 | Payment fee editable by 총괄 and 재무 (SP §2.8 결제수수료 권한) | MVP | PARTIAL | `settlement:fee:manage` granted to ADMIN only (M/V7025__fee_policy_admin.sql:3,7); FINANCE cannot edit payment-method rates | - |
| BR-08 | Sale amount = item price + shipping before coupon/points; seller gets it minus fees (SP §2.9 L1869-1871) | MVP | PARTIAL | **Money bug:** settlement gross is `seller_orders.subtotal_krw` = items only (B/order/internal/OrderRepository.java:88-96, SettlementService.java:59); buyer-paid shipping is booked as platform revenue (B/settlement/internal/LedgerJournals.java:16-17), so the seller is never paid shipping. Coupon/points discount is borne by Kovil (gross is pre-discount) = OK | - |
| BR-09 | Cancel/refund: no commission; PG fee returned as PG refunds (SP §2.9 L1872) | MVP | DONE | Pro-rata fee reversal B/settlement/internal/SettlementPosting.java:64-99, `cumulativeFeeShare` :104-109 | - |
| BR-10 | Weekly settlement of purchase-confirmed orders (SP §2.13 구매확정 row, A-19; IR 판-08) | MVP | DONE | WeeklyStatementJob.java:25 (Mon 06:00 KST); release on confirm SettlementService.java:66-68, auto release DELIVERY_HOLD 7 d :25 | - |
| BR-11 | Payout: one admin proposes, a different one approves (SP §2.8 환불·정산; TG tip) | MVP | DONE | B/settlement/internal/PayoutService.java:135-137 proposer≠approver; FINANCE may propose/approve M/V10365__finance_payout_maker_checker.sql:3-10 | - |
| BR-12 | Payout account 24 h hold after registration/change (TG setup 6, security policy) | MVP | DONE | PayoutPolicy.java:19,39-41; PayoutService.java:144-147. Not in SP; only TG mentions it. Extra rule not in any company file: interim cap ₩1,000,000/month until full approval PayoutPolicy.java:16 | - |
| BR-13 | Seller statement download, per-order commission/PG fee lines (SP §2.7 매출·정산, S-33) | MVP | DONE | B/settlement/api/SellerSettlementController.java:61 `statement.csv`; StatementCsv.java | - |
| BR-14 | Order flow PAID→PREPARING→SHIPPED→DELIVERED→CONFIRMED only (SP §2.13 L2064-2100) | MVP | DONE | B/order/internal/OrderState.java NEXT map | - |
| BR-15 | Buyer cancel: instant before 주문 확인; after it, cancel request → seller approve/reject (SP §2.13, S-19, S-24, C-47) | MVP | PARTIAL | B/order/internal/OrderService.java:182-196, 198-211; approve :215-227. Gaps: multi-seller orders refused (:220-226); decision uses order-level rolled-up status, so a 2-seller order with one group PREPARING still cancels instantly; VA orders blocked (:200-205) | - |
| BR-16 | Reject cancel only if already shipped, tracking required (S-24) | MVP | DONE | B/order/api/SellerOrderController.java:115-122 + OrderDtos.java:187-188 | - |
| BR-17 | Dispatch deadline 2 business days, seller can extend per product (SP §2.13 L2068) | MVP | PARTIAL | Store-level default 2, max 7 B/seller/internal/StoreSettingsService.java:23-24; per-product extension and display on detail not found | #624, #670 |
| BR-18 | SHIPPED only after tracking API confirms the waybill (SP §2.13, S-20, S-21) | MVP | PARTIAL | B/shipping/internal/ShipmentService.java:51-59 validates format only; SellerOrderService sets SHIPPED before any carrier lookup; no "not found → reject" | #627 |
| BR-19 | Duplicate waybill refused, except same buyer + same address (SP §2.13; IR 판-05) | MVP | DONE | CombinedPacking + M/V9690__combined_packing_waybill.sql; SellerOrderService.java:135-139. "Repeat → warning" not implemented | - |
| BR-20 | Status and waybill per item, not per order (IR 판-06) | MVP | PARTIAL | Per-line shipment exists (SellerOrderController.java:90 `/items/{lineId}/shipment`), but cancel, sold-out and order status remain group/order level (OrderService.java:220-226, 285-293) | - |
| BR-21 | Tracking monitor: 4 anomaly types (SP §2.13 송장 감시, A-14) | MVP | DONE | B/order/api/TrackingAnomalyType.java (MISSING_ENTRY, NOT_COLLECTED_48H, DELIVERED_NO_COLLECTION, DUPLICATE_TRACKING); TrackingAnomaly.java:39 | - |
| BR-22 | Delivered-without-pickup holds confirmation and settlement; seller explanation (SP §2.13 L2097) | MVP | MISSING | Anomaly is only listed; no hold on PurchaseConfirmer or SettlementPosting | - |
| BR-23 | Overdue dispatch: buyer delay notice, seller AlimTalk, delay record (SP §2.13, S-22) | MVP | MISSING | TemplateKey SHIPPING_DELAYED defined but never enqueued (no caller in B/); no day-before reminder job | #627, #647, #658 |
| BR-24 | Auto purchase-confirm 7 days after delivery (SP §2.13; IR 고-21) | MVP | DONE | B/shipping/internal/PurchaseConfirmationJob.java:37,51 | - |
| BR-25 | Sold-out cancel: instant full (or partial) refund (SP §2.13 품절 환불 1-2, S-23) | MVP | PARTIAL | B/order/internal/OrderService.java:285-299: single-seller orders only, whole group only (no partial line), VA blocked | - |
| BR-26 | Sold-out: coupon returned +7 days, points restored at once (SP §2.13 step 3) | MVP | DONE | B/promo/internal/PromoService.java:193 `extendForSoldOut`; points via shared cancel path | - |
| BR-27 | Sold-out: buyer notice with similar products (SP §2.13 step 4) | MVP | MISSING | No sold-out template key; no similar-product payload | #647 |
| BR-28 | Sold-out rate >10% in 30 d → warning; 3 warnings → 14-day new-product exposure limit (SP §2.13 step 5; IR 판-03) | MVP | PARTIAL | Rule and ledger B/seller/internal/SellerPenaltyPolicy.java:15,22,24; SellerSoldOutService.java:53-55. EXPOSURE_BLOCK is never read by catalog/recs (no reference outside B/seller), so the limit is not enforced | #660 |
| BR-29 | Chat/claim reply deadline 24 business hours, then admin list + AlimTalk resend (SP §2.10) | MVP | PARTIAL | ReplyDeadlineService.java:56 escalates and notifies buyer (CHAT_ESCALATED); seller AlimTalk resend not found | #792 |
| BR-30 | Return confirmed → instant refund; auto refund 3 business days after return delivered (SP §2.10 L1951) | MVP | PARTIAL | Manual 반품 확인 → refund exists (SellerReturnService); **no auto-refund job** after return delivery (B/returns/internal has no scheduler) — legal deadline rule (전자상거래법 18조) unmet | - |
| BR-31 | Return costs by fault: change of mind/size = buyer round trip, defect/wrong/late = seller (SP §2.10 table) | MVP | PARTIAL | Fault split B/returns/internal/ReturnQuoteService.java:78-79; fee is a fixed ₩6,000 constant RefundCalculator.java:90, ignores the seller's 반품 배송비 store setting (S-05) | - |
| BR-32 | Return shipping deducted from refund (IR 고-17) | MVP | DONE | ReturnQuoteService.java:31,78-88 | - |
| BR-33 | Partial refund by payment-amount ratio; coupon not given back (IR 고-19) | MVP | PARTIAL | RefundCalculator.java:8-13 follows repo ADR-MRP-1 (keep coupon pro-rata while min spend holds, else withdraw), not the IR rule; refund-screen explanation line missing | - |
| BR-34 | Defect/wrong item return needs a photo (SP §2.10, C-56) | MVP | DONE | B/returns/internal/ReturnPolicy.java:35-38 | - |
| BR-35 | Return window and post-confirm defects via seller chat; Help "seller not responding" (IR 고-18) | MVP | PARTIAL | 7-day window for every reason ReturnPolicy.java:15; Help reason exists M/V9991__support_seller_no_response.sql; no path for defects found after 7 days other than chat | - |
| BR-36 | Points: 1P=₩1, use from 1,000P, 1P units, 1-year expiry (SP §2.14 L2130) | MVP | DONE | B/loyalty/internal/PointsPolicy.java:18-23; seed M/V10237__points_policy.sql:16-18 (min 1000, expiry 12 months) | - |
| BR-37 | Review points: 5% of paid amount, max 1,000P, <₩10,000 text review only (IR 관-02, replaces SP §2.14 table) | MVP | PARTIAL | Fixed 100/500/1,000/10P per SP table (V10237:18); IR rate rule absent | #596, #598 |
| BR-38 | Comment 10P, 10 per day, not on own post (SP §2.14) | MVP | DONE | V10237:18 (comment 10, daily max 10) | - |
| BR-39 | Reclaim points: post deleted within 30 d, hidden by admin, or order returned (SP §2.14 L2134-2135) | MVP | PARTIAL | LoyaltyListeners.java:57,66 reclaim on review delete / post removal; no listener for returns, so review/OOTD points survive a return | #791 |
| BR-40 | No purchase-amount accrual; no tier system (SP §2.14 L2144; SP 반영표 "등급 제도 삭제") | MVP | PARTIAL | Accrual off by default (LoyaltyListeners.java:86-90, LoyaltyPointsProperties.java:10), but Tier.java:5-6 + LoyaltyTierJob still run nightly and daily check-in reward (CheckinService, LoyaltyPolicy.java:13) exists — neither is in any company file | - |
| BR-41 | "Point review" label on rewarded reviews/OOTD (SP §2.14 L2136; DM 3.2) | MVP | PARTIAL | ReviewRepository.java:145 sets `points_rewarded`; label rendering is a customer-surface item | - |
| BR-42 | Coupons issued by admin only in MVP, cost borne by Kovil (SP §2.1, §2.8) | MVP | PARTIAL | Admin coupons exist (PromoAdminService); seller coupons (phase 2) are live on main: B/promo/api/SellerCouponController.java, PromoSellerService.java:37-40 | - |
| BR-43 | First-purchase coupon: max discount + min order, no quantity cap, dedupe switch (IR 관-01, 고-14) | MVP | PARTIAL | Survey coupon seed M/V1002__style_survey.sql:18-23 = 20%, cap ₩20,000, min ₩0 (IR example ₩5,000 / ₩30,000); no dedupe switch | #596 |
| BR-44 | 혜택 정책 screen: coupon/points rules, change log, monthly cost vs commission (IR 관-02) | MVP | MISSING | No benefits-policy endpoint or console screen (no "benefit" symbol in B/ or CO/) | #596, #775 |
| BR-45 | Best coupon auto-selected at checkout (SP §2.6 주문서) | MVP | DONE | CU/app/(shop)/checkout.tsx:11,85-86 `pickBestCombo` | - |
| BR-46 | Auto-check on registration: price, options, main photo, forbidden words; pass = live (SP §2.11; IR 판-02) | MVP | PARTIAL | Rules ImageRequiredRule, VariantRequiredRule, ProhibitedWordRule, RequiredLabelRule; ProductSellerService.java:195-209 goes LIVE. Conflict: measurements still **required** (ProductSellerService.java:199 `requireMeasurements`) although IR 판-02 made them optional | #624, #670 |
| BR-47 | Cosmetics labels incl. responsible seller and minimum remaining shelf life (SP §2.11; IR 판-12) | MVP | PARTIAL | M/V10060__registration_attributes.sql:23-29 (ingredients, expiry, manufacturer, distributor, volume); "minimum remaining period" field missing | #595 |
| BR-48 | Admin delete: 6 reasons, instant hide, AlimTalk, open orders continue (SP §2.11 L2035-2038) | MVP | DONE | B/catalog/api/TakedownReason.java (6 reasons); ProductTakedownNotifications.java:30 | - |
| BR-49 | Translate at registration, store; English stored, other languages on first view (SP §2.11; IR 고-03) | MVP | PARTIAL | Pipeline + cache B/translation/internal/DefaultTranslationApi.java:43-51, TranslationCache; only Fake/No providers implement TranslationProvider (no real vendor adapter). Vendor choice OWNER-BLOCKED (100-sample test, contract) | - |
| BR-50 | Image text OCR → translate → overlay; reuse by image hash (SP §2.11 table) | MVP | PARTIAL | ProductTranslationService.java:171-190 (translate, retranslate, skip); vendor adapter missing as BR-49 | #803 |
| BR-51 | Mask phone/address before translation; numbers/amounts kept as original (SP §2.10, §2.16) | MVP | DONE | B/translation/internal/PlaceholderMasker.java:10-14 | - |
| BR-52 | KR size → US/EU/UK/JP tables for tops, bottoms, shoes, underwear (SP §2.11) | MVP | PARTIAL | B/catalog/internal/SizeConversion.java:13,18-23 tops only. Data check: 77 maps to EU 38 / JP 11, smaller than 66 (EU 38–40 / JP 11–13) — table looks wrong | - |
| BR-53 | Standard colours with per-language names (SP §2.11) | MVP | DONE | M/V10355__product_standard_colour.sql | - |
| BR-54 | Home ranking 0.4/0.2/0.2/0.2, explore 1 in 5, seller caps 2/4, new 7 d, popularity p95 (SP §2.12) | MVP | DONE | B/recs/internal/RecoWeights.java:27; FeedRanker.java:17,21 | - |
| BR-55 | Community: forbidden-word check, 3 reports auto-hide (SP §2.14) | MVP | DONE | B/community/internal/ModerationPolicy.java:9; ProhibitedWordFilter.java | - |
| BR-56 | Review report → up to 30-day temporary hide → appeal → admin (IR 관-10) | MVP | MISSING | ReviewModerationService.java:74-83 only UPHOLD/DISMISS; no temp hide, no appeal | #598 |
| BR-57 | Report reason "someone else's photo" + point reclaim (IR 공-04) | MVP | MISSING | ReviewDtos.java:29-34 (SPAM, ABUSE, FAKE, PERSONAL_INFO, OTHER) | #598 |
| BR-58 | Review fit rating separate from stars (IR 공-01) | MVP | DONE | B/review/api/ReviewDtos.java:18,51,87 FitFeedback + distribution | - |
| BR-59 | Admin roles 총괄/검수/CS/재무; all admins 2FA; every action logged (SP §2.8, A-01) | MVP | PARTIAL | Role.java:4-12 = DEVELOPER, ADMIN, FINANCE, STAFF (검수 and CS are STAFF permission bundles, not selectable roles); TOTP/passkey StaffAuthController.java:50, PasskeyController.java:65; audit B/audit/AuditService | #785 |
| BR-60 | PII masked; reveal with reason, logged (A-22) | MVP | DONE | B/user/api/PiiRevealService.java:24,41 (reason + step-up + audit) | #674 |
| BR-61 | Sign-up: age 14+, required/optional consents, email verification, reset (SP §2.6, C-07..C-11) | MVP | DONE | B/auth/internal/SignUpPolicy.java:12,20-22; CustomerAuthController.java:93-133 | - |
| BR-62 | Login order Google, Kakao, Apple, Email (IR 고-02) | MVP | PARTIAL | Endpoints exist CustomerAuthController.java:72-86 (kakao, google, apple); button order is a customer-surface item | - |
| BR-63 | Account deletion from My (SP §2.2 step 12, C-74) | MVP | DONE | B/privacy/api/PrivacyController.java:95-115 (blockers + step-up deletion) | #656 |
| BR-64 | Seller withdrawal after orders/claims/settlement close; products hidden at once (S-35) | MVP | DONE | B/seller/internal/SellerWithdrawalService.java:22,64; B/catalog/internal/WithdrawalProductHider.java:19 | #676 |
| BR-65 | MVP methods: overseas card (Visa/MC/JCB/UnionPay, KRW, 3DS), Korean card, bank transfer (SP §2.9) | MVP | PARTIAL | M/V3000__payment_method_setting.sql:15-22 enables KAKAO_PAY, NAVER_PAY, TOSS_PAY (phase 2, SP §3.5.2) for MVP; B/payment/internal/PaymentMethodService.java:19,36-40 hides BANK_TRANSFER unless the **virtual-account** flag is on, and CU/src/payment/methods.ts:23-24 maps BANK_TRANSFER → VIRTUAL_ACCOUNT, so MVP 계좌이체 (Toss TRANSFER) is unavailable | - |
| BR-66 | Overseas card listed first (SP §2.9 L1832) | MVP | DONE | CU/src/payment/methods.ts:65-68 METHOD_ORDER, :82-85 default; server preselect PaymentMethodService.java:65-73 | - |
| BR-67 | Card decline: PG reason in user language + alternative methods (SP §2.9 L1839; IR 고-07) | MVP | MISSING | No failure-reason mapping in B/payment (no reason enum or translation) | #643, #687 |
| BR-68 | Overseas-card refund notice 3 times: before pay, after cancel, "refund not visible" (SP §2.9-2.10 tables) | MVP | PARTIAL | Pre-pay notice CU/src/payment/methods.ts paymentNotice OVERSEAS_KRW; cancel certificate with approval no B/payment/api/CancellationCertificate.java, resend AdminRefundController.java:50; 10-business-day help B/returns/internal/BusinessDays.java:39-42; certificate PDF and post-cancel push/email content unverified | #687 |
| BR-69 | Buyer pays no extra fee; fee never shown to customers (SP §2.9; IR 확-01) | MVP | PARTIAL | CU/src/components/PaymentMethodPicker.tsx:66 renders a PG-fee caption whenever `pgFeeBp` is non-null (currently null because V3000 rows have no fee_policy_id) — latent leak | - |
| BR-70 | Prices in KRW + chosen currency + USD (cards 2 lines, detail 3) (IR 고-16; DM §4) | MVP | MISSING | Currency preference stored CU/src/prefs/displayPrefs.ts:7, but no FX rate source in B/ or CU/ and no converted price anywhere | #687 |
| BR-71 | Address: English search via juso API, stored in Korean, detail = numbers only (IR 고-05) | MVP | PARTIAL | B/integration/juso/* adapter exists; digits-only detail warning is a customer-surface item. juso key OWNER-BLOCKED | - |
| BR-72 | Delivery memo chips + door code rendered in Korean on order Excel (IR 고-06) | MVP | DONE | B/order/internal/DeliveryMemo.java:13,36-40; ShippingLabelCsv.java:13 | - |
| BR-73 | Order Excel in courier upload format (receiver, phone, zip, address, detail, memo) (IR 대량 발송) | MVP | DONE | ShippingLabelCsv.java:13 header; SellerOrderController.java:58 | - |
| BR-74 | Seller AlimTalk: new order, chat, claim, dispatch deadline, product deletion, approval (SP §2.7, S-03, S-18) | MVP | PARTIAL | TemplateKey has SELLER_NEW_ORDER, PRODUCT_TAKEN_DOWN; no keys for new chat, new claim, deadline-eve, approval, warning. Kakao template approval OWNER-BLOCKED (AlimtalkTemplates.java) | #658, #652 |
| BR-75 | Customer AlimTalk in English, else email + app-install hint (IR 고-20) | MVP | PARTIAL | Per-language template codes supported AlimtalkTemplates.java; ChannelRouter falls back push→SMS→email; English templates OWNER-BLOCKED | - |
| BR-76 | PWA web push for installed PWA, email otherwise (SP §2.15) | MVP | MISSING | Only ExpoPushGateway; no Web Push/VAPID sender in B/notify | - |
| BR-77 | Seller identity before purchase; "Kovil is a mail-order intermediary" at checkout (IR 관-08) | MVP | PARTIAL | CU/app/(shop)/checkout.tsx:176 intermediary line; seller-info row on product detail not on main. Legal review OWNER-BLOCKED | #594 |
| BR-78 | Cosmetics "cannot be returned once opened" on detail and checkout (IR 고-15) | MVP | MISSING | Not found on main | #687 |
| BR-79 | Foreign-transfer notice in privacy policy (SP §1.6, §2.16) | MVP | OWNER-BLOCKED | Policy text needs legal; B/privacy has document store (PrivacyAdminController.java:52) | - |
| BR-80 | Chargeback/fraud left to PG; confirm 3DS, chargeback flow at contract (IR 관-04, 관-05) | MVP | OWNER-BLOCKED | Toss contract | - |
| BR-81 | Translation cost this month on admin home (IR 관-07) | MVP | MISSING | AdminDashboardService.java has no translation-cost figure | - |
| BR-82 | Seller staff roles; payout account and sales visible to owner only (S-04) | MVP | PARTIAL | PAYOUT_ACCOUNT_MANAGE gate SellerPayoutController.java:48-54; staff invitation pending | #621, #652 |
| BR-83 | Virtual account with auto-deposit, 24 h expiry, refunds to verified account (SP §3.5.1; IR 관-11) | P2 | DEFERRED | Phase 2. Code already on main behind flag `payment.virtual_account` (PaymentMethodService.java:19) | - |
| BR-84 | Easy pay (Kakao/Naver/Toss Pay), PayPal (SP §3.5.2; IR 5장) | P2 | DEFERRED | Phase 2 — but enabled on main (see BR-65) | - |
| BR-85 | Seller coupons, not combinable with Kovil coupons (SP §3.5.3; IR 확-04) | P2 | DEFERRED | Phase 2 — present on main (BR-42) without the no-stacking rule | - |
| BR-86 | Solution (ERP) integration, inventory sync, size info auto-link (SP §3.5.4; IR 판-07, 확-02) | P2 | DEFERRED | Phase 2. Seller solution-integration API already merged (#442) | - |
| BR-87 | Auto return pickup via courier integration (IR 고-17 2차) | P2 | DEFERRED | Phase 2. MVP copy-pickup-info done (#655) | - |
| BR-88 | Learning recommendations, seller mobile app, more UI languages (SP §3.5.5-3.5.7) | P2 | DEFERRED | Phase 2 | - |
| BR-89 | Share reward: ₩3,000 coupon (₩30,000+), 3,000P on confirm, 10/month cap, device/payment match blocks (SP §4.5.2; IR 확-05) | P3 | DEFERRED | Phase 3. Referral code present on main (LoyaltyLedger EARN_REFERRAL); IR drops the same-address condition | - |
| BR-90 | Ads (CPC) and live shopping removed from all phases (IR 5장, 확-06..09) | - | DONE | Nothing to build; repo ADR-088 matches. Residual: M/V90__app_launch_ads.sql (launch splash "ad", not CPC) — confirm with owner | - |

### Backend: user stories
Story rows (C-/S-/A-) are owned by cov2-customer, cov2-seller and cov2-admin. Backend-only verdicts for stories the test guide flags are in the TG table below (TG-C*).

### Backend + test guide + design system: test-guide / improvement-report / design items

Numbering: TG-S = "개발자에게 부탁할 것" setup asks 1-6; TG-T = test tips; TG-B = "직접 해본 결과" problems 1-7; TG-F = "추가로 찾은 문제" 1-11; TG-C = checklist lines in order (section.n); TG-N = "아직 구현 안 된 스토리" table rows. DS = design-system rules (DM), LG = logo/icon.

| Source | Item | Status | Evidence or exact gap | PR |
|---|---|---|---|---|
| TG-S1 | Fix 500 after login (cart/order/seller apply) | DONE | B/auth/internal/SubjectPrincipalConverter.java:38-56 maps JWT UUID sub → internal id before Actor.java:18 parses it (commit 159ae5f12) | - |
| TG-S2 | stg env with fake carrier and payout modes | PARTIAL | Code ready: MockCarrierTrackingAdapter.java:19-22 and MockPayoutGateway.java:15 default when provider unset; prod forces real R/application-prod.yml:20,23. Standing up stg = OWNER-BLOCKED (no AWS per brief) | #822, #823 |
| TG-S3 | Toss test keys (test_ck/test_sk) via console 연동 설정, mode=test | DONE | CO/src/settings/integrations/integrationsApi.ts:5 (toss vendor, SECRET write-only), integrations.ts:32-34 live-mode typed confirm; B/system/api/IntegrationController.java:22. Keys themselves OWNER-BLOCKED | - |
| TG-S4 | 4 test accounts (customer, approved seller, 2 admins) | OWNER-BLOCKED | docs/ops/stg-testing.md:17 says accounts live in the owner's sheet; no seed/bootstrap script on main | - |
| TG-S5 | Admin 2FA enrollment (OTP or passkey) | DONE | CO/src/auth/EnrollmentStep.tsx:24 (QR, confirm, recovery codes); LoginPage.tsx:115-117; PasskeyController.java:65 | - |
| TG-S6 | Way to skip 24 h payout-account wait for testing | MISSING | PayoutPolicy.java:19 is a hard constant; no stg property/flag or admin override | - |
| TG-T1 | stg waybill ending "D" → delivered in 1-2 min; same waybill twice refused | DONE | MockCarrierTrackingAdapter.java:25,38; duplicate check SellerOrderService.java:135-139 | - |
| TG-T2 | Toss test card completes without real approval | OWNER-BLOCKED | Needs Toss test keys (TG-S3) | - |
| TG-T3 | Fee check: 58,000 order → seller 54,810 (at 4%+1.5%) | DONE | At launch 3%+1.5% the expected payout is now ₩55,390 (1,740 + 870). Test guide figure is stale, not the code | - |
| TG-T4 | Payout: admin A proposes, admin B approves | DONE | BR-11 | - |
| TG-B1 | [Critical] Token user id UUID vs Long → 500 | DONE | as TG-S1 | - |
| TG-B2 | [Severe] One failed refund stalls all scheduled jobs (republish self-lock, 1 thread) | DONE | EventRepublishJob.java:44-57 advisory lock on its own connection, no @Transactional; scheduler pool 4 R/application.yml:15-18 | - |
| TG-B3 | Buyer can cancel instantly after 주문 확인 | PARTIAL | BR-15: fixed for single-seller orders; multi-seller orders still bypass or are refused | - |
| TG-B4 | Commission 4% | DONE | BR-01 | - |
| TG-B5 | Finance role cannot propose/approve payouts | DONE | M/V10365__finance_payout_maker_checker.sql:3-10 | - |
| TG-B6 | Order aggregate stays SHIPPED after confirm or return refund | PARTIAL | Confirm/delivery now sync: OrderRepository.java:254-257 called from PurchaseConfirmer.java:36, ShipmentService.java:100. Return refund never changes seller_orders/orders status (no RETURNED/REFUNDED move from DELIVERED in OrderState NEXT map); order stays DELIVERED/CONFIRMED after full return | - |
| TG-B7 | 1-2 s "결제 대기" lag after payment | DONE | CU/app/(shop)/checkout/success.tsx:48 `pollUntilSettled` | - |
| TG-F1 | Shop tabs not pressable (expo-router 58 tabBar shape) | PARTIAL | CU/app/(shop)/(tabs)/_layout.tsx:23 passes `p as unknown as LiquidTabBarProps` — the cast hides any shape mismatch; UI/src/icons/LiquidTabBar.tsx:20-27 uses state/navigation.emit; no test exercises a tab press on expo-router 58.0.34 | - |
| TG-F2 | Guest home 추천 상품 fails (/v1/feed/home not public) | DONE | B/auth/internal/SecurityConfig.java:86 | - |
| TG-F3 | Seller ship 422: lowercase vs uppercase carrier code | PARTIAL | Server uppercases SellerOrderService.java:146-149, app codes CU/src/seller/tracking.ts:5 now work. Seller center PC SE/src/screens/Invoice.tsx:94-99 is a free-text field with placeholder `cj` → "CJ" is not a CarrierCode → still 422 | #627 |
| TG-F4 | Console login: cookie vs token mismatch | DONE | StaffAuthController.java:50-71 issues refresh cookie + access token (#700) | - |
| TG-F5 | No "create payout batch" button in console | DONE | CO/src/screens/Payouts.tsx (#694) | - |
| TG-F6 | No admin OTP enrollment | DONE | TG-S5 | - |
| TG-F7 | Console dashboard "문제가 발생했어요" | DONE | CO/src/api/admin.ts:56 → B/console/AdminDashboardService.java | - |
| TG-F8 | Shop refresh logs user out | DONE | Session restore (#698), CU/src/session/restore | - |
| TG-F9 | Seller dashboard shows 지급 완료 ₩0 after payout | MISSING | Bug still on main: B/settlement/internal/SellerBalanceService.java:26 sums payouts with status SENT only; the poll job moves them to COMPLETED (PayoutStatusPollJob.java:98-107), so paid-out drops to ₩0. SE/src/settlement/SettleScreen.tsx:101 tests `status === "PAID"`, a status that does not exist (V43 statuses PROPOSED/APPROVED/SENT/COMPLETED/FAILED/REJECTED) | - |
| TG-F10 | Raw i18n keys on screen | DONE | Used-key CI gate (#696) | - |
| TG-F11 | No feedback after add to cart | DONE | CU/app/(shop)/product/[id].tsx:123 toast `c.added` | - |
| TG-C1.x | Sign-up: email, consents split, under-14 blocked, verify mail, duplicate email, reset | DONE | BR-61. Google/Apple exist now (CustomerAuthController.java:79,86) though TG says absent | - |
| TG-C1.x | C-12/C-13 survey → first-purchase coupon | PARTIAL | PromoService.java:62-64 issues it; coupon values not IR (BR-43) | #596 |
| TG-C2.1 | C-03 guest browse home/category/detail | DONE | public paths SecurityConfig.java:86 (+ #746) | - |
| TG-C2.2 | C-05 guest cart kept after login | DONE | CU/src/cart/CartMergeNotice.tsx:7-10 | - |
| TG-C2.3 | C-04 login returns to previous screen | PARTIAL | TG flags incomplete; customer surface | #816 |
| TG-C2.4 | C-35 cart grouped by seller; qty change, delete, stock limit | DONE | backend cart module; stock check on cart (TG passed after workaround) | - |
| TG-C2.5 | C-36/C-37 English name + KR phone, format errors | PARTIAL | IR 고-04 now allows overseas numbers with warning + separate recipient; not on main | - |
| TG-C2.6 | C-38 biggest coupon auto-selected | DONE | BR-45 | - |
| TG-C2.7 | C-39 points from 1,000P | DONE | BR-36 | - |
| TG-C2.8 | C-40 total = price − coupon − points + shipping | DONE | CheckoutPricing / CheckoutService.java:425-437 | - |
| TG-C2.9 | C-41 card pay, overseas refund notice before pay | PARTIAL | BR-68; Toss keys OWNER-BLOCKED | #687 |
| TG-C2.10 | C-43 failure reason + alternatives | MISSING | BR-67 | #643, #687 |
| TG-C2.11 | C-44 resume payment | DONE | B/order/internal/ResumeRecheck.java | - |
| TG-C2.12 | C-45 completion screen + notice/mail | DONE | TemplateKey PAYMENT_CONFIRMED / ORDER_RECEIPT | - |
| TG-C2.13 | C-15 push permission prompt after first order | PARTIAL | CU/src/notifications/pushRegistration.ts exists; first-order timing customer surface | #654 |
| TG-C3.1 | C-46 instant cancel before confirm = full refund | DONE | OrderService.java:188-195 | - |
| TG-C3.2 | C-59 refund notice + amount | DONE | REFUND_COMPLETED OrderNotifications.java:74 | - |
| TG-C3.3 | C-47/S-24 cancel request after 주문 확인 | PARTIAL | BR-15 | - |
| TG-C3.4 | C-50/S-23 sold-out: instant refund, coupon/points back, +7 days | PARTIAL | BR-25/26; seller PC button exists SE/src/screens/OrderList.tsx:2,23 | - |
| TG-C3.5 | C-51 overseas refund timing + cancel receipt | PARTIAL | BR-68 | #687 |
| TG-C4.1 | S-17 new order on 오늘 할 일 | DONE | dashboard summary (#760) | - |
| TG-C4.2 | S-19 주문 확인 → 배송준비 | DONE | SellerOrderController.java:67 | - |
| TG-C4.3 | S-20/S-21 waybill entry, bad/duplicate refused, Excel bulk | PARTIAL | BR-18, BR-19; no waybill bulk upload (only label CSV export) | #627 |
| TG-C4.4 | C-48 배송중 + tracking on order detail | DONE | ShipmentService.listForOrder | - |
| TG-C4.5 | Auto 배송완료 after 1-2 min (stg) | DONE | TG-T1 | - |
| TG-C4.6 | C-52 buyer confirms purchase | DONE | ShipmentService.java:70-84 | - |
| TG-C4.7 | C-53 auto confirm after 7 days | DONE | BR-24 (property `kovil.shipping.auto-confirm-days` lets testers shorten it) | - |
| TG-C4.8 | C-60 review after confirm earns points | PARTIAL | BR-37 | #596, #598 |
| TG-C5.1 | C-54/C-55 return via 문제가 있어요 with reason | DONE | B/returns ReturnService | - |
| TG-C5.2 | C-56 photo required for defect/wrong item | DONE | BR-34 | - |
| TG-C5.3 | S-27/S-28 seller approves or rejects with reason | DONE | M/V10372__return_approval_terms.sql; SellerReturnService | - |
| TG-C5.4 | S-29 pickup → arrival → inspection → refund | DONE | SellerReturnService.java:107-109 and refund listener | - |
| TG-C5.5 | C-58/A-16 help request → admin discretionary refund | PARTIAL | DiscretionaryRefundService (backend); customer button and console mediation open | #792 |
| TG-C6.1 | Seller registers payout account (24 h hold) | DONE | SellerPayoutController.java:48-54; BR-12 | - |
| TG-C6.2 | S-33 per-order sale, commission, PG fee, expected payout | DONE | BR-13 (rates wrong per BR-02/03/08) | - |
| TG-C6.3 | Settlement math 58,000 → 54,810 (plan 3%) | DONE | TG-T3 | - |
| TG-C6.4 | Cancelled/returned orders excluded from settlement | DONE | BR-09 | - |
| TG-C6.5 | A-19 admin A creates batch, admin B approves | DONE | BR-11 | #790 (console tab, on hold) |
| TG-C6.6 | Seller sees 지급완료, balance 0, paid 54,810 | MISSING | TG-F9 bug | - |
| TG-C6.7 | S-32 sales graph day/week/month | DONE | SE/src/settlement/SalesScreen.tsx | - |
| TG-C6.8 | Statement download | DONE | BR-13 | - |
| TG-C7.1 | A-01 console login requires 2FA | DONE | TG-S5 | - |
| TG-C7.2 | A-02 approve/reject seller application with reason | DONE | AdminSellerController.java:63-71 | #676 |
| TG-C7.3 | A-17 order search finds test order | DONE | AdminOrderController.java:40-46 (orderNo, tracking, seller, buyer) | - |
| TG-C7.4 | A-18 refund lookup with approval no + certificate resend | PARTIAL | Backend AdminRefundController.java:50, AdminRefundDtos.java:12; console tab on hold | #790 |
| TG-N1 | C-51 3-step refund guidance | PARTIAL | BR-68 | #687 |
| TG-N2 | C-57 return address/method in my language | DONE | #655 claim approval address + copy bundle | - |
| TG-N3 | C-74 account deletion | DONE | BR-63 (UI per customer audit) | #656 |
| TG-N4 | S-02 re-apply after rejection | MISSING | not on main | #621, #652 |
| TG-N5 | S-03 seller terms consent after approval | MISSING | not on main | #813, #818 |
| TG-N6 | S-20 waybill Excel bulk input | MISSING | TG-C4.3 | #627 |
| TG-N7 | S-21 invalid waybill rejection screen | PARTIAL | BR-18 | #627 |
| TG-N8 | S-22 deadline imminent/overdue alerts | MISSING | BR-23 | #627, #658 |
| TG-N9 | S-23 sold-out screen | DONE | SE/src/screens/OrderList.tsx:23 | - |
| TG-N10 | S-24 buyer cancel request handling | DONE | SE/src/screens/CancelRequests.tsx; BR-15 | - |
| TG-N11 | S-31 warnings, 3 → exposure limit | PARTIAL | BR-28 | #660 |
| TG-N12 | S-34 fee change notice | PARTIAL | BR-06 | #769 |
| TG-N13 | S-35 seller withdrawal | DONE | BR-64; SE route /withdraw | #676 |
| TG-N14 | A-08 category commission screen | PARTIAL | CO route /fees + FeePolicyAdminService; settlement ignores category (BR-02) | - |
| TG-N15 | A-09 per-method PG fee screen | PARTIAL | screen/API exist; settlement ignores (BR-03); FINANCE cannot edit (BR-07) | - |
| TG-N16 | A-10 fee change history + notice | PARTIAL | BR-06 | #769 |
| TG-N17 | A-12/A-13 points policy + reclaim | PARTIAL | CO route /points, PointsAdminService; IR rate rule missing (BR-37), return reclaim missing (BR-39) | #775, #791 |
| TG-N18 | A-18 overseas refund lookup + resend | PARTIAL | TG-C7.4 | #790 |
| TG-N19 | A-20/A-21 community moderation, A-23 notices, A-24 reco weights, C-24/S-10 image translation | PARTIAL | Backend present (ModerationPolicy, RecoWeights admin, image translation pipeline); console/seller screens open; image vendor missing (BR-50) | #674, #794, #803 |
| IR-관-08 | Seller identity on detail + intermediary line | PARTIAL | BR-77 | #594 |
| IR-판-01 | Excel bulk product registration + title rule | MISSING | not on main | #595 |
| IR-판-02/09 | Measurements optional; claim basis = measurements else size chart image | PARTIAL | BR-46 conflict; terms text OWNER-BLOCKED (legal) | #624, #670 |
| IR-판-10/11 | Per-method fees and fault-based cost table in seller terms | OWNER-BLOCKED | Terms text (legal) | #813 |
| IR-판-13 | Supported carrier list, others admin-checked | PARTIAL | CarrierCode enum 8 carriers B/integration/carrier/api/CarrierCode.java:5-12; admin manual-check list missing | - |
| IR-공-02 | Partial sold-out: no re-charge of shipping, seller bears it | MISSING | No shipping-fee rule on partial cancel (BR-25 has no partial path) | - |
| IR-관-06 | Stronger onboarding checklist | PARTIAL | Seller application + document upload (#808 merged); checklist itself admin surface | #766 |
| DS-1 | Colours: pink #FF3E8A/#E5226F/#FFC9DD/#FFF0F5, black #111, grays 555/888/DDD/EEE/F4F4F5, green #12B76A, red #F04438, amber #F79009 (DM 2.1) | PARTIAL | UI/tokens.json: brand.bg #FF3E8A, wash #FFF0F5, border #FFC9DD, ink #111111, line #EEEEEE/#DDDDDD, amber #F79009 match. Diffs: gray-500 #888888 → textFaint #6B6B6B; red-500 #F04438 → danger #C81E16; green-500 #12B76A → success #027A48; pink-600 #E5226F small text → brand.text #C8145E (E5226F only as textLarge); extra non-spec savings.bg #D0185E | - |
| DS-2 | White text on pink, 16px bold, for Pay button (DM 2.1 rule, 3.1 Pay) | PARTIAL | UI/tokens.json `brand.onBg` = #111111 (black on pink); Pay button must be white 16/700 | - |
| DS-3 | Fonts: Pretendard UI; Poppins ExtraBold 800 + Montserrat Black 900 for logo only (DM 2.2) | DONE | UI/src/fontFamily.ts:2-6; SE/src/index.css:9-40 | - |
| DS-4 | Type scale display 24/800, title 20/700, headline 17/700, body 14, caption 12, micro 11 (DM 2.2) | PARTIAL | UI/tokens.json font.title = 17 and font.headline = 20 — names swapped vs DM (title 20, headline 17); weights/line-heights not tokenised | - |
| DS-5 | Spacing 4,8,12,16,20,24,32,40 (DM 2.3) | PARTIAL | UI/tokens.json space = 4,8,12,16,24,32 (20 and 40 missing) | - |
| DS-6 | Radius badge 4, photo 0-2, controls 10-12, banner 6, sheet 22, pill 999 (DM 2.4) | DONE | UI/tokens.json radius xs 2, sm 4, md 6, lg 10, xl 12, sheet 22, pill 999 | - |
| DS-7 | No shadows (only floating top button), no glass/blur, white backgrounds (DM 1-1, 2.4, 3.4; brief) | PARTIAL | UI primitives are flat (UI/src/Glass.tsx:23, GlassCard.tsx:5, LiquidTabBar.tsx:16) but names still "Glass"; WE/app/globals.css:178-184 header `backdrop-filter: blur(24px)` + scroll shadow, :119-124, :301-306, :367, :447, :548-563 shadows/blur; WE/components/AquaBackdrop.tsx:1 sky-wash blobs behind pages (non-white background) | - |
| DS-8 | No emoji icons; Lucide-style 1.8px line icons (DM 1-1, 2.5) | DONE | UI/src/icons/paths.ts + ICONS.md (line icons) | - |
| DS-9 | Dark mode not supported in MVP (DM 2.1) | DONE | tokens light only (`color.light.*`) | - |
| DS-10 | Console sidebar #1F1F1F + red ADMIN chip; seller sidebar black 220 + "Seller" (DM 6, 7) | DONE | CO/src/ui/Shell.tsx:7,37 AdminChip (colours detail in cov2-admin / cov2-seller) | - |
| LG-1 | App icon / splash = black bg, pink "kovil" Poppins 800, white "STYLE" Montserrat 900 (DM 0; LG option 1) | PARTIAL | CU/assets/icon.png colours/fonts match, but wordmark spans ~30% of tile width vs ~64% in LG icon 1 (40px kovil on 140px tile); splash CU/app.config.ts:68 black bg OK | #825 |
| LG-2 | Android adaptive icon same as app icon | MISSING | CU/app.config.ts:57 `backgroundColor: "#FFFFFF"` + CU/assets/adaptive-icon.png = header variant (pink kovil, black STYLE on white) | - |
| LG-3 | Web/PWA icons | MISSING | WE/public/icon.svg and icon-192.png/icon-512.png = white "K" in Arial on black (not the wordmark); CO/public/icon.svg and SE/public/icon.svg = pink circle on white | #825 would lock these |
| LG-4 | Header logo = white bg, pink kovil, black STYLE (DM 0, 3.4) | DONE | UI/src/KovilLogo.tsx + kovilLogoPaths.ts (outlined); CU/assets/favicon.png uses header variant (acceptable for favicon? DM names 기본형 for icons — owner call) | - |

### Backend + test guide + design system: newest company files vs repo docs
- docs/00-decisions.md ADR-030 ("Kovil Glass", expo-blur, backdrop-filter) and ADR-084 ("frosted glass on chrome: header, tab bar, sheets") contradict DM 1-1/2.4/3.4 and the brief (no glass/blur/shadow, white header). apps/web still follows ADR-084 (DS-7).
- ADR-MRP-1 rev.1 (coupon kept pro-rata while min spend holds) contradicts IR 고-19 (refund by paid-amount ratio, coupon not returned) — BR-33.
- ADR-041 / ADR-032 rev.1: 24 h account hold (TG confirms) plus ₩1,000,000/month interim payout cap and ₩5,000,000 step-up — the cap and step-up appear in no company file.
- ADR-056 maps 검수/CS to STAFF permission bundles; SP §2.5/A-01 lists four selectable admin roles (BR-59).
- ADR-083 limits red to destructive console buttons; DM 2.1 also uses red-500 #F04438 for errors, payment failure and missing required input. Tokens also changed the hex values (DS-1).
- docs/spec/service-plan-v2.md is a faithful SP translation but pre-dates IR: still says sold-out warning at 5% (L805; IR 판-03 = 10%), measurements required (L484; IR 판-02 = optional), fixed review points table (IR 관-02 = 5%/max 1,000P/<₩10,000 text only), duplicate waybill always refused (IR 판-05 allows same buyer+address).
- docs/spec/improvement-report-2026-12-09.md matches IR; the code has not caught up on 판-02, 관-01, 관-02, 관-10, 공-04, 고-16, 고-19 (see BR rows).
- TG fee example (4% → ₩54,810) is stale against SP 3%; at 3% the expected payout is ₩55,390.
- docs/ops/stg-testing.md:22 says stg has no Toss key; TG asks for test keys via console 연동 설정 (now possible, TG-S3).

### Backend + test guide + design system: open PR verdicts

| PR | Verdict | Why (one line) |
|---|---|---|
| #825 logo lock | CONFLICTS-WITH-NEW-SPEC | Pins current hashes of web "K" icon, pink-circle console/seller icons and white adaptive icon, none of which match LG/DM; fix LG-1..LG-3 first, then re-pin |
| #824 store docs | STILL-NEEDED | Docs only, no store action; owner-blocked items; safe to merge |
| #823 deploy workflow (disabled) | STILL-NEEDED (hold for owner) | Inert unless `KOVIL_DEPLOY_ENABLED`, and makes push-apply opt-in; brief forbids enabling deploys, so merge only with owner present; not a company-file requirement |
| #822 kovil-prod terraform | STILL-NEEDED (hold for owner) | Plan-only, nothing applied; ~$90/month baseline needs owner yes (cost rule); not a company-file requirement |
| #821 dependabot minor/patch | STILL-NEEDED | Routine bumps; merge when ci + analyze + e2e green |
| #158 release-please 1.0.0 | STILL-NEEDED (merge last) | Cutting 1.0.0 before acceptance (this matrix) is premature; keep open until launch |
| #790 refunds/settlement tabs (on hold) | STILL-NEEDED | Backend: weekly statement API lacks per-seller rows, hold count and seller count (PR body admits); PR body says "no backend change" but touches AdminSettlementController, SettlementDtos, WeeklyStatement* — needs security review before merge; owner yes still required |
| #774 10-won price floor | STILL-NEEDED | Matches prototype value (64,400 at 18% → 52,800); single shared rounding path; no company text contradicts |
| #781 implicit DEVELOPER/ADMIN grants | STILL-NEEDED | Brief: DEVELOPER is highest privilege; default-allow for ADMIN needs the guard test the reviewer asked for |

### Backend + test guide + design system: prioritised work list
- P0 — backend — Seller paid-out shows ₩0 after payout: count COMPLETED in SellerBalanceService.java:26 and fix SE status check (TG-F9, TG-C6.6)
- P0 — backend — Shipping fee paid by buyer never reaches the seller; settlement gross must include shipping (BR-08)
- P0 — backend — Bank transfer (계좌이체) unavailable in MVP: BANK_TRANSFER gated by VA flag and mapped to VIRTUAL_ACCOUNT; easy pays enabled though phase 2 (BR-65, BR-84)
- P0 — backend — Auto refund 3 business days after return delivered (legal deadline) missing (BR-30)
- P0 — test env — Test-only bypass for the 24 h payout-account hold (TG-S6); seed script for the 4 test accounts (TG-S4)
- P0 — seller PC — Carrier is free text (`cj` → 422); replace with CarrierCode select (TG-F3) [#627]
- P0 — backend — Order status after full return stays DELIVERED/CONFIRMED (TG-B6)
- P1 — backend — Settlement uses category commission and per-method PG fee (BR-02, BR-03, BR-04)
- P1 — backend — Cancel request, sold-out cancel for multi-seller and per-item lines; partial sold-out shipping rule (BR-15, BR-20, BR-25, IR-공-02)
- P1 — backend — Waybill must be verified by tracking API before SHIPPED; bulk waybill upload; deadline-eve and overdue alerts (BR-18, BR-23, TG-N6, TG-N8) [#627, #658]
- P1 — backend — Enforce 14-day exposure block in catalog/feed (BR-28) [#660]
- P1 — backend — Delivered-without-pickup must hold confirmation and settlement (BR-22)
- P1 — backend — IR benefits policy: first-purchase coupon cap/min, dedupe switch, 5%/1,000P review points, monthly cost line (BR-37, BR-43, BR-44) [#596, #598, #775]
- P1 — backend — Reclaim review/OOTD points when the order is returned (BR-39) [#791]
- P1 — backend — Review report temp-hide/appeal and "someone else's photo" reason (BR-56, BR-57) [#598]
- P1 — backend — Measurements optional per IR 판-02; add cosmetics minimum remaining period (BR-46, BR-47) [#624, #595]
- P1 — backend — Card decline reason mapping + alternatives; cosmetics no-return notice; FX prices KRW + chosen + USD (BR-67, BR-78, BR-70) [#687, #643]
- P1 — backend — Real translation/OCR vendor adapter (vendor choice owner-blocked) (BR-49, BR-50)
- P1 — backend — Size tables for bottoms, shoes, underwear; fix 77/88 top rows (BR-52)
- P1 — backend — Missing notification keys: seller new chat/claim/approval/warning, buyer sold-out with similar items; PWA web push (BR-23, BR-27, BR-74, BR-76)
- P1 — backend — Coupon refund rule per IR 고-19; seller return fee from store settings (BR-33, BR-31)
- P1 — brand — Android adaptive icon black, web/console/seller icons = wordmark per LG, icon wordmark scale; then merge #825 (LG-1..LG-3) [#825]
- P1 — design — apps/web: remove backdrop blur, header shadow, aqua backdrop (DS-7); Pay button white-on-pink token (DS-2)
- P1 — backend — Seller coupons live in MVP (phase 2) — hide behind flag or remove (BR-42, BR-85)
- P2 — backend — Remove tier job and daily check-in points not in company files (BR-40)
- P2 — backend — FINANCE may edit payment-method fees (BR-07); 검수/CS selectable roles (BR-59) [#785]
- P2 — design — Token hex/scale alignment: gray-500, red-500, green-500, pink-600, title/headline names, spacing 20/40 (DS-1, DS-4, DS-5)
- P2 — backend — Translation cost on admin dashboard (BR-81); latent PG-fee caption in picker (BR-69)
- P2 — docs — Retire ADR-030/084 glass wording; reconcile ADR-MRP-1 with IR 고-19; mark interim payout cap as non-spec

---
