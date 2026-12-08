# Kovil Phase 2 Design Guide v1

> Covers only the screens that are **new or changed** in the Phase 2 model (service plan v2, section 3, Phase 2 model; execution plan Steps 4–7).
> Colors, typefaces, spacing, components, and the "remove the AI feel" rules all follow `kovil-design-mvp.md` (v1.3, confirmed) as-is. No new tokens are created here.
> Decision criterion: does it help revenue? Phase 2 revenue points are **reduced checkout abandonment, repeat purchases (seller coupons, learned recommendations), and supplier acquisition (solution integration)**.

---

## 0. What changes in Phase 2 at a glance

| Area | Added / changed | Related stories |
|---|---|---|
| Payment | 4 easy-pay methods (KakaoPay, Naver Pay, Toss Pay, PayPal), virtual account, per-method payment fee display, last-used method pre-selected, method order by visitor country | C2-01–C2-14 |
| Coupons | Get seller coupon (product detail and store), follow coupon, distinguish seller/Kovil coupons in the coupon wallet, automatic best-combo selection | C2-15–C2-19 |
| Recommendations | Learned feed, "Why this?" recommendation reason, "Not interested" | C2-20–C2-22 |
| Language | New screen languages added (nationalities above 10% of signups) | C2-23–C2-25 |
| Seller | Seller mobile app (new), coupon management, solution integration | S2-01–S2-20 |
| Admin | Virtual account status, overpayment and refund-account errors, payment method on/off, coupon review, integration status, recommendation experiments, languages | A2-01–A2-14 |

---

## 1. Components added in Phase 2 (built only from MVP tokens)

### 1.1 Payment method list (MVP 2-column card replaced by a list)

Because there are 6 or more payment methods, use a **radio list** instead of the 2-column cards.

```
( ) [logo] Overseas card      Visa · MC · JCB · UP      fee ₩0
(•) [logo] PayPal              Last used                 fee ₩1,200
( ) [logo] KakaoPay
( ) [logo] Naver Pay
( ) [logo] Toss Pay
( ) [icon] Bank transfer (virtual account)   Pay within 24h
( ) [icon] Korean card / Bank
```

- Row height 56, `gray-200` divider lines, selected row is a black 1.5px bordered box
- Payment provider logos must be **each company's official logo, unmodified** (no color changes, no redrawing). Logo height 20
- `Last used` chip: `gray-50` background; the last-used method goes to the top and is selected by default (C2-04)
- Per-method payment fee is shown on the right in gray 12px. Changing the method immediately recalculates the amount summary at the bottom (C2-03)
- Order: for Korean visitors, the 3 easy-pay methods go on top; for overseas visitors, overseas card and PayPal go on top (3.5.2)
- Methods turned off by admin disappear from the list (A2-05)

### 1.2 Virtual account issuance card

The same card is used on the order-complete screen and in order details.

```
Transfer ₩79,920 by Dec 9, 16:30          ← deadline time in pink-600
Shinhan Bank
XXX-XXX-XXXXXX              [Copy]      ← account number 20/800, digits as-is
Account holder: Kovil
──────────────────────────
· Send the exact amount. Other amounts are rejected.
· Your order is confirmed automatically within 1 min.
```

- Card: white background, `gray-200` border, corner radius 6
- `Copy` button: Pill button. On tap, toast `Copied` (C2-08)
- Push and email notification 3 hours before the deadline (C2-10). Inside the app, a pink band at the top of order details shows the time remaining, e.g. `5h 12m left`
- After the deadline passes, the card turns gray and shows `Cancelled · coupon and points returned` (C2-11)

### 1.3 Refund account registration

- Bank selection (bottom sheet, list of bank logos) → account number → account holder (auto-looked-up) → if it does not match the user's own name, show a one-line error in `red-500` (C2-13)
- After registration, it is shown under My > Refund account

### 1.4 Seller coupons

| Location | Form |
|---|---|
| Product detail, below price | Use the MVP `Get coupon` Pill button as-is; on tap, a bottom sheet lists the coupons. Each coupon row: discount (20/800, pink-600) · condition · period · `Get`; after receiving, gray text `Received` instead of `Got it ✓` |
| Store header | `Follow` Pill next to the store name; if a follow coupon exists, one line below: `Follow and get ₩3,000 off` (C2-16) |
| Coupon wallet | Top tabs `All · Kovil · Store`. Small issuer label on the left of each coupon card (`Kovil` / store name); coupons expiring within 3 days get a `D-3` pink chip |
| Checkout discount row | Split into two lines, fixed order: `Store coupon −₩5,000` / `Kovil coupon −₩19,980` / `Points` (seller → Kovil → points). When auto best combo is applied, show `Best combo applied` in gray text (C2-17) |

Coupon design: no decorative elements such as scalloped edges, perforation lines. White card + gray line + large numbers only.

### 1.5 Recommendation reason and "Not interested"

- Long-press a product card in the feed → bottom sheet: product thumbnail at top, one line `Why you see this` (e.g. `Because you saved 3 wool coats`), and a `Not interested` button (Secondary) (C2-21, C2-22)
- After `Not interested`, the card's space shows a one-line gray message `Got it. You'll see fewer like this.` + `Undo`

### 1.6 Language

- Add new languages to the language selection sheet. Each language name is written **in that language** (`Tiếng Việt`, `中文`, `日本語`), with English in smaller text below
- Do not use flag icons (language ≠ country)
- New language typefaces: fall back to the device default typeface (MVP 2.2). For languages with tall line height such as Vietnamese, raise line spacing to 1.5; button text may wrap to 2 lines without ellipsis when it overflows

---

## 2. Consumer screen changes

### 2.1 Checkout (mockup 1)
Only the payment method section of the MVP checkout screen is replaced with the 1.1 list. The rest of the order (shipping address → order → discount → payment method → amount → button) is unchanged.
- Bottom button text changes by method: `Pay ₩79,920` / `Pay with PayPal` / `Get account number`
- If the user leaves the easy-pay app and returns, show the same screen plus toast `Payment cancelled. Your cart is saved.` (C2-05)

### 2.2 Virtual account order complete (mockup 2)
Instead of a green check, use a **clock icon + `Almost done!`**, then the 1.2 card, then `View order` / `Keep shopping` below.

### 2.3 Product detail
- If a seller coupon exists, show one line `Store coupon ₩5,000 off` + `Get coupon` below the price area (mockup 3)
- `Follow` text button in the seller name row

### 2.4 Store page (new)
Header (store logo circle 48, name, follower count, Follow) → follow coupon band → tabs `All · Best · New · Reviews` → 3-column grid (MVP card).

### 2.5 Order details
- Virtual account payment waiting: 1.2 card + time-remaining band
- Easy-pay and PayPal refunds: refund method logo + expected schedule (`Back to your PayPal in ~5 business days`). PayPal reuses the MVP overseas-card exchange-rate notice text

### 2.6 Home feed
Screen structure is the same as MVP. Only the long-press action is added. Keep the `Discover` label on the explore tab.

---

## 3. Seller mobile app (new, Korean only)

The seller center (PC) "today's tasks" moved to a phone. It uses the **same design system** as the consumer app, but is visibly distinguished as a seller app.

| Item | Rule |
|---|---|
| Logo | App icon: MVP default form (black background) + small white `Seller` chip at the bottom right. Header: `kovil STYLE` header form + gray `판매자` (Seller) chip at the right |
| Language | Korean only |
| Bottom tabs | Home (today's tasks) · Orders · Chat · Products · More |
| Density | Denser than the consumer app. List row height 56, body text 14 |
| Color | Pink is only for **numbers that need action** and the primary button. Status colors match MVP section 6 (seller center) |

### 3.1 Home: today's tasks (mockup 4)
- Top: `Today Dec 8` (`오늘 12월 8일`) + one line with the expected settlement amount for this period (S2-19)
- Number cards, 2×3: new orders, shipping deadline approaching (amber), tracking number missing, chats awaiting reply, claims, cancellation requests. Numbers 28/800; gray when 0
- Below: `Recent orders` (`최근 주문`) list of 5

### 3.2 Orders
- Status tabs + card list (product thumbnail, option, buyer nationality as a language code such as `EN`, amount)
- Swipe a card or check it, then a fixed black `Confirm order` (`주문 확인`) button at the bottom

### 3.3 Tracking barcode entry (S2-16)
- Full-screen camera; a horizontal scan box in the center (only white corner markers); above it: `Align the tracking barcode inside the box` (`송장 바코드를 박스 안에 맞춰 주세요`)
- On recognition: vibration + bottom sheet: tracking number (large), courier chips (most recently used courier first), `Save` (`저장`) button
- After saving, a `Undo` (`되돌리기`) toast for 30 minutes (3.6 risk)

### 3.4 Chat
Same speech bubble rules as the consumer app chat. Buyer messages are translated to Korean by default, with `View original` (`원문 보기`) below. A horizontal row of `Frequent replies` (`자주 쓰는 답변`) chips above the input field.

### 3.5 Sold-out handling, returns/exchange responses
- Product detail > option list: each option has a toggle on the right, `On sale / Sold out` (`판매중 / 품절`) (S2-17)
- Claim card: MVP summary card + at the bottom `Approve` (`승인`, black) / `Reject` (`거절`, Secondary; tapping requires entering a reason) (S2-18)

### 3.6 Simple product registration (S2-20)
Four steps, one screen each: photos (up to 10; first one is the representative) → product name → price → options and stock. After completion, a gray `Draft` (`작성 중`) chip and the note `Detailed info and size chart can be filled on PC to publish them` (`상세 정보와 사이즈표는 PC에서 채우면 노출돼요`).

---

## 4. Seller center (PC) additions

| Menu | Screen |
|---|---|
| Coupons (new menu) | List table (coupon name, discount, issuance method, period, issued/used counts, total discount amount, coupon order sales, status) + black `Create coupon` (`쿠폰 만들기`) button. The creation form is one page of section cards: discount type (fixed amount / percentage; percentage requires a maximum discount amount) → amount → minimum order → period → quantity → target products → issuance method (3 radio buttons). On the right, a **consumer screen preview** fixed in place (the coupon sheet as shown on product detail) |
| Coupon stop | Row right side `Stop` (`중지`) → confirmation modal `Stops new issuance only. Coupons already received can be used until their expiry.` (`새 발급만 멈추고, 이미 받은 쿠폰은 기간까지 쓸 수 있어요`) (S2-11) |
| Integration (new menu) | Top connection status card (solution name, green dot for connected, last sync time) + `Issue API key` (`API 키 발급`) / `Copy` (`복사`) + three sync metrics (products, stock, tracking) + error list table + bottom `Disconnect` (`연동 해제`, red text button) |
| Product list | Products coming from the solution get a gray `Solution` (`솔루션`) chip; products without a size chart get an amber `Draft` (`작성 중`) chip |
| Settlement statement | Add a `Seller coupon discount` (`판매자 쿠폰 할인액`) column; tooltip explaining the amount basis for the sales commission (S2-12) |

---

## 5. Admin console additions

All use the MVP section 7 "table + detail panel" pattern.

| Menu | Screen |
|---|---|
| Payments > Virtual account | Number cards by date (awaiting payment, payment complete, auto-cancelled after deadline) + table. Tabs `Overpayment / amount errors` (`과오납·금액 오류`) and `Refund account errors` (`환불 계좌 오류`); each row has a `Process refund` (`환불 처리`) button |
| Payments > Payment methods | Row per method: logo, usage toggle, payment fee (percentage / fixed per order), effective date. Confirmation modal when turning a toggle off |
| Coupons > Seller coupons | List of active coupons; rows with a discount rate above 70% get a `red-500` left dot + `Stop` (`중지`) |
| Coupons > Duplicate rules | One toggle: use seller and Kovil coupons together |
| Sellers > Solution integration | Cards: number of connected sellers, sync success rate, error count + table of sellers with errors older than 24 hours (assignee dropdown) |
| Recommendations > Experiments | Experiment card: period progress bar, A/B purchase conversion rates as large numbers + difference (%). When the difference is 5% or more, the black `Apply new model` (`새 모델 적용`) button is enabled; otherwise disabled with the reason. Form to enter diversity rule values |
| Languages | Horizontal bar per nationality showing signup share; nationalities above 10% get a pink bar + `Add target` (`추가 대상`) chip. Download new language text / upload review |

---

## 6. Phase 2 copy (English UI additions)

| Situation | Copy |
|---|---|
| Virtual account selection | `Bank transfer (virtual account)` · `Pay within 24 hours` |
| Account issued | `Transfer ₩79,920 by Dec 9, 16:30` |
| Deadline approaching | `3 hours left to transfer` |
| Auto-cancel | `Time's up. Order cancelled, coupon and points returned.` |
| Get coupon | `Get coupon` / `Received` |
| Follow coupon | `Follow and get ₩3,000 off` |
| Best combo | `Best combo applied` |
| Recommendation reason | `Because you saved 3 wool coats` |
| Not interested | `Not interested` / `You'll see fewer like this.` / `Undo` |

---

## 7. Phase 2 review checklist (added to the MVP checklist)

- [ ] Payment provider logos used unmodified (no color changes, not redrawn)
- [ ] Changing the payment method immediately recalculates the amount
- [ ] Account number, amount, and deadline time are not translated and remain as digits
- [ ] Coupons have no decoration (scalloped edges, perforation lines, gradients)
- [ ] Seller app carries a `Seller` label (`판매자`) so it is not confused with the consumer app
