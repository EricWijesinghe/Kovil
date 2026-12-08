# Kovil (코빌) Phase 3 Design Guide v1

> Covers only the screens that are new or changed in the Phase 3 model (service plan section 4, execution plan Steps 8–9).
> Base rules follow `kovil-design-mvp.md` (v1.3, confirmed). Phase 2 additions follow `kovil-design-phase2.md`. This document adds only **2 new tokens** for live screens (1.1).
> Design mockup: `kovil/design/phase3-v1.html`
> Reference document: Kovil service plan v2, section 4, Phase 3 model
> Decision criterion: does it help revenue? The Phase 3 revenue points are **new revenue streams (ad CPC, live commission)** and **low-cost new customer acquisition (share rewards)**, and that both of these do not harm recommendation trust.

---

## 0. Phase 3 changes at a glance

| Area | Additions / changes | Related stories |
|---|---|---|
| Share rewards | Referral link on product and OOTD sharing, friend sign-up coupon, referrer 3,000P, My > Referral status | C3-01–C3-08 |
| Live shopping | Home Live tab, live viewing screen (real-time captions, translated chat, product list, instant purchase, live coupon), notifications, replays | C3-09–C3-15 |
| Ads | Feed and search ad display, "Why this ad?", opt out of personalized ads | C3-16–C3-18 |
| Sellers | Ad balance top-up, create ad, report; live application, scheduling, broadcasting (seller app), report | S3-01–S3-14 |
| Admin | Ad share, bid price, stop, revenue, invalid clicks; reward conditions, abuse detection, clawback; live approval, monitoring, forced end, commission | A3-01–A3-12 |

---

## 1. Phase 3 tokens and components

### 1.1 Live-only tokens (2 added)

| Token | Value | Use |
|---|---|---|
| `live-red` | `#FF2D55` | `LIVE` badge background only. Not used anywhere else |
| `scrim` | `rgba(0,0,0,.45)` → transparent gradient | Text legibility over live video; top and bottom 25% of height each |

The live viewing screen has UI overlaid on video, so it uses **white text + scrim**. All other Phase 3 screens keep the MVP white background rule.

### 1.2 Ad label `Ad`

- At the far right of the seller name line on a product card: gray 10px `Ad` text + info icon (i, 12px). No box or colored background
- Card shape must be **exactly the same** as a regular card. Do not make ads larger or more flashy (protects recommendation trust, risk 4.6)
- Tapping `Ad ⓘ` opens a bottom sheet: `Why you see this ad` + one-line reason (`This store paid to show it to people who like coats.`) + `Ad settings` text button (C3-17)
- Limits: at most 1 ad per 10 feed items; search results: top 2, then 1 per every 20 results after that (set by admin)

### 1.3 `LIVE` badge

- `live-red` background, white text 11/800, corner radius 4, with a white dot in front (6px, blinks once per second; stops when reduced-motion setting is on)
- Next to it, viewer count `1.2k watching` (white 12px on scrim)
- Scheduled broadcasts use a black-background badge `Dec 12 · 20:00`

### 1.4 Referral link share sheet

Extends the MVP share bottom sheet that opens from the share button.
```
Share and earn 3,000P                  ← 17/700
When a friend buys with your link.     ← 13 gray
[product thumbnail + product name + price]          ← same as link preview
[ kovil.app/p/8812?r=MIA23   Copy ]   ← input-field look, gray background
( WhatsApp )( Instagram )( LINE )( Messenger )( More )   ← official app icons, circle 48
This month: 7 of 10 rewards left       ← 12 gray (C3-07)
```

---

## 2. Consumer screens

### 2.1 Home top tabs added (mockup 1)

Below the search bar under the header, add top tabs: `For you · Live · Best · New`. The 5 bottom tabs (Home, Category, Community, Chat, My) **do not change**.

- `For you` feed mixes in ad cards (1.2)
- `Live` tab (C3-09):
  - Top: `Live now` horizontal scroll: 9:16 vertical thumbnail (width 140), `LIVE` badge + viewer count, broadcast title up to 2 lines below, seller name
  - `Coming up`: list rows (square thumbnail 64, black date/time badge, title, featured product price), with a `Remind me` pill button on the right → after tapping, shows `Reminder set` in gray (C3-10)
  - `Replays`: 2-column 9:16 thumbnails + play length, kept for 90 days

### 2.2 Live viewing screen (mockup 2)

Full-screen vertical video. From top to bottom:
1. Top scrim: seller logo circle 32 + seller name + `Follow` pill with white border; on the right `LIVE` + viewer count; close X
2. Pinned product card (product pinned by seller, S3-12): white card, corner radius 6, thumbnail + product name 1 line + discount rate and price + small black `Buy` button
3. Center-bottom of video: **real-time captions** — semi-transparent black box (rgba 0,0,0,.6), white 15/600, max 2 lines, in the user's language (C3-11)
4. Bottom left: translated chat stream — latest 5, white 13, user IDs in bold, seller replies get a pink `Seller` chip (C3-12)
5. Fixed bottom bar: input field (`Ask in any language`), product list button (bag icon + product count badge), heart, share
6. If a live coupon is active, a pink strip above the bottom bar: `Live-only 15% off · applied at checkout` (C3-14)

- Product list button → bottom sheet (height 60%): product list + `Add` / `Buy now` on each row. Options reuse the MVP option sheet. **Video keeps playing behind it** (C3-13)
- Captions can be turned off in settings (CC icon)

### 2.3 Replays

Same as the live screen, except the bottom bar is replaced by a playback bar plus pink dot markers at the time points where products were introduced. Tapping a marker jumps to that scene.

### 2.4 Share rewards

| Screen | Content |
|---|---|
| Share sheet | 1.4 |
| Friend's landing page for the link (PWA) | MVP product detail + top pink strip `Mia invited you · ₩3,000 off your first order` (C3-03, C3-04) |
| Friend sign-up complete | One referral coupon card added to the MVP survey-complete screen's coupon cards |
| My > Invite friends (mockup 3) | Large number at top `9,000P earned`; below, a 4-step number row `Visited 24 · Joined 6 · Waiting 2 · Paid 3`; `This month: 7 of 10 left` progress bar (pink); friend list (masked names, status chips); unpaid rows in gray with reason (`Returned`, `Expired`, `Same device`) (C3-06, C3-08) |
| Reward payout | Push: `Your friend's order is confirmed. +3,000P` |

### 2.5 Settings > Ads

One toggle `Personalized ads` + 2-line description. When turned off: `You'll still see ads, but based on categories only.` (C3-18)

---

## 3. Seller app addition: live broadcasting

| Screen | Content |
|---|---|
| Broadcast prep | Full-screen camera preview + bottom sheet: broadcast title, number of linked products, live coupon, one-line banned-expression notice (`Exaggerated efficacy claims or false origin claims may end the broadcast.`) + large pink `Start broadcast` button (this screen only is the exception where the primary button is pink) |
| Broadcasting | Top `LIVE 00:42:13` + viewer count + remaining time (max 2 hours); right-side vertical question panel (Korean translation, original text small, S3-11); bottom product row (tap to pin on viewer screen; pinned product gets a pink border, S3-12); `End` button only works when long-pressed |
| Broadcast ended | Summary numbers: viewer count, peak concurrent viewers, live orders, revenue (S3-13) |

---

## 4. Seller center (PC) additions

| Menu | Screen |
|---|---|
| Ads > Ad balance (광고비) | Large balance number + `Top up` (selectable chips in 50,000 KRW units) + `Deduct from settlement` toggle with description + top-up/usage history table + tax invoice download (S3-01, S3-02) |
| Ads > Create ad (광고 만들기) | 3 steps on one page: select product (search products on sale, thumbnail grid) → daily budget (minimum 10,000 KRW) → max bid per click (minimum 100 KRW); right next to the input field, gray `Average cost per click in this category, last 7 days: ₩182` (S3-04). Right side: consumer feed preview (ad card appearance) |
| Ads > Report | Date range + 6 metric cards (impressions, clicks, CTR, amount spent, ad-driven order revenue, ad ROAS) + daily line chart (amount spent gray, revenue pink) + per-ad table (pause toggle on each row, edit budget, 5-minute reflection notice) + gray one-line `n invalid clicks excluded` (S3-05–S3-07) |
| Live > Application and booking (신청·예약) | Before applying: application form + status (under review / approved / rejected). After approval: weekly broadcast calendar + `Book broadcast` form (date and time, title, up to 20 products, live coupon) (S3-08, S3-09) |
| Live > Report | Table per broadcast + broadcast detail (viewing trend graph, orders per product) |
| Settlement statement (정산서) | Add columns `Ad deduction`, `Live revenue`, `Live commission` (S3-14) |

---

## 5. Admin console additions

| Menu | Screen |
|---|---|
| Ads > Settings | Feed ad cap (n of every 10 items), number of search ad slots, minimum bid table by category (note: applies next day) (A3-01, A3-02) |
| Ads > Ad list | Running ads table (product, seller, bid, spent today, CTR) + `Stop` (modal requiring reason input) (A3-03) |
| Ads > Revenue | Ad revenue by date, click count, average cost per click, number of advertising sellers + number of invalid clicks excluded (A3-04, A3-05) |
| Rewards > Settings | Referrer reward, friend coupon, link validity period, monthly cap inputs (A3-06) |
| Rewards > Suspicious list (의심 목록) | Table: referrer, friend, matched-item chips (device / payment method / shipping address), status + red `Clawback` button (A3-07, A3-08) |
| Live > Approval | Application list + approve/reject (A3-09) |
| Live > Monitoring | Grid of thumbnails of broadcasts in progress (LIVE badge, viewer count). When a banned word is detected: card gets red border + detected sentence as caption + top alert. Tapping a card shows the broadcast screen + red `Force end` button (reason required) (A3-10, A3-11) |
| Live > Commission | Table of live commission rate by category; same MVP commission change rules (A3-12) |
| Referrals > Prediction model | Metric cards for CTR, purchase conversion rate, ad ROAS + reuse of Phase 2 experiment screen |

---

## 6. Phase 3 copy (English UI additions)

| Situation | Copy |
|---|---|
| Ad label | `Ad` |
| Ad reason | `Why you see this ad` / `This store paid to show it to people who like coats.` |
| Live tabs | `Live now` · `Coming up` · `Replays` |
| Reminder signup | `Remind me` / `Reminder set` |
| Live chat input | `Ask in any language` |
| Live coupon | `Live-only 15% off · applied at checkout` |
| Share | `Share and earn 3,000P` / `When a friend buys with your link.` |
| Invite landing | `Mia invited you · ₩3,000 off your first order` |
| Reward cap | `This month: 7 of 10 rewards left` |
| Unpaid reason | `Returned` · `Link expired` · `Same device` · `Same payment` · `Same address` |

---

## 7. Phase 3 review checklist (added to MVP and Phase 2 checklists)

- [ ] Do ad cards match regular cards in size and shape, and is the `Ad` label present on every ad?
- [ ] Is `live-red` used only for the LIVE badge?
- [ ] Does every white text element on the live screen have a scrim or semi-transparent box behind it?
- [ ] Does the video keep showing when the product list sheet is open?
- [ ] Are amounts, coupons, and point figures left untranslated (as-is) in captions and chat?
- [ ] Are friends' names masked in referral status?
