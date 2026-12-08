# Kovil (코빌) MVP Design Guide v1.3 (Confirmed)

> This document defines the design rules and per-screen specs that every Kovil MVP screen follows.
> It is written so that designers, developers, and AI design tools (Claude, v0, Figma AI, etc.) produce screens in the same tone when given this file as-is.
> Reference document: Kovil service planning proposal v2, Section 2 MVP model.
> Design mockup: v1.3, confirmed 2026-12-08.
> Mockup file: `kovil/design/mvp-v1.html`, photos: `kovil/design/photos/`
> Next-phase guides: `kovil-design-phase2.md`, `kovil-design-phase3.md` (continue the rules of this document as-is)
> Decision criterion: **Does it help revenue?** When in doubt, choose "get the user to the purchase button faster and with more confidence."

---

## 0. Confirmed Decisions

| Item | Decision | Reason |
|---|---|---|
| Mood | Bright and trendy (reference: Zigzag) | K-fashion app conventions familiar to women in their 20s–30s |
| Target | Foreign women in their 20s–30s residing in Korea (international students + office workers) | Trend-sensitive + purchasing power |
| Brand colors | Hot pink `#FF3E8A` + black `#111111` | Targets women; black grounds the lightness. Similar to Zigzag is acceptable since the markets do not overlap |
| Logo | `kovil` (Poppins ExtraBold) with a small `STYLE` below (Montserrat Black, wide letter-spacing) | Stays legible at small sizes |
| Logo, default form | Black background + pink kovil + white STYLE | App icon, splash screen |
| Logo, header form | White background + pink kovil + black STYLE | App and web top header (black header is not used) |
| Screen language | English (UI). Products, chat, and community follow the user's language setting | Planning proposal 2.6 |
| References | Zigzag home, product detail, option sheet, checkout (`kovil/design/refs/`) | Chosen by the user directly |

---

## 1. Design Principles (Five Rules That Remove Awkwardness)

1. **Photos are the hero.** The UI stays quiet with white, gray, and black. Pink is the only accent color.
2. **Use pink sparingly.** Only for discount rates, coupons, selected states, the final payment button, and point notices. Pink area must stay at 10% or less of any one screen.
3. **One primary button per screen.** Primary buttons are black (only the checkout screen uses pink).
4. **Icons and numbers over words.** Foreign users do not read long sentences. Button labels are 2 words or fewer; guidance text is one line.
5. **Remove anxiety first.** Translation status, sizes for the user's country, overseas card payment support, shipping fees, and refund method are shown before the user has to look for them.

---

## 1-1. Rules Against the "AI Look"

Causes of AI-looking screens and Kovil's countermeasures. Design review checks against this table.

| Cause | Why it looks AI-made | Kovil rule |
|---|---|---|
| Emoji icons (🧥💄🌐✓) | Real shopping apps do not use emoji as icons | **No emoji.** Categories use circular product photos; everything else uses line icons |
| Fake people drawings, gradient blobs | Filling photo slots with drawings gives it away immediately | Real product photos only. If none exist, a solid background + product silhouette |
| Overly rounded corners | Everything at 16–20px radius feels like a template | Photos 0–2, banners 6, highlight bands 6. Rounding only on buttons and chips |
| Stacked highlight bands and cards | Rows of "benefit boxes" look like an ad landing page | At most one highlight band per screen. Other information is separated by gray-line table rows |
| Overly clean copy | Polished English copy such as `Cozy coats up to 50% off` | Use real seller copy format: `[Wool 50] Stand-collar half coat_MIWJ...`, `(Restock)`, `/ 3 lengths` |
| Uniform numbers | Ratings 4.8, 4.7, 4.6 repeating in a regular pattern; round prices | Use real data. Review counts and prices are irregular real values |
| Overly generous whitespace | Low information density does not feel like a real app | Card product name 12, card gap 6, detail info in a dense table |
| Color on every element | Many decorative colors feel artificial | Pink only on discount rates, coupons, selection, and payment buttons |

---

## 2. Design Tokens

### 2.1 Colors

| Token | Value | Usage |
|---|---|---|
| `pink-500` (Kovil Pink) | `#FF3E8A` | Discount rate (large text), coupons, selection indicators, NEW badge, payment button, active tab underline (optional) |
| `pink-600` | `#E5226F` | Pink text at 14px or smaller (ensures contrast on white) |
| `pink-100` | `#FFC9DD` | Coupon band border |
| `pink-50` | `#FFF0F5` | Coupon band and translation chip background; selected category circle |
| `black` | `#111111` | Primary buttons, body text, BEST badge, logo STYLE |
| `gray-700` | `#555555` | Secondary body text |
| `gray-500` | `#888888` | Descriptions, inactive tabs |
| `gray-300` | `#DDDDDD` | Input field and option borders |
| `gray-200` | `#EEEEEE` | Dividers |
| `gray-50` | `#F4F4F5` | Search bar, section divider band (8px), chip background |
| `white` | `#FFFFFF` | Default background |
| `green-500` | `#12B76A` | Success, payment complete, delivery complete |
| `red-500` | `#F04438` | Error, payment failed, required field missing |
| `amber-500` | `#F79009` | Caution (e.g., shipping deadline approaching; seller and admin screens) |
| `dim` | `rgba(0,0,0,.5)` | Dimming behind bottom sheets |

Rules
- White text on pink `#FF3E8A` must be **bold at 16px or larger** only (buttons). Small text goes on black.
- Dark mode is not supported in MVP (photo colors get distorted, which hurts purchase decisions).

### 2.2 Typography

| Use | Font |
|---|---|
| Entire UI | **Pretendard** (free; clean in English and Korean). Unsupported characters (Chinese, Vietnamese tone marks, etc.) fall back to system fonts: `Pretendard, -apple-system, "Noto Sans", sans-serif` |
| Logo only | Poppins ExtraBold 800 (`kovil`), Montserrat Black 900 (`STYLE`) |

| Token | Size / weight / line height | Usage |
|---|---|---|
| `display` | 24 / 800 / 1.2 | Detail price, payment-complete amount |
| `title` | 20 / 700 / 1.3 | Screen title; banner title (22) |
| `headline` | 17 / 700 / 1.35 | Section title; detail product name (600) |
| `body` | 14 / 400 / 1.45 | Body text; buttons (16/700) |
| `caption` | 12 / 400 / 1.4 | Card product name, descriptions |
| `micro` | 11 / 700 / 1.3 | Badges, bottom tab labels (10–11). Minimum size |

- Numbers (prices, discount rates) are always bold. Prices never wrap onto a new line.
- Avoid overusing English all-caps. Use sentence case (`Add to cart`). Exceptions: badges (`BEST`, `NEW`).

### 2.3 Spacing (Multiples of 4)

`4, 8, 12, 16, 20, 24, 32, 40`

- Screen left/right margin 16 (product grid uses 10; gap between cards 6)
- Between sections 24–32; section divider band is `gray-50` 8px
- List row height minimum 48

### 2.4 Corner Radius and Shadows

| Element | Radius |
|---|---|
| Badge | 4 |
| Product photo, thumbnail | 0–2 |
| Buttons, input fields, option cells, payment method cards | 10–12 |
| Banner, highlight band | 6 |
| Bottom sheet top | 22 |
| Chips, coupon button, language button | Fully rounded (999) |

No shadows are used. Exception: floating button (scroll-to-top) only, `0 2 8 rgba(0,0,0,.12)`.

### 2.5 Icons

- Line icons at 1.8px, 24×24, rounded corners (Lucide-style recommended)
- Filled icons only for active states (wishlist heart filled with `pink-500`)
- Category icons work best as real product photos inside circles; before launch, use single-color illustrations

### 2.6 Photos

- Product photos are **3:4 portrait**, no exceptions. If a seller uploads a different ratio, center-crop.
- Home banner photos are 4:5. Text is white, placed in the bottom 40% of the photo, over a gradient that darkens toward the bottom.
- AI-generated model photos are prohibited (erodes trust). Before launch, fill with seller's real photos and community OOTD (outfit of the day) photos from the sampling program.

---

## 3. Components

### 3.1 Buttons

| Type | Appearance | Where used |
|---|---|---|
| Primary | Black fill, white text 16/700, height 50, radius 12 | Buy now, Sign up, Confirm |
| Pay | Pink fill, white text 16/700, height 50 | Final payment button on the checkout screen only |
| Secondary | White background, 1.5px black border | Add to cart, Cancel, secondary actions |
| Pill | White background, 1px black border, fully rounded, height 36 | ↓ Coupon, Follow, filters |
| Text | Gray underlined text | See all, Size guide, Change |

States: pressed (10% darker), disabled (`gray-200` background, `gray-500` text), loading (three dots replace the text).

### 3.2 Badges and Chips

- `BEST`: black background, white text / `NEW`: pink background, white text / `SALE` is not used; the discount rate is shown instead
- `Free shipping`, `Ships in 2 days`: `gray-50` background, gray text 10–12px
- `Translated · 원문` (globe line icon; "원문" = original text): `pink-50` background, `pink-600` text; tap toggles to the original
- `Point review` (point-awarded review marker, planning proposal 2.14): `gray-50` background, gray text

### 3.3 Product Card (Grid)

```
[Photo 3:4, radius 8]  top-left badge, bottom-right heart (white line)
Seller name          11 / 700
Product name line    12 / gray-700, ellipsis
20% ₩79,920          14 / 800, discount rate in pink-600
[Free shipping]      chip
★ 4.8 (4,888)        10 / gray-500
```
- Home, search, and category use a **3-column** grid; community-tagged product rows scroll horizontally, showing 2.5 items.
- Prices are shown in KRW only. Foreign-currency conversion is shown only on the detail page (cards would become too complex).

### 3.4 Header

- Home: **white background** (1px `gray-200` line below), logo header form on the left; on the right, language button (`EN`, bordered chip) + shopping cart. Below it, a white search bar (`Search in English or 한국어`).
- Other screens: white background, back arrow on the left, title 17/700 in the center, share and shopping cart on the right.

### 3.5 Bottom Tab Bar (Planning Proposal 2.6)

Five tabs: `Home · Category · Community · Chat · My`. Active is black + bold; inactive is `gray-500`. A pink dot appears on Chat when there is a new message.

### 3.6 Bottom Sheet

Top corners radius 22, handle (40×4, `gray-300`), background dimmed with `dim`. Used for option selection, filters, coupon selection, and language selection.

### 3.7 Input Fields

Height 48, radius 10, `gray-300` border; on focus, black 1.5px. Text 16 (prevents iPhone auto-zoom). Errors appear as one line of `red-500` 12px below the field.

### 3.8 Strip Banners (Top of Detail Page)

- Coupon strip: `pink-50` background + `pink-100` border + `pink-600` text
- Payment safety strip: black background + white text + pink emphasis (`✓ Pay with Visa · Master · JCB`)

### 3.9 Empty States and Errors

No illustrations. Use a large line icon (48) + one-line title + one button. Example: no search results → `No results` + similar products + `Ask the community` button (C-20).

---

## 4. Display Rules for Foreign Users

| Item | Rule | Related story |
|---|---|---|
| Price | KRW shown large. Only on the detail page, a small `≈ US$55 · charged in KRW` line below. Currency follows the language/country setting | C-41 |
| Size | User's own country standard comes first; Korean size shown small in parentheses: `US 4–6 (KR 55)`. Converted values are labeled `For reference` below | C-25 |
| Measurements | cm and inch together: `Chest 52cm / 20.5in` | C-25 |
| Color | Color dot + color name in the user's language | C-26 |
| Translation | Globe icon + `Translated` chip on every translated place; tap to see the original. Numbers, dimensions, and amounts keep the original values | C-23, 2.10 |
| Sold out | Strikethrough on the option + `Sold out`; cannot be selected | C-29 |
| Address | English input → Korean address shown small alongside | C-36 |
| Name | English names allowed; Korean mobile number required | C-37 |
| Date | `Dec 9 (Wed)` format; 24-hour time | — |

---

## 5. Consumer App and Mobile Web (PWA) Screens

Reference screen width 390 (iPhone 14). The PWA shows the same screens; on PC browsers, they display centered at 480 width (planning proposal 2.15).

### 5.1 Start, Sign-up, Onboarding

| Screen | Composition | Revenue point |
|---|---|---|
| Splash | Black background + default logo, under 1 second | — |
| Language select (first run) | Auto-selected to device language; one `Continue` tap finishes it | Prevents drop-off on first screen |
| Login sheet | Bottom sheet when user taps buy, wishlist, chat, or write. Google / Apple / Email buttons; top line `Sign up and get 20% off your first order` | Sign-up at the moment of wanting to buy (C-04) |
| Terms agreement | One "agree to all" checkbox + 3 required / 1 optional items separated; each item has `View` | C-07 |
| Email sign-up | Email → password → verification email notice screen (`Check your inbox`) | C-09 |
| Style survey | 4 steps, pink progress bar at top. ① Pick style images in 2 columns (multiple) ② Category chips ③ Usual size (user's country standard) ④ Budget slider. `Skip` on every step | C-12 |
| Survey complete | Pink coupon card appears + `Start shopping` | First-purchase conversion (C-13) |

After login, the user **returns directly to the screen and action they were on** (C-04). Guest cart merges with a toast notice (C-05).

### 5.2 Home (Mockup Screen 1)

From top to bottom:
1. (PWA only) `Open in app` top strip; dismissing hides it for 7 days
2. White header (logo header form) + search bar
3. Main banner carousel (seasonal feature), bottom-right `1 / 12`
4. Category circles in one horizontal scroll row (Outer, Knit, Dress, Pants, Bags, Beauty, New...)
5. Members who have not finished the survey: thin pink strip `Finish style quiz, get 20% off · Go ›` (C-14)
6. `Picked for you` 3-column recommendation feed, infinite scroll. One of every 5 slots is an exploration slot with a small `Discover` label above the card (C-17)
7. `Trending OOTD` horizontal scroll in the middle (popular community posts)

### 5.3 Category and Search

- Category: vertical main-category tabs on the left; sub-category photo-circle grid on the right.
- Search: recent search chips, popular searches (English). Results have a top filter chip row `My size · Price · Color · Free shipping` + sort. `My size` is on by default if a survey size exists.
- Typo correction: one line `Showing results for "cardigan"`.

### 5.4 Product Detail (Mockup Screen 2)

Order is the revenue design.
1. Photo carousel (3:4, dot indicators)
2. Seller name › + `Translated · 원문` chip
3. Product name (17/600), rating · review count · OOTD count
4. Price: original price struck through / discount rate (pink) + sale price (24/800) / `≈ US$55 · charged in KRW` + `↓ Coupon` button on the right
5. One coupon strip (only for guests and first-purchase targets)
6. Info table (gray-line rows): Size (personal size recommendation + Size guide), Payment (Visa, Master, JCB, UnionPay OK), Shipping (shipping fee and dispatch deadline), Points (photo review 500P · OOTD 1,000P)
7. Tabs: `Details · Size · Reviews · OOTD · Q&A` (pinned to top on scroll)
   - Details: translated images by default, `See original image` toggle (C-24)
   - Size: conversion table + measurements in cm/inch, `For reference` note
   - Reviews: size feel bar (small / fits / large), height and usual size shown, point review marker
   - OOTD: 2-column outfits tagged with this product
   - Q&A: `Ask the seller` button → chat
   - Cosmetics: add an `Ingredients` section (translated + original) (C-27)
8. Fixed bottom bar: heart (wishlist count) · `Ask` (chat) · **`Buy now`** (black)

### 5.5 Option Selection Sheet (Mockup Screen 3)

- Color: color dot + name chip; selected state is a black 1.5px border
- Size (US): 4-column cells, large US text / small KR text; sold-out sizes struck through. `Size guide` on the right
- Notice line: `Converted from Korean sizes, for reference.`
- Selected option box: option name, quantity − 1 +, amount
- Total: shows the price after coupon applied (discount amount in pink)
- Two buttons: `Add to cart` (Secondary) + `Buy now` (Primary)

### 5.6 Shopping Cart

- Cards grouped by seller; each group shows its shipping fee and a `₩8,000 more for free shipping` progress bar (pink), raising average order value
- Select-all checkbox; option changes via bottom sheet
- Fixed bottom: total + `Checkout (3)`

### 5.7 Order Form and Payment (Mockup Screen 4)

Order: shipping address → ordered items → discounts (coupon auto-applies at maximum; points `Use all`) → **payment method (overseas cards at the top, left-most)** → amount summary → fixed bottom: `You earn 400P` + `Pay ₩79,920` (pink).
- When an overseas card is selected, an info box expands: charged in KRW, exchange rate and overseas transaction fees may apply, refunds also in KRW (planning proposal 2.9)
- When a Korean card is selected: `Next screen is in Korean. Here's what to tap.` English guide screen shown first (C-42)
- Payment failure: sheet with reason (limit exceeded / authentication failed / overseas payment blocked) + `Try another card` / `Use Korean card or bank` (C-43)

### 5.8 Payment Complete

Large green check + `Order placed` + amount, estimated dispatch date. Below: `Turn on order alerts` (timing of notification permission request, C-15) + `Keep shopping`. PWA shows an `Add to Home Screen` guide here.

### 5.9 Order History and Details

- Status filter chips: All · Paid · Preparing · Shipped · Delivered · Cancelled
- Five-step status progress bar (current step marked with a pink dot)
- Buttons: `Track`, `Cancel` (only when possible), `Confirm purchase`, `Problem with order` (claim)
- Overseas card refunds: cancellation time, amount, approval number, `3–10 business days` notice, `Download receipt`. After 10 business days, `Get help from Kovil` becomes active (2.9)

### 5.10 Chat

- List: seller logo + last message (translated) + time; unread pink dot
- Product/order card pinned at the top of the conversation
- My bubbles black; the other party's bubbles `gray-50`. Translated bubbles have a small `Translated · See original` below
- If no reply for 24 hours, top strip: `Kovil is contacting the seller` (C-34)
- Starting a claim: question-flow screens (ordered item → type → reason → photos → desired resolution), then the chat room is created; the first message is a summary card

### 5.11 Community

- Top tabs: `OOTD · Questions · Reviews`
- OOTD feed: 2-column photo cards (4:5); below each card, author's country flag + name, like count
- Post detail: photos → body (translation chip) → **tagged product horizontal cards (price + shortcut)** → comments
- Write button: floating black circular `+` at bottom-right; the write screen shows a pink `Earn 1,000P` notice at the top

### 5.12 My Page

- Top: profile + three number cells for points, coupons, and wishlist (numbers large)
- Order status icon row (Paid → purchase-confirmed counts)
- Menu list: Orders, Wishlist, Points, Coupons, Addresses, My posts, Notifications, Language, Style quiz, Account, Terms, Log out
- Guests: login card (`Sign up · 20% off first order`)

### 5.13 Notifications

By type icon (order, chat, comment, points, wishlist discount) + one line + time. Wishlist discount notifications show the product thumbnail and discount rate (pink).

---

## 6. Seller Center (PC Web, Korean)

Sellers work only in Korean. These are work screens with **higher information density and a calmer look** than the consumer app.

- Reference width 1280–1440; left sidebar 220 (black background, logo + `Seller` label); main area white background
- Font Pretendard, body 14, tables 13. Pink is used only for **numbers that need action and primary buttons**
- Tables: row height 48, header `gray-50`, numbers right-aligned; status uses colored dot + text chip (payment complete black, shipping preparing amber, shipping in progress blue `#2E90FA`, complete green, cancelled gray)
- Responsive: Today's tasks, orders, and chat switch to card-style lists at phone width

| Menu | Key screen content |
|---|---|
| Today's tasks (home screen) | Six number cards in one row: new orders, shipping deadline approaching (amber), missing tracking numbers, chats awaiting reply, claims, deleted products. Tapping a card opens its list |
| Products | List (inline edit of stock and price); registration form in steps: basic info → options (when Korean size is selected, a preview of US·EU·UK·JP appears on the right) → measurements (required) → images (original/translated side by side) → display attributes → cosmetics required disclosures |
| Orders and shipping | Status tabs + table; check then `Confirm order`; tracking number input + Excel bulk upload; cancel sold-out items |
| Chat and claims | Conversation list on the left, conversation in the middle (buyer messages shown in Korean translation), order and claim summary card on the right + approve/reject. Frequently used reply buttons |
| Sales and settlement | Sales graph (daily, weekly, monthly); settlement scheduled and completed tables; per-order sales commission and payment commission |
| Store settings | Card form per section |
| Notices | List + warning history |

---

## 7. Admin Console (PC Web, Korean)

Uses the same components as the Seller Center, but the sidebar is **dark gray `#1F1F1F`** with a red `ADMIN` chip at the top to prevent mistakes.

| Menu | Key screen content |
|---|---|
| Dashboard | Number cards (products registered today, overdue chats, claims requesting help, tracking anomalies) + daily transaction volume and signup graphs |
| Products registered today | Date picker + card grid (photo, product name original/translated, size conversion); each card has `Delete` (reason selection) |
| Sellers | Onboarding review (document preview + approve/reject); seller detail (metric cards for sold-out rate, response time, claim rate; warning history) |
| Commission | Rate table by category and by payment method + effective date; rate increases can only be selected 30 days later or after |
| Coupons and points | Creation form; issuance and usage status table |
| Order and tracking monitoring | Four anomaly-type tabs |
| Chat and claims | Seller Center chat screen + original/translation toggle + ex officio refund |
| Refunds and settlement, community, members, referral settings, notices | Common pattern of table + detail panel |

Dangerous actions (delete, suspend, ex officio refund) use a red button + confirmation modal requiring a reason.

---

## 8. Copy Tone (English UI)

- Friendly and short. `Buy now`, `Add to cart`, `Ask the seller`, `Get 20% off`
- Lead with benefits as numbers: `Earn 1,000P`, `₩8,000 more for free shipping`
- Errors give reason + fix: `Your card was declined for overseas payments. Try another card or a Korean card.`
- Keep Korean-flavored words as they are: `OOTD`, `K-fashion`, `Kovil pick`

---

## 9. When Making Screens with AI (Prompt to Prevent Awkwardness)

Attach the following every time a screen is made with an AI tool.

```
Follow this design guide (kovil-design-mvp.md) strictly.
- Colors: only tokens from 2.1; pink only for discounts, coupons, selection, and payment buttons
- Font Pretendard; sizes limited to the 6 steps in 2.2
- Spacing in multiples of 4; left/right 16
- Product photos 3:4; product cards follow the 3.3 structure exactly
- No shadows, no gradient buttons, no emoji (rule 1-1)
- Reference: Zigzag screen structure in kovil/design/refs/
- Copy follows section 8 tone; use realistic product names and prices (no Lorem ipsum)
Screen to make: [screen name, paste the relevant items from section 5]
```

Review checklist
- [ ] Does each screen have exactly one black primary button?
- [ ] Is pink used only in the designated places?
- [ ] Are all photo ratios 3:4?
- [ ] Do price, size, and translation displays follow the section 4 rules?
- [ ] Is there no text smaller than 11px?
- [ ] Are button heights 44 or greater?

---

## 10. Next Steps

1. Secure 10–20 real product photos → place in the mockup to confirm the final tone
2. Mockups for the remaining consumer screens (cart, order details, chat, community, My, sign-up and survey)
3. Mockup for Seller Center "Today's tasks" + product registration
4. Move to Figma and turn into a component library (optional)
5. Phase 2 and 3 design guides are separate files (`kovil-design-phase2.md`, `kovil-design-phase3.md`)
