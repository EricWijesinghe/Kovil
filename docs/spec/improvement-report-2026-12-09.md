# Kovil Improvement Report: Survey Response Reflection

Date: Dec 9, 2026
Source: company "improvement report" (Korean, 8 pages), English translation. Owner-supplied requirements.
Codes: 고-NN = customer, 판-NN = seller, 관-NN = admin, 공-NN = cross-role, 확-NN = phase 2/3.
Timing: MVP = launch scope; 출시 전 = before launch; 운영 = operations; 2차 / 3차 = phase 2 / phase 3; "-" = no change needed in current plan.

---

## Decisions adopted (owner, 2026-12-09)

The owner adopts ALL six "smallest mitigation" items in chapter 2. Each is binding for the MVP plan and the design files.

1. **관-08 Seller information (MVP, legal review before launch).**
   - Seller information is collapsed at the bottom of the product detail page: business name, representative, address, phone, email, mail-order sales registration number, business registration number.
   - Checkout shows the line: "Kovil is a mail-order sales intermediary (통신판매중개자)."
   - Legal review of the seller-information display and the intermediary line is required before launch.
2. **판-02 / 판-09 / 고-08 Size basis (MVP).**
   - Terms state the basis: measured size where the seller entered it; otherwise the size chart shown under the product images.
   - Products with entered measurements display a "Measured" badge.
3. **고-18 Help item "Seller isn't responding" (MVP).** Add a Help (고-13) item "Seller isn't responding." Chat behaviour is otherwise unchanged.
4. **판-01 / 판-07 Excel onboarding for the first 10 sellers (ops, MVP).** Kovil staff prepare the product Excel for the first 10 sellers directly. Product registration stays Excel-only at launch; inventory sync remains phase 2.
5. **관-01 / 고-14 First-purchase coupon limits (MVP).**
   - Example values: maximum discount 5,000 KRW; minimum order 30,000 KRW.
   - Duplicate-prevention switch on the benefit policy screen (chapter 3), off by default, turned on when abuse is seen.
6. **관-04 / 관-05 PG contract checklist (before launch).** Confirm three things in the payment-gateway contract: (a) overseas card 3DS applicability; (b) chargeback notice method and rebuttal deadline; (c) who bears chargeback loss. Tracked in `docs/ops/pg-contract-checklist.md`.

Related ops item: 관-06 strengthened onboarding review, tracked in `docs/ops/seller-onboarding-checklist.md`.

---

## Chapter 1. Summary

All 59 survey questions were answered. 22 answers matched the recommendation, 33 chose a different option, and 4 gave a new direction through memo answers. The memo items that needed investigation (address, bulk shipping, delivery memo, return collection) have their findings in chapter 3.

The answers point to four directions:

1. **No ads and no live.** Removed from phase 2 and phase 3. Phase 3 keeps only friend referral (share) rewards.
2. **Lighter seller burden.** Measured-size entry is optional; the sold-out rate threshold is 10%; products are registered by bulk Excel; inventory sync is in phase 2.
3. **Light start to operations.** Fraud and chargebacks are left to the payment provider and handled as they come; inspection is done by people; no automatic replies.
4. **Coupons and points are capped, and the rules can be changed from the admin screen.**

Proceeding this way, the 6 places in chapter 2 need one more decision each. In particular, the seller information display (관-08) may not meet the law amended effective July 21, 2026, so it must be settled before launch. Existing planning documents and design files were not changed; the items to fix are listed only in chapter 6.

---

## Chapter 2. Six places to re-check

The decided direction stays as is. The table lists the remaining risk and the smallest mitigation for each.

| No. | Decided | Remaining risk | Smallest mitigation |
|---|---|---|---|
| 관-08 | Seller information only on the seller's home page | The E-Commerce Act Article 20 requires intermediaries to give consumers the seller's identity information (business name, representative, address, phone, email, mail-order sales registration number, business registration number) before the contract. Under the amendment effective 2026-07-21, providing a way to view it is not enough; the information itself must be provided. A seller home page alone may fall short. | Add a collapsed seller-information section at the bottom of the product detail page. Add the line "Kovil is a mail-order sales intermediary (통신판매중개자)" on the checkout screen. Legal review before launch. |
| 판-02, 판-09, 고-08 | Measured size is entered by the seller; the size guide is only a conversion chart | Products without entered measurements have no clear basis. FREE-size products also get no guidance, even from the conversion chart. | Terms state that the size chart under the product images is the basis for products without entered measurements. Products with measurements get a "Measured" badge. |
| 고-18 | After purchase confirmation, the only contact is chat with the seller | Under E-Commerce Act Article 17(3), the consumer can cancel within 3 months from receipt, or within 30 days from when the information was provided if that is later. If the seller does not reply, the customer has nowhere to go. | Keep chat as is. Add a Help (고-13) item: "Seller isn't responding." |
| 판-01, 판-07 | Product registration by Excel only; inventory linkage in phase 2 | Product count at launch is the biggest risk. Sellers may not want to fill in Excel. | Works as is. For the first 10 sellers, Kovil staff fill in the Excel directly (ops). |
| 관-01, 고-14 | First-purchase coupon: only maximum discount and minimum order amount | Repeated use across multiple accounts is not prevented. Instead, a cap limits the amount lost at once. | Example values: maximum discount 5,000 KRW, minimum order 30,000 KRW. Duplicate-prevention switch on the benefit policy screen (chapter 3), turned on when abuse is seen. |
| 관-04, 관-05 | Fraud detection left to the payment provider; chargebacks handled as they come | The share of overseas cards is large, so chargeback losses may remain with Kovil. | Works as is. Check three things in the payment-gateway contract: overseas card 3DS applicability; chargeback notice method and rebuttal deadline; loss bearer. |

---

## Chapter 3. Investigation requested in the memo

### Preventing address errors (고-05)

- The Ministry of the Interior and Safety's English address search API returns the Korean road-name address and postal code even when searched in English. It is free, with one API key per system.
- The customer selects a building name or road name from the list found by English search. The customer types only the unit (dong/ho) number directly.
- Stored in Korean road-name form, so the seller's order list and waybills always show Korean.
- If English letters are entered in the detailed address field, a warning "Please enter numbers only" is shown before ordering.

### Bulk shipping (고-05 memo)

- Sellers usually export orders to Excel and load them into a courier program, or print waybills through a linked service such as Goflo. Goflo supports CJ Logistics, Korea Post, Hanjin, Lotte, Logen and Ilyang Logistics, and attaches waybill numbers automatically without Excel.
- Problems in bulk printing are mostly address-format problems, so solving address search solves this too.
- MVP: match Kovil's order Excel to the courier upload format. Columns: recipient name, phone, postal code, Korean address, detailed address, delivery message.
- Phase 2: link with a Goflo-type service so waybill printing finishes inside the seller center.

### Delivery memo (고-06 memo)

- Courier drivers do not use the Kovil app, so the memo must be printed on the waybill.
- The customer's English memo chips (front door, quiet ring, message in place of a phone call) and the shared entrance access code are converted to Korean and entered in the "delivery message" column of the order Excel. The seller uploads the Excel to the courier, and the text is printed as is.

### Easier return collection (고-17 memo)

- MVP: add a "Copy return collection information" button on the seller center return screen. It copies the original waybill number, Korean address, contact, and return memo together, to paste into the courier system the seller uses.
- Phase 2: with a courier integration attached, approving a return registers the collection automatically. Example: a Kodomo Takbae (Yamato) integration, where approving a return issues the collection request and the return waybill together. The seller must have a contract with that courier; the order must have been shipped with that courier.

### Three currencies for price (고-16 memo)

- Show KRW, the customer's chosen currency, and USD. Product cards are narrow, so they show two lines: KRW and the customer's currency. The detail page shows all three.
- If the customer's chosen currency is USD, only two lines are shown.

### Admin screen to change coupon and point rules (관-02 memo)

- One "Benefit policy" screen in the admin console. Admins change the numbers without development work.
  - First-purchase coupon: discount rate, maximum discount, minimum order amount, duplicate-prevention on/off.
  - Review and OOTD points: ratio to the payment amount, maximum points, amount for text-only reviews.
  - Change date and the person who changed it, plus one line showing this month's coupon and point cost against fee income.

---

## Chapter 4. Decision summary

Survey decisions are carried over as given. For each, the report records what it creates or changes. Items marked "-" need no change in the current plan.

### Customer (21 items)

| No. | As decided | Reflected as | Timing |
|---|---|---|---|
| 고-01 | Guidance only at the payment stage | Judged that ads targeting Korea bring few overseas users. Payment-stage guidance text only | MVP |
| 고-02 | Kakao login added, below Google | Login order: Google, Kakao, Apple, Email | MVP |
| 고-03 | Stored in English; other languages translated on first view | Unify plan sections 2.6 and 2.11 under this rule | Before launch |
| 고-04 | Overseas phone numbers allowed, with warning; marked per recipient | Country code selector in the contact field, warning text, recipient name field | MVP |
| 고-05 | Unit/ho number field; waybill in Korean | English address search and unit/ho number field (chapter 3) | MVP |
| 고-06 | Korean delivery memo chips and shared entrance code | Copied into the "delivery message" column of the order Excel so it prints on the waybill (chapter 3) | MVP |
| 고-07 | Bank app guidance before payment; add failure reason | One guidance line above the payment button; failure reason "Did not receive verification code" | MVP |
| 고-08 | Size conversion chart only | Conversion chart kept. Products with measurements also show measurements (2 places in chapter 2) | MVP |
| 고-09 | Option surcharge display as is | - | - |
| 고-10 | Seller follows title rules | Product registration screen shows title rules and examples; checked at review | MVP |
| 고-11 | Natural display after launch | No trial reviewers. Products with 0 reviews show measurement and model information prominently | MVP |
| 고-12 | As is | Keep the 24 business-hour window for seller replies | - |
| 고-13 | Help + Chat with Kovil + customer center contact | My > Help screen, linked to the admin CS list | Before launch |
| 고-14 | Coupon maximum discount only | No limit on quantity. Maximum discount amount same as 관-01 | MVP |
| 고-15 | Guidance text only | Cosmetics product detail and payment screens: "Items cannot be returned once opened" | MVP |
| 고-16 | Won, customer-selected currency, and dollars | Card shows two lines; detail page shows three (chapter 3) | MVP |
| 고-17 | Seller receives return collection info, translated notice; return shipping cost deducted from refund | Copy-collection-info button; automatic collection in phase 2 (chapter 3) | MVP |
| 고-18 | Chat with seller only | Help shows "Seller isn't responding" (chapter 2) | MVP |
| 고-19 | Return by payment ratio; coupon not returned | Calculation method line on the refund and return screens | MVP |
| 고-20 | KakaoTalk (English), or email with app install guide if none | KakaoTalk English message template | MVP |
| 고-21 | As is | Automatic purchase confirmation kept at 7 days | - |

### Seller (13 items)

| No. | As decided | Reflected as | Timing |
|---|---|---|---|
| 판-01 | Excel bulk registration only | Excel template and upload screen. First 10 sellers are onboarded by Kovil staff (operations) | Before launch |
| 판-02 | Measured size optional | Required fields: price, options, main photo | MVP |
| 판-03 | Sold-out rate threshold 10% | Sold-out warning threshold changed from 5% to 10% | MVP |
| 판-04 | As is | Same wholesale photos may still be shown on products of the same kind | - |
| 판-05 | Same buyer and same delivery address allowed under the same waybill | Waybill duplicate-check rule changed | MVP |
| 판-06 | Status and waybill per product | Order data designed per product (during development) | Before launch |
| 판-07 | Wait until phase 2 solution integration | MVP stock is handled by hand on the product screen | Phase 2 |
| 판-08 | Keep current rules | After delivery complete + 7-day confirmation + weekly settlement | - |
| 판-09 | Seller-entered size as the basis | Stated in terms. Size chart basis added when no size is entered (chapter 2) | MVP |
| 판-10 | Fees on terms only | Per-payment-method fees on seller terms | MVP |
| 판-11 | Seller's fault: deducted from settlement; if unclear, Kovil bears it (per-case cap) | Responsibility-based burden table in seller terms | MVP |
| 판-12 | Minimum remaining period + responsible seller | Two cosmetics registration items added | MVP |
| 판-13 | List of supported couriers; others confirmed by admin | Courier list in seller guide; admin manual confirmation list | MVP |

### Admin (11 items)

| No. | As decided | Reflected as | Timing |
|---|---|---|---|
| 관-01 | Maximum discount and minimum order amount only | Set on the benefit policy screen (chapters 2 and 3) | Before launch |
| 관-02 | 5% of payment; 1,000P maximum; text-only reviews under 10,000 won; rules changeable | Points table change in plan 2.14; benefit policy screen (chapter 3) | Before launch |
| 관-03 | More inspection staff | Inspection screen as is; staffing added to operations plan | Operations |
| 관-04 | Fraud detection left to payment provider | Checked in PG contract (chapter 2) | Before launch |
| 관-05 | Handle chargebacks as they come | Checked in PG contract (chapter 2) | Before launch |
| 관-06 | Strengthen only onboarding review | Onboarding review checklist strengthened (`docs/ops/seller-onboarding-checklist.md`) | MVP |
| 관-07 | Translate everything on registration | Translation cost figure for this month shown on the admin home | MVP |
| 관-08 | Seller information shown only on seller's home | Changed per chapter 2 (adopted) | Before launch |
| 관-09 | As is | Keep the rule for claim handling | - |
| 관-10 | Report → up to 30 days temporary hide → objection → admin decision | Review report flow and admin screen | MVP |
| 관-11 | Virtual account in phase 2 | Plan 1.3 wording change | Before launch |

### Cross-role conflicts (5 items)

| No. | As decided | Reflected as | Timing |
|---|---|---|---|
| 공-01 | Separate star rating from fit rating | Fit rating (small / fits / large) on the review screen | MVP |
| 공-02 | Do not charge shipping again; seller bears it when partially sold out | Partial sold-out shipping rule in seller terms | MVP |
| 공-03 | No automatic replies | No automatic replies (see 고-12) | - |
| 공-04 | Points returned when a report arrives | Report reason "photo of someone else," points return function | MVP |
| 공-05 | Do not worry about it | No price comparison policy | - |

### Phase 2 and 3 features (9 items)

| No. | As decided | Reflected as | Timing |
|---|---|---|---|
| 확-01 | Commission not shown to or charged to the customer | Delete plan C2-03; remove commission from phase 2 payment screen | Phase 2 |
| 확-02 | Size information auto-linked with solution; actual measurement Excel; "in progress" display | Included in solution integration scope | Phase 2 |
| 확-03 | Estimate number of visitors needed to set the period; fixed at phase 2 | Recalculate at start of phase 2 | Phase 2 |
| 확-04 | Seller coupon and Kovil coupon cannot be used together | Coupon application rule | Phase 2 |
| 확-05 | Remove same-address condition | Friend-referral reward conditions limited to device and payment method | Phase 3 |
| 확-06 | As is | Not applicable: no ads | - |
| 확-07 | Remove buy button in replay | Not applicable: no live | - |
| 확-08 | Live not in phase 2 or 3 | Phase 3: remove all live | Phase 3 |
| 확-09 | No ads considered | Phase 3: remove all ads | Phase 3 |

---

## Chapter 5. What changed in scope

- **Ads and live removed from phase 2 and phase 3 plans.** Feed and search ads, seller ad purchases, admin ad management, live tab, seller live-sending app, and live fees are all removed. The 3rd-phase design guide's ad display (1.2), and the live and ad menus in the seller center, are removed too.
- **Phase 3 is the friend-referral (share reward) stage.** Phase 3's planned new revenue sources (ad-click income and live fees) are removed, so revenue becomes one source: sales commission. Other revenue sources can be reconsidered when preparing phase 3.
- **What stays in phase 2:** simple payment, PayPal, virtual account (fees not shown to customers), solution integration (including automatic size-information linking), inventory linkage, automatic return approval, and learning-based recommendation (experiment baseline set at phase 2 start).

---

## Chapter 6. Items to change and next steps

Existing planning documents and design files were not changed. If the rule set above is followed, the items below need updating.

### Plan v2 changes

- 1.3: virtual account moved to phase 2 (관-11).
- 2.6 and 2.11: unify language policy (고-03).
- 2.14 points table: 5% of payment; 1,000P maximum; under 10,000 won gets text-only review points (관-02).
- A-11 and C-13: first-purchase coupon uses maximum discount and minimum order amount (관-01).
- Seller policy: sold-out rate 10%; select measured size or not; size chart basis when none entered (판-02, 판-03, 판-09).
- Admin: add benefit policy screen (관-02).
- Plan chapter 3 (phase 2 model): delete C2-03; seller coupon and Kovil coupon cannot be used together (확-01, 확-04).
- Plan chapter 4 (phase 3): remove ads and live; friend-referral condition (확-05 to 확-09).

### MVP design changes

- Login order: Google, Kakao, Apple, Email.
- Delivery address input: English address search plus unit/ho number field, country-code contact, recipient, delivery memo chips.
- Payment: bank app guidance, failure reason, three price lines.
- Product detail: cosmetics unopened-return notice; seller information (per 관-08 decision).
- My > Help, review fit rating separated.
- Seller center: Excel registration, product-unit status and merged waybill, return collection copy button, cosmetics registration items.
- Admin: benefit policy screen, review report flow.

### Phase 2 and 3 design changes

- Phase 2 payment screen: remove the commission display.
- Phase 3 design: remove ad and live screens.

### Next step

Once the 6 places in chapter 2 are settled, plan v3 reflecting this report and a new design version can be made, leaving existing files as they are.

---

Decisions adopted, plus the adopted items above, are recorded in `docs/00-decisions.md` (ADR-088 to ADR-090).
