# Kovil design screens (English spec)

Source files (read via base64-stripped copies in `scratchpad/_work/`):
- Phase 1 MVP: `scratchpad/design/코빌_디자인/1_MVP/MVP_시안.html` (primary, "v1.3")
- Phase 2: `scratchpad/design/코빌_디자인/2_2차/2차_시안.html` ("v1")
- Phase 3: `scratchpad/design/코빌_디자인/3_3차/3차_시안.html` ("v1")
- Brand: `scratchpad/design/코빌_디자인/브랜드/로고_시안.html`, `색상_비교.html`

Phone frame used by all screens: 360x760 device, 8px `#111` border, radius 40px, shadow `0 18px 40px #0003`, overflow hidden, white bg `#fff`, text `#111`, base `font-size:14px; line-height:1.4`. App UI is always light, even in the page dark mode.

Fonts: Pretendard 1.3.9 (CDN, fallback `system-ui, sans-serif`) for all UI text. Poppins 800 for the logo wordmark. Montserrat 900 for "STYLE". Logo-board-only: Fredoka 700, Pacifico 400, Gowun Dodum 400.

Base typography on the design board: body `16px/1.55`. h1 `clamp(28px,4vw,44px)` lh 1.08. h2.s 24px, margin 40px 0 6px. Lead text `#666` (dark `#a3a3a3`), max-width 66ch.

---

## Shared tokens (MVP, reused in 2차 and 3차)

| Token | Light | Dark (board only) |
|---|---|---|
| Board bg | `#f4f4f5` | `#0d0d0d` |
| Board ink | `#111` | `#f2f2f2` |
| Board sub | `#666` | `#a3a3a3` |
| Card | `#fff` | `#1a1a1a` |
| Line | `#e5e5e5` | `#2c2c2c` |

Colour roles (MVP system table):

| Name | Hex | Use |
|---|---|---|
| Kovil Pink | `#FF3E8A` | Points only: discount %, coupon, selected marker, pay button, logo wordmark, tag "NEW" |
| Black | `#111111` | Primary buttons, header STYLE, badges "BEST", selected borders |
| White | `#FFFFFF` | Backgrounds |
| Gray 50 | `#F4F4F5` | Dividers as blocks, chips, search bg, sheet blocks |
| Pink 600 | `#E5226F` | Small pink text (discount %, "Translated" text, coupon amounts) |
| Pink 50 | `#FFF0F5` | Coupon strip, "Translated" pill, coupon bg |
| Gray 500 | `#888888` | Secondary text |
| Green | `#12B76A` | Success, completed (3차 invite amounts) |

Other colours seen in the screens (not in the MVP token table):
- Border light `#eee` / `#f0f0f0` / `#f3f3f3` (hairlines), `#ddd` (control outline), `#ccc`/`#aaa` (disabled/strike), `#999` (tertiary).
- Text dark `#111`, mid `#555`, `#666`, `#444`.
- Sheet dim `#0008` (MVP), `#0006` (3차 ad sheet).
- Pink tint `#FFE3EE` (category selected circle, colour swatch pink).
- Pink border `#FFC9DD` (`.bnr.p` outline).
- Status 2차: `#FEF0C7`/`#B54708` (shipping ready), `#D1E9FF`/`#175CD3` (in transit), `#111`/`#fff` (paid). Warning `#F79009`.
- Live badge `#FF2D55` (3차, not the brand pink; flag below).
- Payment logos: PayPal `#003087`, Kakao `#FEE500`, Naver `#03C75A`, Toss `#0064FF`.

Radius scale (MVP rules): badge 4, photo 8 (the CSS uses 2px on product photos, see "Inconsistencies"), button/input 12, banner/sheet 16 to 22, chip full (99px).

Spacing (MVP rules): multiples of 4 only: 4, 8, 12, 16, 24, 32. Screen side padding 16. Product card gap 12px vertical, 6px horizontal (grid padding 0 10px).

Shadows: almost none. Only the phone frame (`0 18px 40px #0003`) and the board cards (`0 4px 18px #0001` on brand board). Separation is by hairlines `#eee`/`#f0f0f0` and grey blocks `#f4f4f5` (8px bottom border).

### Shared component specs (exact CSS)

- **Header** `.hd`: bg `#fff`, bottom border `1px solid #f0f0f0`, flex space-between, centered, `padding:12px 16px`.
- **Logo lockup** `.logo`: lh 1, centered. `b` (kovil): `font:800 22px Poppins`, color `#FF3E8A`, letter-spacing `-0.8px`, block. `i` (STYLE): `font:900 6.5px Montserrat`, letter-spacing `4px`, normal style, color `#111`, margin-top 2px, padding-left 4px, block.
- **Icons** `.hi svg`: 22x22, stroke currentColor, fill none, stroke-width 1.8. Gap between icons 14px.
- **Lang pill** `.lang`: 12px, weight 700, border `1px solid #ddd`, radius 99px, padding 3px 9px. Shows "EN".
- **Search** `.srch`: margin 12px 16px, bg `#f4f4f5`, radius 10px, padding 11px 14px, color `#888`, flex, gap 8px. Icon 18x18 stroke `#888` width 2. Placeholder: "Search in English or 한국어".
- **Banner** `.ban`: margin 0 16px, height 300px, radius 6px, bg `#cbbfb3`, overlay gradient `linear-gradient(180deg,#0000 45%,#0008)`. Text block `.t`: absolute left 18 bottom 20, max-width 60%, white. Title `b` 22px lh 1.2. Date `span` 13px opacity .9. Counter `.cnt`: right 12 bottom 12, bg `#0007`, white, 11px, padding 3px 8px, radius 99px. Copy: "Dec 8 – Dec 14" / "Winter outer week ~45% + coupon pack" / "1 / 12".
- **Category row** `.cats`: flex, gap 12px, padding 16px, horizontal scroll, no scrollbar. Item `.cat` width 56, 12px centered. Circle 56x56, radius 50%, bg `#f4f4f5`, bottom margin 5px. Selected `.cat.on div` bg `#FFE3EE`. Labels: Outer, Jacket, Pants, Boots, Bags, Knit, Coat.
- **Coupon strip** `.sv`: margin 4px 16px 0, radius 6px, bg `#FFF0F5`, color `#111`, padding 10px 12px, 13px, flex space-between, gap 10px. `b` color `#E5226F`. `.go` pink `#E5226F` 700 12px nowrap.
- **Section header** `.sec`: flex space-between, baseline, padding 18px 16px 10px. `b` 17px. Link `a` 12px `#888`.
- **Product grid** `.grid3`: 3 columns, gap `12px 6px`, padding 0 10px.
- **Product card** `.pc`: `.im` aspect-ratio 3/4, radius 2px, relative, overflow hidden. Heart `.ht` 20x20 at right 6 bottom 6 (white stroke 2). Tag `.tg`: absolute left 5 top 5, 10px weight 800, white on `#111`, padding 2px 5px, radius 4px. `.tg.p` bg `#FF3E8A`. Shop name `.sl`: 11px weight 700, margin-top 6px. Product name `.nm`: 12px `#555`, one line, ellipsis. Price `.pr`: 14px weight 800, nowrap; discount `em` `#E5226F` normal style, margin-right 3px. Chip `.chipf`: inline-block, 10px `#666`, bg `#f4f4f5`, radius 4px, padding 1px 5px, margin-top 3px. Rating `.mt`: 10px `#999`.
- **Bottom tab bar** `.tab`: absolute bottom 0, full width, bg `#fff`, top border `1px solid #eee`, grid 5 columns, padding 8px 0 18px, 10px text `#888`. Icon 22x22 display block, margin 0 auto 2px. Active `.on`: color `#111`, weight 700. Tabs: Home (active), Category, Community, Chat, My.
- **Buttons** `.cta`: flex 1, bg `#111`, white, no border, radius 12px, height 50px, `font:700 16px Pretendard`. `.cta.o` (outline): bg `#fff`, color `#111`, border `1.5px solid #111`. `.cta.pk`: bg `#FF3E8A`. Rule: one black button per screen.
- **Coupon button** `.cpn`: border `1px solid #111`, radius 99px, padding 8px 14px, 13px weight 700, nowrap.
- **Translated pill** `.tr`: inline-flex, gap 6px, 11px, `#E5226F` text on `#FFF0F5`, radius 99px, padding 3px 9px, weight 700. Contains a globe icon (12x12, stroke currentColor, width 2) and the text "Translated".
- **Badges** `.tg` (see product card), and `.chipf` (free shipping).
- **Bottom sheet** `.sheet`: absolute left/right/bottom 0, bg `#fff`, radius `22px 22px 0 0`, padding `10px 16px 22px`. Grab handle `.grab`: 40x4, radius 9px, bg `#ddd`, centered, margin-bottom 12px. Dim `.dim`: inset 0, bg `#0008`.
- **Label row** `.lb`: 13px weight 700, margin 10px 0 8px, flex space-between. Link `a` 12px `#888` underline.
- **Note** `.note`: 11px `#888`, margin-top 6px.
- **Hairline list rows** use `border-bottom:1px solid #f0f0f0` or `#f3f3f3`.

---

## Phase 1: MVP (`MVP_시안.html`)

### Screen 1. Home (consumer)
- **Purpose:** browse, first-purchase coupon nudge, recommendations.
- **Layout (top to bottom, scrolls inside `.in`, padding-bottom 84px for tab bar):**
  1. Header `.hd` (logo lockup left; EN pill + bag icon right).
  2. Search `.srch`.
  3. Banner `.ban` (300px).
  4. Category row `.cats` (7 circles).
  5. Coupon strip `.sv`: "Finish style quiz, get **20% off**" + "Go ›".
  6. Section "Picked for you" + "See all", then 3-col grid (6 cards).
  7. Section "Trending OOTD" + "See all", then 3-col grid (3 cards, reversed order of items 0..2).
  8. Fixed tab bar `.tab`.
- **Product card content:** shop name (e.g. MIXXO, dear.min, Oiboy, lumiere, STUDIO S, hana_closet), product name, `NN%` in `#E5226F` + price `₩79,920` style, "Free shipping" chip, "★ 4.8 (4,888)".
- **Tags:** "BEST" (black) on MIXXO; "NEW" (pink) on lumiere.
- **States:** heart icon outline white (not toggled in mock). Category `.on` state shown on the 4th item (the mock sets `on` on none; the class exists).
- **Interactions (intended, from copy):** tap banner counter, tap category, "Go" to quiz, card tap opens detail. Coupon strip is a CTA to quiz.
- **Copy (EN):** Search placeholder "Search in English or 한국어". Banner: "Winter outer week / ~45% + coupon pack", dates "Dec 8 – Dec 14". Strip: "Finish style quiz, get 20% off". Sections: "Picked for you", "Trending OOTD", "See all". Tabs: Home, Category, Community, Chat, My.
- **Images:** the 3 real product photos (base64 PNG, indexes 0-2 in the page's `PH` array; the file-to-index mapping of `p1/p2/p3` is not verified). Banner and hero use photo index 2 at `center 30%`/`center 25%`.

### Screen 2. Product detail
- **Purpose:** show translated info, own-country size, overseas card payment before purchase.
- **Layout:**
  1. Back bar `.bk` (bg `#fff`, padding 12px 16px; back icon left, share and cart icons right, 22px stroke `#111` width 2).
  2. Hero `.hero`: height 420px, bg `linear-gradient(170deg,#ececec,#cfcfcf)`, photo index 2 at `center 25%`. Dots `.dots` at bottom 12: 5 dots, 6px, first `#fff`, others `#fff8`.
  3. Price block `.pd` (padding 14px 16px): shop row `.sel` (shop "MIXXO ›" bold `#111`, and `.tr` "Translated · 원문"). Product name `.pn` 17px weight 600, margin 8px 0 4px: "[Wool 50] Stand-collar half coat_MIWJHGV3PG". Rating `.rt` 12px `#666`: "★ **4.8** 4,888 reviews · OOTD 312". Price row `.price` (flex, align flex-end, margin-top 10px): `s` strike `₩99,900` (#aaa 13px), `.big` 24px weight 800 with `em` `20%` pink; "₩79,920"; `.rt` "≈ US$55 · charged in KRW". Right: `.cpn` "Get coupon".
  4. Promo banner `.bnr.p` (margin 12px 16px 0, radius 6px, bg `#FFF0F5`, text `#E5226F`, border `1px solid #FFC9DD`, 13px, flex space-between): "Sign up: up to **20% off** · 6 coupons" + "›".
  5. Key-value list `.kv` (padding 6px 16px; rows: grid 78px + 1fr, gap 8px, padding 8px 0, bottom border `#f0f0f0`, 13px; key `#888`, value `#111`): Size "US 4–6 (KR 55) fits most · Size guide (underlined)"; Payment "Visa, Master, JCB, UnionPay OK"; Shipping "Free · Ships in 2 days"; Points "Photo review 500P · OOTD 1,000P".
  6. Tabs `.ptabs` (5 cols, 13px `#888`, bottom border `#eee`, margin-top 6px; `div` padding 12px 0; active `.on` `#111` 700, `border-bottom:2px solid #111`): Details (on), Size, Reviews, OOTD, Q&A.
  7. Description (`.pd` 13px `#555`): "A soft wool-blend coat with a stand collar. Hip length, relaxed fit. Model: 168cm, wearing S."
  8. Fixed bottom bar `.bb` (absolute bottom 0, bg `#fff`, top border `#eee`, flex gap 10, padding `10px 14px 22px`): two `.ib` icon buttons (44px wide, 10px label `#555`; heart with "12k", chat with "Ask"), then `.cta` "Buy now" (black).
- **States:** dots first one active. Heart count shown as "12k".
- **Interactions:** tap "Get coupon" (opens coupon), "Size guide" link, tabs switch content, "Buy now" opens option sheet (Screen 3).
- **Copy (EN):** as above. Buy button "Buy now".

### Screen 3. Option select (bottom sheet)
- **Purpose:** choose colour, size, quantity, see total with coupon.
- **Layout:** background is the product photo (index 2, `center 25%`, `object-fit:cover`), dim `#0008` full, then sheet at bottom (`padding 10px 16px 22px`).
  1. Grab handle.
  2. Label "Color" + right "Black" (`#888` 400).
  3. Colour chips `.cols` (flex, gap 8px, wrap). Chip `.co`: border `1px solid #ddd`, radius 99px, padding `6px 11px 6px 7px`, 12px; swatch `i` 16x16 circle with border `1px solid #0002`. Selected `.co.on`: border `1.5px solid #111`, weight 700. Options: Black `#111` (selected), Charcoal `#555`, Navy `#1c2a5a`, Brown `#7a5236`, Beige `#d8c8a8`, Ivory `#f6f1e3`.
  4. Label "Size (US)" + "Size guide" link.
  5. Size grid `.szs` (4 columns, gap 8px). Item `.sz`: border `1px solid #ddd`, radius 10px, padding `8px 4px`, centered, 13px weight 700, `small` 10px `#888` weight 400 with KR size. Selected `.sz.on`: border `1.5px solid #111`, bg `#fafafa`. Sold out `.sz.x`: color `#ccc`, line-through. Options: 0–2 (KR 44), 4–6 (KR 55, selected), 8–10 (KR 66), 12 (KR 77, "Sold out").
  6. Note `.note`: "Converted from Korean sizes, for reference. Check measurements in Size guide."
  7. Pick box `.pick` (bg `#f7f7f8`, radius 12px, padding 12px, margin-top 14px): line "Black / US 4–6 (KR 55)" 13px weight 700; row `.r` with quantity stepper `.qty` (border `1px solid #ddd`, radius 8px, white; cells 30px wide: "−", "1", "+") and price "₩99,900" bold.
  8. Total `.tot` (margin 14px 0 12px, baseline flex): label 13px `#666` "Total (coupon applied)"; `b` 22px with `em` pink 15px "−₩19,980" then "₩79,920".
  9. Buttons `.two` (flex, gap 8): "Add to cart" `.cta.o`, "Buy now" `.cta` (black).
- **States:** colour selected, size selected, sold-out size disabled (struck through), quantity 1.
- **Interactions:** choose colour/size, stepper +/-, total updates with coupon. Disabled sold-out.
- **Copy (EN):** "Color", "Black", "Size (US)", "Size guide", "Converted from Korean sizes, for reference. Check measurements in Size guide.", "Total (coupon applied)", "Add to cart", "Buy now", "Sold out".

### Screen 4. Checkout (MVP)
- **Purpose:** confirm address, order, discounts, payment type, pay in KRW.
- **Layout:**
  1. Title bar `.ttl` (centered, bold, padding 14px, bottom border `#eee`; back chevron icon left 14px, 22px stroke `#111`).
  2. Address block `.blk` (padding 16px, bottom border `8px solid #f4f4f5`; heading `h4` 15px flex space-between, "Change" link `a` 12px `#888`): name "Mia Tran", phone, address "12, World Cup buk-ro 4-gil, Mapo-gu, Seoul", small Korean address (`#888`). Address text 13px lh 1.5.
  3. Order block: heading "Order (1)". Item `.it`: thumbnail `.th` 56x72, radius 2px, photo index 0 at `center 25%` cover; text: shop small `#888` "MIXXO · Free shipping", product name `b` 13px, "Black / US 4–6 (KR 55) · 1" 12px.
  4. Discounts block: "Coupon (best one applied)" with `.pk` "−₩19,980" (pink 700); "Points · 2,400P available" + "Use all" underlined. Line rows `.ln` (13px, padding 4px 0, label `#666`).
  5. Payment block: 2-column grid `.pay` (gap 8px). Tiles `.pm` (border `1px solid #ddd`, radius 12px, padding 12px, 13px weight 700, small `#888` 11px). Selected `.pm.on`: border `1.5px solid #111`, bg `#fafafa`. "Overseas card" (on) with card marks `.cards` (VISA, MC, JCB, UP; each 9px weight 800, border `#ddd`, radius 3px, padding `1px 4px`, color `#555`), small "No Korean ID needed". "Korean card / Bank" with "국내 카드 · 계좌이체".
  6. Info box `.info` (bg `#f7f7f8`, radius 10px, padding 10px 12px, 12px `#555`): "Charged in KRW. Refunds go back to your card in 3–10 business days, and the amount may differ slightly due to exchange rates."
  7. Totals block (no bottom border): Items ₩99,900; Shipping Free; Coupon −₩19,980 (pink); Total `.fin` (16px weight 800, top border `#eee`): ₩79,920.
  8. Fixed bottom `.bb` (column, gap 6px, align stretch): pink 12px bold centered "You earn 400P with this order", then `.cta.pk` "Pay ₩79,920".
- **States:** overseas card selected by default; points not applied (only "Use all" link).
- **Interactions:** Change address, select payment tile, "Use all" points, Pay.
- **Copy (EN):** "Checkout", "Ship to", "Change", "Order (1)", "Discounts", "Coupon (best one applied)", "Points · 2,400P available", "Use all", "Payment", "Overseas card", "No Korean ID needed", "Korean card / Bank", "Items", "Shipping", "Total", "You earn 400P with this order", "Pay ₩79,920".

### Design rules board (MVP, `#system`)
Six boxes in an auto-fit grid (min 380px). Copy is English-first with Korean notes.
- **Colour box:** 4x2 swatch grid `.sws` (gap 10px); swatches 52px tall radius 12px border `1px solid #0001`; name 13px, hex 12px `#888`. Eight swatches (see tokens table).
- **Typography box:** rows `.ty` (flex baseline, border-bottom `1px solid var(--line)`, padding 6px 0); samples: ₩79,920 24px "price", "Picked for you" 20px "screen title", "Wool-blend half coat" 17px "section title, product name", body 14px "Body text and buttons", card names 12px, badges 11px (minimum). Note: Pretendard for EN/KO; Poppins only for logo.
- **Buttons & badges box:** three 50px buttons (Buy now, Add to cart, Pay) with padding 0 22px; coupon button, translated pill, "Free shipping" chip, BEST tag (static), NEW tag pink (static).
- **Spacing & shape box:** multiples of 4; side margin 16; card gap 6; radius scale above; product photos always 3:4; shadows almost none.
- **Foreigner rules box:** price in KRW big, own-currency approx small below; size own-country first, KR in brackets; "Translated" pill with globe icon and "원문" (original) view; icon + short word, button labels max two words.

---

## Phase 2 (`2차_시안.html`) — new screens, same tokens

Shared additional CSS (new in 2차, all used in 2차 screens and reused in 3차):
- Payment list `.pml` border-top `1px solid #eee`; row `.pmr`: flex, align center, gap 10px, padding `13px 4px`, bottom border `1px solid #eee`, 13px. Selected `.pmr.on`: border `1.5px solid #111`, radius 8px, margin 4px 0.
- Radio `.rd`: 18x18 circle, border `1.5px solid #bbb`. Selected `.pmr.on .rd`: border `5px solid #111`.
- Logo chip `.lg`: 34x22, radius 4px, centered, 9px weight 800.
- Fee `.fee`: margin-left auto, `#888` 12px, nowrap. "Last used" tag `.lu`: 10px, bg `#f4f4f5`, radius 4px, padding 1px 5px, `#666`, margin-left 4px.
- Virtual account card `.vcard`: border `1px solid #e5e5e5`, radius 6px, padding 16px, margin 16px. Account number `.acc`: 20px weight 800, letter-spacing .3px.
- Copy button `.cp`: border `1px solid #111`, radius 99px, padding 5px 12px, 12px weight 700.
- Big icon `.big-ic`: 56x56 circle, bg `#FFF0F5`, centered, margin 28px auto 10px.
- Coupon row `.cprow`: flex space-between, padding 14px 0, bottom border `#eee`. Amount `b` 20px `#E5226F`. Small `#888` 12px.
- Stat tiles `.sk` (3 cols, gap 8, padding 0 16px); tile border `1px solid #eee`, radius 8px, padding 12px; number `b` 26px weight 800 lh 1.1; label 12px `#666`. Colours: hot `#E5226F`, warn `#F79009`, zero `#ccc`.
- Order list `.olist .o`: flex, gap 10, padding 12px 16px, bottom border `#f0f0f0`, 12px. Thumb `.th2` 44x58 radius 2px.
- Status tag `.st`: 10px weight 700, radius 4px, padding 1px 6px.
- Seller tag `.seller`: 10px, bg `#f4f4f5`, `#666`, radius 4px, padding 2px 6px, margin-left 6px.
- Tab strip `.ttabs`: flex gap 18px, padding 0 16px, bottom border `#eee`, 14px `#888`; active `.on` `#111` 700 with `border-bottom:2px solid #111`.
- Invoice header `.inv` and funnel `.funnel` (4 cols, 20px number, 11px `#888` label) and progress bar `.bar` (6px high, bg `#f0f0f0`, radius 9px; fill `i` `#FF3E8A`).
- Feed/list row `.fr`: flex space-between, padding 12px 16px, bottom border `#f3f3f3`, 13px; grey text `.gr` `#aaa`.

### Phase 2 Screen 1. Checkout with payment methods (결제수단 7개)
- **Purpose:** choose one of seven payment methods; fee changes total live.
- **Layout:**
  1. Title "Checkout" (`.ttl` with back chevron).
  2. Discounts block: "Store coupon · MIXXO −₩5,000" (pink), "Kovil coupon −₩19,980" (pink), "Points · 2,400P Use all", small `#888` 11px "Best combo applied".
  3. Payment block `h4` "Payment": list `.pml` with 7 rows:
     1. PayPal (selected, `.on`), logo `#003087` white "PayPal", tag "Last used", fee ₩1,200.
     2. Overseas card (logo `#111`, "CARD"), fee ₩0.
     3. KakaoPay (logo `#FEE500` text `#111`, "pay"), fee ₩0.
     4. Naver Pay (`#03C75A`, "N"), fee ₩0.
     5. Toss Pay (`#0064FF`, "toss"), fee ₩0.
     6. Bank transfer (`#f4f4f5`, "BANK"), fee "Pay within 24h".
     7. Korean card / Bank (`#f4f4f5`, "KR"), fee ₩0.
  4. Info box `.info`: "PayPal charges in KRW. Refunds may differ slightly due to exchange rates."
  5. Totals (no border): Items ₩99,900; Discounts −₩24,980 (pink); Payment fee ₩1,200; Total `.fin` ₩76,120.
  6. Fixed bottom `.bb`: `.cta.pk` full width "Pay with PayPal".
- **States:** selected row uses `.pmr.on` (black 1.5px border, radius 8px). The PayPal tag "Last used" is the default selection. Total changes with fee.
- **Interactions:** tap a payment row (radio becomes 5px black dot), fee and total recalculated, pay button label changes to the chosen method.
- **Copy (EN):** above. Note: the 2차 design guide says the payment-logo are placeholders; real brand marks must be used.

### Phase 2 Screen 2. Virtual account instructions
- **Purpose:** show bank details and deadline after "Bank transfer".
- **Layout:**
  1. Title "Order" (`.ttl`).
  2. Icon `.big-ic` with clock icon (28x28 stroke `#E5226F` width 2).
  3. "Almost done!" 20px weight 700, centered.
  4. "Transfer to confirm your order" 13px `#666` centered, margin-top 4px.
  5. Account card `.vcard`: "Transfer **₩79,920** by **Dec 9, 16:30**" (deadline `#E5226F`); "Shinhan Bank" 12px `#888` margin-top 12; account row `.row2`: "XXX-XXX-XXXXXX (mock)" (`.acc`) + "Copy" (`.cp`); "Account holder: Kovil" 12px `#888`; rules block (border-top `1px solid #eee`, margin-top 12, padding-top 10, 12px `#555`, lh 1.6): "Send the exact amount. Other amounts are rejected." / "Your order is confirmed automatically within 1 min." / "We'll remind you 3 hours before the deadline."
  6. Order item row `.it` (padding 0 16px): thumb 56x72 (photo 0), "MIXXO", "[Wool 50] Stand-collar half coat", "Black / US 4–6 (KR 55) · 1".
  7. Fixed bottom `.bb`: "Keep shopping" `.cta.o` + "View order" `.cta` black.
- **States:** deadline in pink; copy button default. After copy, no state shown in mock.
- **Interactions:** Copy account number; Keep shopping; View order.
- **Copy (EN):** "Almost done!", "Transfer to confirm your order", "Transfer ₩79,920 by Dec 9, 16:30", "Shinhan Bank", "Copy", "Account holder: Kovil", the three rule lines, "Keep shopping", "View order".

### Phase 2 Screen 3. Seller coupon sheet
- **Purpose:** claim store coupons and Kovil coupon from product page.
- **Layout:** background photo (index 2 at `center 25%`), `.dim` `#0008`, sheet (padding 10px 16px 22px).
  1. Grab handle.
  2. Title "Coupons" 17px weight 700, margin-bottom 4px.
  3. Coupon rows `.cprow` (3):
     - "₩5,000" (`b` 20px pink), "MIXXO store coupon · over ₩50,000", "Until Dec 31", button `.cp` "Get".
     - "10%" pink, "Follow MIXXO · up to ₩8,000", "Until Dec 31", `.cp` "Follow & get".
     - "₩19,980", "Kovil first order 20%", "Ends in 3 days", grey text "Received" (12px `#aaa`, no button).
  4. Note 12px `#888` margin 12px 0: "1 store coupon + 1 Kovil coupon can be used together."
  5. `.cta` full width "Get all".
- **States:** Get (outline pill), Follow & get, Received (grey, no action).
- **Interactions:** claim each row, Get all claims the remaining.
- **Copy (EN):** above.

### Phase 2 Screen 4. Seller app home (Korean source copy, English spec)
- **Purpose:** seller's "today's to-do" on phone. Source copy in Korean; EN translation given.
- **Layout (padding-bottom 90px):**
  1. Header `.hd`: logo lockup + pill "판매자" (`.seller`: 10px, bg `#f4f4f5`, `#666`, radius 4px, padding 2px 6px); right: bell icon 22px.
  2. Greeting block (padding 16px 16px 10px): "Dec 8, Tuesday · MIXXO store" 13px `#888`; "14 tasks today" 20px weight 700; "Settlement due ₩3,482,100 · Dec 12" 12px `#666` with amount `#111` bold.
  3. Stat grid `.sk` (3 cols): New orders **6** (hot, pink), Ship soon **2** (warn, orange `#F79009`), No tracking no. **3** (hot), Chats waiting **2** (hot), Claims **1** (hot), Cancel requests **0** (zero, `#ccc`). Each tile: border `#eee`, radius 8, padding 12.
  4. Section "Recent orders" + "All" (`.sec`).
  5. Order rows `.olist .o` (3): thumb 44x58 with photo; name bold, option line, status chip + "EN · 10 min ago" in `#888`; price bold right.
     - "[Wool 50] Stand-collar half coat" · Black / 55 · 1 · status "Paid" (`#111` bg, white) · ₩79,920.
     - "Boxy short wool jacket" · Black / 66 · 1 · "Ready to ship" (`#FEF0C7`/`#B54708`) · ₩52,800.
     - "Hidden-button half coat" · Charcoal / 55 · 2 · "In transit" (`#D1E9FF`/`#175CD3`) · ₩117,840.
  6. Fixed tab bar `.tab` (seller tabs): Home (on), Orders, Chat, Products, More.
- **States:** status chips colour-coded; stat tiles colour-coded.
- **Interactions:** tap tile to filter orders, tap row to order detail, "All" to list.
- **Copy (EN):** "Today's to-do", "Store", "Settlement due", tile labels above, "Recent orders", "All", tab labels Home/Orders/Chat/Products/More. Source KR labels: 홈/주문/채팅/상품/더보기.
- **Note:** 2차 seller app mock uses Korean in body; the seller tab bar in code is Korean and the phone tab bar labels are Korean (`홈`, `주문`, `채팅`, `상품`, `더보기`).

---

## Phase 3 (`3차_시안.html`) — new screens, same tokens

Additional CSS:
- Live grid `.lv`: flex, gap 10px, horizontal scroll, padding 0 16px. Card `.lvc` flex `0 0 132px`. Video tile `.v` 132x234, radius 6px. Title `.tt` 12px weight 600, lh 1.3, margin-top 6. Shop `.sn` 11px `#888`.
- Live badge `.live`: bg `#FF2D55`, white, 10px weight 800, radius 4px, padding 2px 6px, inline-flex, red dot `:before` 5px white circle, gap 4px.
- Viewer count `.wt`: white 10px, text-shadow `0 1px 2px #0008`.
- Upcoming row `.up`: flex gap 10, padding 10px 16px, bottom border `#f3f3f3`. Thumb `.th3` 60x60 radius 4px. Date tag `.dt`: bg `#111`, white, 10px weight 700, radius 4px, padding 1px 6px. Remind button `.rm`: border `1px solid #111`, radius 99px, padding 6px 10px, 11px weight 700.
- Live viewer `.lvscr` (absolute inset 0, bg `#000`, image object-position `center 30%`). Gradient scrims `.sc.t` (top 25%, `#0008`→transparent) and `.sc.b` (bottom 45%, transparent→`#000a`).
- Top bar `.lt`: absolute top 14, left/right 12, white 13px, flex gap 8. Avatar `.av` 30x30 circle white with "MX" (Poppins 800 10px, `#111`). Follow pill `.fl`: 1px white border, radius 99, padding 3px 10px, 11px weight 700.
- Pinned product `.pin`: absolute top 60 left 12, width 200, bg `#fff`, radius 6px, padding 6px, flex gap 8. Thumb `.th4` 40x52 radius 2px. Buy pill `.bb2`: bg `#111`, white, radius 6px, padding 5px 9px, 11px weight 700, margin-left auto.
- Caption `.cap`: absolute left/right 24, top 300, bg `#0009`, white 14px weight 600, lh 1.35, padding 7px 10px, radius 4px, centered.
- Chat list `.chatl`: absolute left 12, right 90, bottom 118, white 12px lh 1.45, text-shadow `0 1px 2px #0009`; name `b` margin-right 4px; seller marker `.sel2` (bg `#FF3E8A`, white, 9px weight 800, radius 3px, padding 1px 4px, no shadow).
- Live-only coupon bar `.lcp`: absolute left/right 12, bottom 72, bg `#FF3E8A`, white 12px weight 700, radius 6px, padding 8px 10px.
- Input bar `.lbar`: absolute left/right 12, bottom 20, flex gap 10. Input `.in2`: flex 1, border `1px solid #fff8`, radius 99px, `#fffc` 12px, padding 10px 14px. Icon circles `.ic2` 40x40, bg `#fff3`. Badge `.n`: absolute right -2 top -2, pink, 9px, padding 0 5px, radius 99.
- Invite screen: `.inv` (padding 20px 16px, centered, bottom border 8px `#f4f4f5`); big number `b` 30px weight 800 block. Funnel `.funnel` (4 cols) and bar `.bar`.
- Coupon/Feed sheet: see ad sheet below.
- Feed card: reuses `.pc`, `.sl` plus `.ad` (float right, 10px, `#999`, weight 400) "Ad ⓘ".

### Phase 3 Screen 1. Home live tab
- **Purpose:** "Live" tab on home. Shows live now, upcoming, replays.
- **Layout:**
  1. Header `.hd` (logo + EN pill + bag icon).
  2. Top tabs `.ttabs`: "For you", **Live** (active), "Best", "New".
  3. Section "Live now" (`.sec`).
  4. Horizontal live row `.lv`: 3 cards, each video tile 132x234 with badge `.live` "LIVE" top-left (`.lb2` at left 6 top 6) and viewer count "1.2k", "486", "211". Titles: "Winter coats ~50%, styling tips in English" (MIXXO), "Short jackets haul, try-on 160cm" (dear.min), "Office look for winter" (hana_closet).
  5. Section "Coming up".
  6. Two upcoming rows `.up`: thumb 60x60 + date tag "Dec 12 · 20:00", title "Padding week live", price "from ₩58,920" (`#888`), button "Remind me" (`.rm`). Second: "Dec 14 · 19:30", "Year-end party outfits", "from ₩32,800", button "Reminder set" with grey border `#ddd` and text `#888`.
  7. Fixed tab bar `.tab`.
- **States:** tab active "Live"; "Remind me" (action) vs "Reminder set" (done, grey).
- **Interactions:** tap live card to watch (Screen 2), tap "Remind me" to toggle.
- **Copy (EN):** above.

### Phase 3 Screen 2. Live viewing
- **Purpose:** watch a live stream, chat in any language, buy pinned item.
- **Layout (all absolute over the video):**
  1. Video `.lvscr` (image, cover, `center 30%`) + top scrim `.sc.t` + bottom scrim `.sc.b`.
  2. Top bar `.lt`: avatar "MX", shop name "MIXXO" (bold), "Follow" pill `.fl`, "LIVE" badge, "1.2k" viewer count, close X icon (20x20 white stroke 2).
  3. Pinned product card `.pin` (top 60): thumb 40x52, name "Stand-collar half coat" (single line, ellipsis, 90px), price row "**20%** ₩79,920" (pink %), button "Buy" `.bb2`.
  4. Caption `.cap` (top 300): "This coat is 50% wool, so it's warm but not heavy."
  5. Chat list `.chatl` (bottom 118): 4 lines: "linh_v: Is it ok for 165cm?", "yuki: Black please restock M!", "[Seller] MIXXO: Yes! Model is 168cm, wearing S.", "mia.t: Just ordered 🖤".
  6. Live coupon bar `.lcp` (bottom 72): "Live-only 15% off · applied at checkout".
  7. Input bar `.lbar` (bottom 20): input "Ask in any language", cart icon with badge "8", heart icon.
- **States:** LIVE badge (red), viewer count, Follow pill (outline white), pinned product visible. Seller message marked with `.sel2` "Seller".
- **Interactions:** Follow, Buy pinned product, tap caption/chat, send message, close X.
- **Copy (EN):** above. Note the 3차 guide: subtitle and translated chat are part of the Kovil promise.

### Phase 3 Screen 3. Feed with ad + "Why you see this ad" sheet
- **Purpose:** feed where ads look like normal cards with a small "Ad" label; a sheet explains why.
- **Layout:**
  1. Header `.hd`, tabs `.ttabs` ("For you" active, Live, Best, New).
  2. Section "Picked for you".
  3. 3-col grid `.grid3` of six `.pc` cards (same as MVP product card). The second card (STUDIO S, 41%, ₩58,920) carries `Ad ⓘ` float-right in `.ad`. Items: MIXXO 20% ₩79,920; STUDIO S 41% ₩58,920 (Ad); dear.min 18% ₩52,800; Oiboy 35% ₩71,360; hana_closet 22% ₩48,900; lumiere 10% ₩64,800.
  4. Dim overlay `.dim` (height 100%, bg `#0006`).
  5. Sheet `.sheet`: title "Why you see this ad" 17px weight 700; body 13px `#555` margin 8px 0 14px: "STUDIO S paid to show this to people who like coats. Ads are marked and never more than 1 in 10 items."; two buttons `.two`: "Ad settings" (`.cta.o`) and "Got it" (`.cta` black).
- **States:** ad label only on ad items. Sheet open.
- **Interactions:** tap "Ad ⓘ" to open sheet, "Ad settings" to settings, "Got it" to close.
- **Rules:** ad card = same shape as product card (no border, no badge), only the `Ad ⓘ` text is added; max 1 ad in 10.
- **Copy (EN):** above.

### Phase 3 Screen 4. Invite friends
- **Purpose:** referral share link, rewards earned, funnel, monthly cap, friend list.
- **Layout:**
  1. Title "Invite friends" (`.ttl` with back chevron).
  2. Hero `.inv`: "You've earned" 13px `#888`; big "**9,000P**" 30px weight 800; "Friend gets ₩3,000 off · You get 3,000P" 13px `#555`; row: link box (flex 1, bg `#f4f4f5`, radius 8px, padding 11px, 12px `#555`) "kovil.app/i/MIA23" + button "Share" (`.cta`, flex none, padding 0 18px, height 42px, 14px).
  3. Funnel `.funnel` (4 cols): Visited **24**, Joined **6**, Waiting **2**, Paid **3**. Labels 11px `#888`, numbers 20px.
  4. Monthly cap block (padding 14px 16px, bottom border 8px `#f4f4f5`): "This month" left, "**7 of 10 rewards left**" right; bar `.bar` with fill 30% (pink).
  5. Friend rows `.fr` (13px, padding 12px 16px, bottom border `#f3f3f3`): name masked (e.g. "Ng***n L.") left; right: "+3,000P" green `#12B76A` weight 700 for paid; "Waiting for delivery" `#888` for pending; grey `.gr` rows for not paid: "Not paid · Returned", "Not paid · Same device" (`#aaa`).
     - Ng***n L. +3,000P (green); Yu*** T. +3,000P (green); Am*** R. Waiting for delivery; Ch*** W. Waiting for delivery; Jo*** K. Not paid · Returned (grey); Sa*** P. Not paid · Same device (grey).
  6. Fixed tab bar `.tab` (Home, Category, Community, Chat, My; no active tab in the mock).
- **States:** reward (green), waiting (grey), not paid (light grey); cap bar.
- **Interactions:** Share opens system share sheet; friend rows read-only; cap bar informational.
- **Copy (EN):** above. Note: the names are masked to protect privacy (keep masking rule).

---

## Brand

### Logo construction (kovil-style wordmark)

Chosen lockup (used in headers and app icon): two-line, centred, line-height 1.

1. **Wordmark "kovil"**: font Poppins, weight 800, colour `#FF3E8A`, letter-spacing `-1.5px` (board size 34px). Header size: 22px, letter-spacing `-0.8px`.
2. **Tag "STYLE"**: font Montserrat, weight 900, colour `#111`, uppercase, letter-spacing 7px at board size (11px, padding-left 7px, margin-top 4px). Header size: 6.5px, letter-spacing 4px, padding-left 4px, margin-top 2px.

Inline SVG spec: no SVG logo file exists; the logo is typeset text. Equivalent SVG (for a vector, once fonts are outlined):

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 110" width="200" height="110">
  <rect width="200" height="110" fill="#FFFFFF"/>
  <text x="100" y="62" text-anchor="middle" font-family="Poppins" font-weight="800" font-size="60" letter-spacing="-3" fill="#FF3E8A">kovil</text>
  <text x="107" y="92" text-anchor="middle" font-family="Montserrat" font-weight="900" font-size="20" letter-spacing="7" fill="#111111">STYLE</text>
</svg>
```

Ratio: board lockup at 34px `kovil` : 11px `STYLE` (about 3.1 : 1). Header lockup at 22px : 6.5px (about 3.4 : 1). Use the header ratio when the app icon is small.

App icon variant (`로고_시안.html` option C in black tile): tile 96x96 (board) or 140x140 (big preview), radius 22px (96) or 32px (140), bg `#111`; "kovil" `#FF3E8A` 40px Poppins 800; "STYLE" `#fff` Montserrat 900 11px letter-spacing 5px, padding-left 5px. Pink-tile variant: bg `#FF3E8A`, kovil `#111` (or `#fff`), STYLE `#fff` (or `#111`).

Four logo options on the board (for reference):
- A: "kovil-style" one line, `-` in black. Poppins 800 34px.
- B: "kovil" Poppins 800 34px + "style" Poppins 400 24px.
- C (chosen): two lines, STYLE below. Poppins 800 34px + Montserrat 900 11px, letter-spacing 7px.
- D: Fredoka 700 30px "kovil-style" + Gowun Dodum 12px "코 빌" letter-spacing 4px. Korean sub-mark.

Colours: pink `#FF3E8A`, black `#111`, white `#fff`. Rule (MVP): header on white with pink kovil + black STYLE; black-tile logo only for app icon and splash.

### Colour options board (`색상_비교.html`)
- A (chosen in MVP): Kovil Pink `#FF3E8A`, soft `#FFE3EE`, black `#111111`. Closest to Zigzag references.
- B: Deep Rose `#E0245E`, soft `#FCE6EC`, black `#111111`.
- C: Black-main, pink accent `#FF4F8B`, soft `#F2F2F2`, black `#111111`; screen bg black.
Each option shows a phone mock: logo "kovil." (Poppins 800 24px), tabs For You / Best / Sale / Beauty, banner (radius 16, padding 18, "Winter Week / Up to 50% off K-fashion picks", chip "Shop now"), 2-col product grid (aspect 3:4, radius 10, tags BEST/NEW), buy button (radius 12, padding 14, Pretendard 700 15px).

---

## Inconsistencies / things to check (not resolved by the mockups)
- Product photo radius: MVP rules say photos radius 8, but `.pc .im` uses 2px. Card images in the CSS are 2px.
- Pink text: MVP table uses `#FF3E8A` as the brand pink but says small pink text uses `#E5226F`; `.tag.p` uses `#FF3E8A` on white (contrast lower than `#E5226F` for small text).
- LIVE badge `#FF2D55` (3차) is a red not in the brand palette.
- Payment logos are colour approximations of third-party brands; the mockup notes say to use the official marks.
- Logo header ratio (22/6.5) differs from the board lockup ratio (34/11). Pick one and lock it.
- Pretendard and Poppins/Montserrat come from CDN; offline rendering falls back to system fonts.
- Hero figure and banner figure are CSS silhouettes (placeholders), not photos.
- Several copy strings exist in Korean (2차 seller app, 판매자 labels, 결제 설명). This spec gives English copy with Korean source where it exists.
- Dark mode is only applied to the board, phones are always light.

Not checked: the MVP/2차/3차 `*_디자인가이드.md` guides (not requested); Chrome render (optional, skipped); whether embedded base64 product photos match `브랜드/상품사진/p1-p3.png` (index mapping unverified).
