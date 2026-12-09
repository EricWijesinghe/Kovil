# KOVIL service plan v2 (English translation)

English translation of the company service plan v2. Source: company planning document. Maintained in docs/spec; decisions in docs/00-decisions.md (ADR-055 to ADR-086).

---

<!-- pages 1-16 -->

> **Superseded by improvement report 2026-12-09** (`docs/spec/improvement-report-2026-12-09.md`). Read that file first for: 1.3 (virtual account moved to phase 2), 2.6 and 2.11 (language policy: stored in English, translated on first view), 2.14 (points: 5% of payment, 1,000P maximum, under 10,000 won text-only review), and A-11 / C-13 (first-purchase coupon: maximum discount and minimum order amount).

# Kovil (코빌) Service Plan v2 — Pages 1–16

## Overview and Table of Contents (p.1)

**Kovil (코빌) Service Plan v2**
Dec 8, 2026 · 박주영

Kovil is a consignment-style (입점형) shopping platform that lets foreigners living in Korea choose Korean clothing and cosmetics from Korean online shops in their own language, pay with the payment methods that suit them, and communicate with sellers through translated chat.

This document covers the business plan and the step-by-step service planning. The design documents will be written separately, step by step, after this plan is finalized.

**Table of contents**

1. Business plan
2. MVP model
3. Second-stage model
4. Third-stage model
5. Step-by-step execution plan

Each model tab is read in the same order: scope and revenue logic, flow (text and mind map), user stories, functions and screens by role, detailed design, and risks and responses.

**Planning principle: judge by revenue impact**

Every feature and screen is included or excluded based on whether it overall increases transaction volume (거래액) and net revenue (순매출). Revenue is decomposed by the formula below, and each tab's scope table records which term each decision moves.

$$
\text{Net revenue} = \text{Visitors} \times \text{Purchase conversion rate} \times \text{Average order value} \times \text{Repurchase count} \times \text{Commission rate} - \text{Refunds and operating costs}
$$

Payment processing fees are charged separately by PG rate for each payment method paid by the consumer, so they are not included in Kovil's cost term.

| Decision criterion | Meaning | Example |
|---|---|---|
| Remove barriers to conversion first | If foreigners drop off at payment, sign-up, or communication, no other feature matters. | Overseas card, Korean card, and bank transfer payments, translated chat, size conversion, and guest browsing are MVP. |

---

## Operating structure and device by user type (p.2)

This document covers only the planning (what and why). Design planning, such as screen layout and components, will be produced separately after this plan is finalized, as design documents for MVP, second stage, and third stage.

**App structure and devices by permission**

Kovil is divided into three products. Consumers use a native app and a PWA mobile web with the same functions. Sellers and administrators work on PC web. Seller and administrator screens are responsive, so urgent tasks (chat replies, claim review) can be handled from a mobile browser.

| Decision criterion | Meaning | Example |
|---|---|---|
| Sellers must stay, or products do not stay | If seller workload grows, onboarding and inventory shrink and revenue falls. | The seller's first screen is "today's tasks"; product approval is automatic; image translation is automatic. |
| Trust drives repurchase | Shipping, out-of-stock, and refund handling must be clean for a second order. | Tracking number required; immediate full refund for out-of-stock; overseas card refund notice; seller penalties. |
| Community drives visits | Post-purchase reviews and outfit sharing become the reason for the next visit. | Reviews, OOTD, and comment points are MVP. |
| If costs grow faster than revenue, it is postponed | Operating staff, advertising, and live streaming come after transaction volume builds up. | Seller app in second stage; advertising and live streaming in third stage. |
| Payments that require manual confirmation are added together with automation | Manual deposit confirmation causes delays and errors. | Virtual account (가상계좌) comes in second stage with automatic PG deposit confirmation. |

| Product user (permission) | Device | MVP | What they mainly do | After second stage |
|---|---|---|---|---|
| Kovil consumer app | Consumer (member, non-member) | iOS and Android app | Browse, purchase (members only), translated chat, claims, community, points | Second stage: easy pay, virtual account; third stage: live and share rewards |
| Kovil consumer PWA | Consumer (member, non-member) | Phone or PC browser, home screen install | Same functions as the app. Non-members can only view products and community. | Same as app |
| Seller center | Owner (highest permission) | PC web | Consignment information, settlement account, staff permissions, sales report | Same |
| Seller center | Product manager | PC web | Product registration (immediately visible), translation check, size and color settings, inventory | Second stage: integrated management solution integration |

The seller app is built in the second stage. In MVP, most seller tasks (product registration, bulk tracking number entry) are done on PC; the moments that require a phone are mostly chat replies, which are handled through responsive web and Kakao Alimtalk (알림톡).

**Stage overview**

MVP is the stage that proves "foreigners can shop without friction and sellers can sell without burden." The second stage expands payment methods and repurchase; the third stage broadens revenue sources through advertising and live streaming.

| Product user (permission) | Device | MVP | What they mainly do | After second stage |
|---|---|---|---|---|
| Seller center | Order and CS manager | PC web + phone browser + Alimtalk | Order confirmation, tracking entry, translated chat, claims, out-of-stock processing | Second stage: seller mobile app |
| Admin console | General management | PC web | Seller onboarding, sales commission rate, payment fee, coupons, point policy | Third stage: advertising and live streaming policy |
| Admin console | Product inspection manager | PC web | Review of products registered today, immediate deletion | Same |
| Admin console | CS manager | PC web + phone browser | Participation in claim chat, contacting sellers, tracking monitoring | Same |
| Admin console | Finance manager | PC web only, two-step authentication (2단계 인증) | Refunds, settlement (corrections for overpayments and refund account errors) | Second stage: virtual account operations |

| Category | MVP | Second stage | Third stage |
|---|---|---|---|
| Step | Steps 0–3 | Steps 4–7 | Steps 8–9 |
| Goal | First purchase conversion and seller acquisition | Supply expansion and repurchase | Revenue diversification |
| Consumer | Guest browsing, sign-up and style survey, recommendation home, English view, size and color conversion, overseas card, Korean card, and bank transfer payments, translated chat, claim questionnaire, community, review, OOTD, and comment points, PWA | Easy pay, virtual account (automatic deposit confirmation), seller coupons, learning-based recommendations, additional display languages | Share rewards, live shopping, advertising product exposure |

---

## Revision summary and request mapping (p.4)

All 31 items in the first request, 15 items in the second request, and 3 items in the third request have been reflected. The design documents (first request, items 16 and 17) will proceed after this business plan is finalized.

**Third request (3 items)**

| Category | MVP | Second stage | Third stage |
|---|---|---|---|
| Seller | PC seller center, automatic product approval, automatic translation and image translation, "today's tasks" first screen, mandatory tracking number, period discount | Seller coupons, integrated management solution (channel registration for supplier acquisition), seller mobile app | CPC advertising, live broadcasting |
| Admin | Delete products registered today, category-specific sales commission rates, payment fee management, admin coupons, point policy, tracking monitoring, claim chat participation | Virtual account operations, seller coupon review, recommendation model experiments, solution integration status | Advertising operations, reward abuse monitoring, live approval and monitoring |
| Revenue lever | Conversion rate | Repurchase count, average order value | Advertising revenue, new user inflow |

**Request mapping, group 2** (source labels on the page are ambiguous; numbering as printed)

| No. | Request | Where reflected |
|---|---|---|
| 1 | Grade system (등급 제도) removed | Removed from second and third stages and from the overview |
| 2 | Purpose of integrated management solution integration is supplier acquisition | 3.1, 3.2, 3.3 (S2-01, S2-02), 3.5.4 |
| 3 | Step-by-step execution plan instead of time periods (reflects Toss review and development deadlines) | Chapter 5 |

**Request mapping, group 1** (31-item list, numbering as printed)

| No. | Request | Where reflected |
|---|---|---|
| 1 | Plan decisions made without deliberation; review and suggestion sections replaced with a "risks and responses" decision table | All tabs; 1.6, 2.16, 3.6, 4.6 |
| 2 | Customer acquisition strategy removed | Chapter 1 |
| 3 | MVP includes only what is needed | 2.1 |
| 4 | Entire life flow covered by user stories | 2.3–2.5 (133 stories), 3.3 (68 stories), 4.3 (44 stories) |
| 5 | Payment fee charged separately, overseas card charged separately, admin edit page | 1.5, 2.8, 2.9, 3.5.1–3.5.2 |
| 6 | Virtual account goes to second stage with automation | 3.1, 3.5.1 |
| 7 | Guest browsing; purchase members only | 2.2, 2.3, 2.6 |
| 8 | Delete products registered today on the page | 2.5, 2.8 |
| 9 | MVP points (reviews, OOTD, comments) | 2.14 |
| 10 | Size conversion; return risk accepted | 2.16 |
| 11 | Cold-start response | 2.12, 2.16 |
| 12 | Delivery tracking API | 2.13, 2.16 |
| 13 | Dispute response for timing of commission changes | 1.5, 2.9 |
| 14 | PWA mobile web | 2.15 |
| 15 | Overseas card refund explanation | 2.9 |

| No. | Request | Where reflected |
|---|---|---|
| 1 | User-specific stories and flows | 2.2–2.5, 3.2–3.3, 4.2–4.3 |
| 2 | Text and mind map | 2.2, 2.4, 2.5, 3.2, 4.2 |
| 3 | MVP community required | 2.14 |
| 4 | Payment methods | 2.9 (virtual account in 3.5.1) |
| 5 | Seller–buyer translated chat | 2.10 |
| 6 | AI translation of text in images; translation and caching at registration | 2.11 |
| 7 | Matching algorithm without advertising; filter bubble mitigation | 2.12, 3.5.5, 4.5.4 |
| 8 | MVP coupons admin only | 2.8 |

---

## Source note, reasons for competitor exits, and remaining request mapping (p.6)

Outside the market research sections (1.2, 1.3) of the business plan, names of other companies' services are not used. Payment method names (such as KakaoPay) are kept as written because they are integration targets.

| No. | Request | Where reflected |
|---|---|---|
| 9 | Members-only purchase; virtual account automation | 2.2, 2.9, 3.5.1 |
| 10 | Reasons for exits and market research on foreign-user platforms | 1.2, 1.3 |
| 11 | Claim chat starts with order item and questionnaire | 2.10 |
| 12 | Tracking number required for transition to "shipping"; admin monitoring | 2.13 |
| 13 | Translated chat without CS staff | 2.10 |
| 14 | Non-essential features go to second-stage chapter 3 | Chapter 3 |
| 15 | Category-based rates set by admin | 1.5, 2.8 |
| 16 | Design documents separated by stage | After plan finalization |
| 17 | Order: plan first, design later | Process |
| 18 | Automatic conversion of Korean sizes and colors | 2.11 |
| 19 | English view instead of original text | 2.6, 2.11 |
| 20 | Integrated management solution integration in second stage | 3.5.4 |
| 21 | Automatic product name translation, editable | 2.7, 2.11 |
| 22 | Automatic approval plus daily inspection page | 2.8 |
| 23 | Coupons: MVP admin, second stage seller | 2.8, 3.5.3 |
| 24 | Discount rate and period caps made flexible | 2.8, 3.5.3 |
| 25 | Share-link purchase points in third stage | 4.5.2 |
| 26 | Initial commission 3%, immediate editing | 1.5, 2.8 |
| 27 | Seller's first screen is not a sales graph | 2.7 |
| 28 | Revenue-based logic for every decision; planning principle and scope table in each tab | Planning principle; each tab's scope table |
| 29 | Claims 100% through translated chat | 2.10 |
| 30 | Admin holds seller contact information | 2.8 |
| 31 | Out-of-stock refund policy | 2.13 |

---

## 1. Business Plan

### 1.1 Problem and opportunity

Approximately 2.15 million foreigners (as of 2025) stay in Korea long-term. Even though they want to shop at Korean fashion and beauty online stores, they are blocked by language, payment, sizing, and communication. Kovil aims to become "the first shopping app for foreigners living in Korea" by removing these four barriers in one app.

*Source: payment method survey; case study of platforms for foreigners (including the Bank of Korea overseas card acceptance rate).*

### 1.2 Market research: why existing fashion platforms exited overseas and foreigner services

Large domestic fashion platforms also tried foreigner-focused services and withdrew. The causes were that the services were "just translation layered on top" and cost cuts during a loss-making period. Kovil avoids this by redesigning the entire purchase process and starting with a narrow customer segment.

| Barrier | Problem today | Kovil's solution |
|---|---|---|
| Payment | Before the foreign registration card (외국인등록증) is issued, which takes 1–2 months, the user has no domestic card or bank account, so an overseas card is the only option. However, only 3–4% of domestic online merchants accept overseas cards. | MVP accepts overseas cards (charged in KRW) as well as Korean cards and bank transfers. Virtual account (무통장) is added in the second stage. |
| Language | Product names, text in detail images, and seller inquiries are all in Korean. | Automatic translation of product names and detail images; translated chat with sellers. |
| Size and color | Korean size and color names are unfamiliar, so exchanges and returns increase. | When sellers enter Korean-standard data, it is automatically converted to US, EU, UK, and JP sizes and local color names. |
| Exchange and refund | 67% of overseas buyers were found to be dissatisfied with refunds and exchanges. | Select an order item and fill in a questionnaire to start a translated claim chat; immediate refund for out-of-stock items. |

| Case | What was done | Result | Source |
|---|---|---|---|
| Zigzag Global (지그재그 글로벌) | Overseas sales from July 2022 for 16 months | Discontinued in November 2023 for "business direction restructuring" | Electronic Times (전자신문), Daily Ilyan (데일리안) |
| Zigzag English-language app | Provided English-language screens | Actual usage under 0.1%; ended December 10, 2025 | Daily Ilyan |

### 1.3 Market research: platforms for foreigners residing in Korea

Shopping services targeting foreigners in Korea have grown in 2025–2026, but no fashion and beauty consignment open marketplace yet offers payment, translation, and CS together. Common traits of successful cases are that they solve payment first, start with a narrow customer group, and borrow traffic from places where foreigners already gather.

| Case | What was done | Result | Source |
|---|---|---|---|
| KakaoStyle (카카오스타일, operator of Zigzag) | — | Operating loss of approximately 52.0 billion KRW in 2022; returned to operating profit of 5.8 billion KRW in 2025 after overseas withdrawal | Exit research document |
| Ably (에이블리) Amood | One-stop service localizing the entire pre-purchase process in Japan | Transaction volume up 381%; withdrawn | Exit research document |

| Case | Target and method | Relevance to Kovil |
|---|---|---|
| Hanpass Shopping (한패스 쇼핑하기, 2026.1) | Remittance app users; foreigners in about 20 languages; approximately 130 consultation staff; food-centered | Builds shopping on top of an existing foreign traffic base. However, consultation staff cost is high. |
| Ijumarket (이주마켓, 2026.11) | Peer-to-peer resale among migrants; five-language community drives transactions | — |
| Coupang English view (쿠팡 영어 화면, 2025.5) | English UI for about 2.65 million foreign residents | Large platforms started by changing only the language. Fashion curation and sizing are weak. |
| Bridge-On B-Store (브릿지온 B-스토어) | Students; PayPal, Alipay, and WeChat Pay | Payment methods are the entry barrier. |
| Baopals (중국) | Foreigners in China buy Taobao products in English; transaction volume approximately 53 million USD | The case most similar in structure to Kovil. The market was established with only translation, payment, and CS agency services. |

| Common pattern | Application to Kovil |
|---|---|
| Solve payment and sign-up first | Start MVP narrowly with three methods: overseas card, Korean card, and virtual account |
| Start narrowly | Fashion and beauty, English first, metropolitan area, ages 20–30 |
| Borrow traffic | Partnerships with foreigner communities and lifestyle apps |
| Native-language CS and easy returns | 100% translated chat and claim questionnaire instead of agents |

**Customer segments**

| Segment | Traits | Biggest inconvenience | What Kovil provides | Priority |
|---|---|---|---|---|
| Students and language trainees | Age 20s; high interest in fashion and beauty; initially only have overseas cards after arrival | Payment and language | Overseas card payment, English view, community | 1 |
| Office workers (professionals, English teachers, etc.) | Age 25–39; high purchasing power; hold Korean cards | Language, size, exchange | Size conversion, translated claim chat | 1 |
| Marriage migrants (결혼이민자) | Long-term residents; family-unit purchases | Language, seller inquiries | Native-language translated chat, virtual account (second stage) | 1 |
| Foreign workers | Many live outside the metropolitan area; prefer low prices; often no cards | Payment (no card), language | Virtual account (second stage), native language | 2 |
| Domestic sellers (domestic fashion and beauty shops) | Sell to domestic customers; cannot handle foreign-language support | Translation and inquiry burden | Automatic translation, translated chat, low commission | Required |

The in-app language is English. Translated chat, community, and product translation are provided in the language chosen by the user. In the second stage, languages will be added once their share of sign-ups exceeds 10%.

### 1.5 Revenue model

Kovil's MVP revenue is a single sales commission, and the initial rate is 3%. The company will attract sellers quickly with a low rate and let admins change category rates immediately in the admin console, aligning profitability as transactions build up.

**Fee structure.** Sellers pay a sales commission (판매수수료) and a payment fee (결제수수료) separately. The sales commission is set by category, and initially all categories are 3%. The payment fee is charged at the same PG contract rate for each payment method (overseas card, domestic card, bank transfer), and overseas cards are also charged separately. Therefore, whichever payment method is used for a sale, Kovil keeps the sales commission per order.

**Rate change rules.** Both rates store the value at the time of order in the order, and settlement is calculated using that value. Decreases take effect immediately; increases take effect after notifying sellers 30 days before the effective date.

### 1.6 Business risks and responses

| Stage | Revenue source | Notes |
|---|---|---|
| MVP | Sales commission (initially 3%, adjusted by category) | Acquiring sellers is the priority |
| Second stage | Commission + integrated management solution integration | Increase in transaction volume from seller inflow; review of commission rate adjustment |
| Third stage | Commission + advertising (product exposure) + live streaming commission | Compliance with advertising disclosure obligations; initial rate changes |

| Fee basis | Initial setting | Management location |
|---|---|---|
| Sales commission | 3% in all categories | Admin console, fee page |
| Payment fee | Same as PG contract rate per payment method | Admin console, fee page |

| Risk | Impact | Response |
|---|---|---|
| Overseas card processing fee | Reduces per-order revenue | Payment fee charged separately (1.5) |
| Overseas card authorization failure (3DS, fraud detection) | Drop-off at payment stage | Explain the reason for failure and guide to other payment methods |

*The detailed legal provisions are in the terms and policy research document; this is not legal advice.*

| Risk | Impact | Response |
|---|---|---|
| Chat CS without agents | Violation of statutory refund deadlines | Seller response deadline, admin intervention, automatic refund 3 business days after return arrival |
| Translation errors causing disputes | Refunds and reputation loss | Store original and translated text together; original text is the reference |
| Inappropriate exposure of auto-approved products | Loss of trust; violation of cosmetics labeling obligations | Automatic inspection at registration; same-day deletion on the admin "products registered today" page |
| Seller churn | Fewer products | Operate in Korean only; low sales commission; integrated management solution integration in the second stage |
| Cross-border transfer of personal information (translation and cloud) | Violation of the Personal Information Protection Act | Disclose cross-border transfer in the privacy policy; prohibit unnecessary collection |
| Points granted for reviews | Violation of labeling obligations for advertising | Display "points-for-review" label |

---

## 2. MVP Model

### 2.1 MVP scope

The MVP covers the entire flow in which a foreigner browses as a guest, signs up and pays with their own card, resolves issues with sellers through translated chat, and posts outfits in the community to earn points.

| Function | Content | Revenue logic |
|---|---|---|
| Guest browsing | Home, categories, product details, and community viewable without login. Purchase, wishlist, chat, and posting are members only. | Reduces first-visit drop-off; signs up the user at the moment purchase intent arises. |
| Sign-up and style survey | Social or email sign-up; first purchase coupon on survey completion | Improves both first purchase conversion and recommendation accuracy. |
| Consumer app + mobile web (PWA) | PWA with the same functions as the native app. Share links open in the PWA. | Converts link inflow into revenue by allowing viewing and buying without installing an app. |
| Two payment methods | Overseas card (charged in KRW), Korean card and bank transfer | Accepts both early-stage foreigners and long-term residents. |
| Payment fee | Sales commission (by category, initially 3%) and payment fee (actual cost per payment method) settled separately | Overseas card orders also do not run a per-order loss. |
| Automatic product translation | Product name, description, and text in detail images translated and stored at registration; view in English | Purchase decisions depend on reading details; a prerequisite for conversion. |
| Automatic size and color conversion | Korean size and standard color → US, EU, UK, JP sizes and local color names | Reduces drop-off from size uncertainty. |
| Recommendation home | Preference, seasonal, new, and popularity scores + exploration slot; shows preferred products on the first screen without advertising | Creates clicks by showing preferred products without advertising. |
| Translated chat and claim questionnaire | Two-way buyer–seller translation; claims start with order item selection and a questionnaire | Handles inquiries and claims without agent labor costs. |
| Community and points | OOTD, questions, reviews; points granted for buyer outfit sharing, reviews, and comments | Generates revisits and content; points return as the next purchase. |
| Admin coupons | Coupons issued by admin only | Controls coupon cost by focusing on first purchase conversion. |
| Seller period discounts | Period-based price discounts on products | Sellers deplete their own inventory directly. |

### 2.2 Consumer life flow

The consumer arrives through a link or the app store, browses as a guest, signs up when they want to buy, and enters a cycle of purchase, delivery, and review leading to repurchase with points.

1. **First visit:** Share links open in the mobile web (PWA); search and ads lead to the app store. The screen opens in the device language and can be changed at any time.
2. **Guest browsing:** View the recommendation home (based on popularity, season, and recency), categories, product details, and community.
3. **Sign-up:** Pressing purchase, wishlist, chat, posting, or comment opens the login screen. After social or email sign-up, the user returns to the screen where they were.
4. **Style survey:** Select style, category, size, and budget. Completing it grants a first purchase coupon; skipping it allows doing it later in My Page.
5. **Exploration and comparison:** Find and save products through the personalized home, search, and community tags.
6. **Product review:** View the translated details, size in the user's country standard, color names, and measurements, and ask the seller via translated chat.
7. **Order and payment:** Cart → shipping address → coupon/points → pay by overseas card or Korean card or bank transfer.
8. **Delivery:** Receive notifications for payment complete → preparing for shipment → in transit (tracking lookup) → delivered.
9. **Purchase confirmation:** Confirm directly, or it is automatically confirmed 7 days after delivery.
10. **Review and community:** Post reviews and outfits (OOTD) and comment to earn points.
11. **Repurchase:** Buy again using points and coupons. Recommendations change according to behavior.
12. **Exceptions:** Immediate refund if out of stock; for problems, select an order item and start a claim chat; to close an account, withdraw from My Page.

| Function | Content | Revenue logic |
|---|---|---|
| Tracking number required; delivery lookup verification | Cannot move to "in transit" without a tracking number; verified via delivery lookup API | Reduces fake tracking numbers and delivery inquiries, protecting trust. |
| Immediate refund for out-of-stock | Seller marks out-of-stock → full refund immediately; coupons and points restored | Buyers still repurchase after an out-of-stock experience. |
| Same-day product management | Auto-approval; admin views products registered today and deletes immediately | No waiting for registration, so product count grows quickly; problem products are cleared the same day. |
| Seller center (PC + responsive web) | "Today's tasks" first screen; sales and settlement in a separate menu | Reduces processing delays that lead to cancellations and bad reviews. |

*The left side is before purchase; the right side is after purchase.*

### 2.3 Consumer user stories

Consumer stories are organized in the order of the app life cycle into 11 parts and 74 stories. The "app behavior" in each story is the completion criterion for development and design.

**A. First visit and guest**

Consumer MVP mind map · 7 areas

| ID | Situation | What they want | App behavior |
|---|---|---|---|
| C-01 | Taps a product link sent by a friend | Wants to see the product without installing the app | Product details open in the mobile web (PWA), with an "open app" banner at the top |
| C-02 | Opens the app for the first time | Wants to view it in their own language | Language set automatically from device; unsupported languages default to English. Changeable in the top menu. |
| C-03 | Browsing without signing up | Wants to browse and decide | Home, categories, search, product details, and community viewable |
| C-04 | Guest taps purchase, wishlist, chat, posting, or comment | Wants to continue immediately | Login screen opens; after sign-up or login, returns to the screen and action they were on |

**B. Sign-up, login, and onboarding**

| ID | Situation | What they want | App behavior |
|---|---|---|---|
| C-05 | Guest adds items to cart | Wants the items to remain after signing up | Guest cart saved on device; merged into account cart on login |
| C-06 | Signing up | Wants to sign up quickly | Google, Apple, or email sign-up |
| C-07 | Agreeing to terms | Wants to know what they agree to | Required (terms of service, collection and use of personal information, age 14 or older) and optional (marketing consent) separated; full text in user's language translation + Korean original |
| C-08 | Under 14 years old | — | Notice that sign-up is not possible under age 14 |
| C-09 | Email sign-up | Wants confirmation that the email is theirs | Sign-up completed after confirming via verification email link |
| C-10 | Attempts to sign up with an email already registered via another method | Wants to find their existing account | Notice "This email is registered with Google" and a button for that login method |
| C-11 | Forgot password | Wants to get back in | Password reset link by email |
| C-12 | Immediately after sign-up | Wants to see products matching their taste | Style survey (style images, categories, usual size, budget). Can be skipped. |
| C-13 | Completes the survey | Wants the benefit | First purchase coupon granted automatically |
| C-14 | Skips the survey | Wants to do it later | Survey card at the top of My Page and home; same coupon on completion |
| C-15 | Notification permission request | Wants to receive only necessary notifications | Permission requested for order and delivery notifications immediately after the first order |

**C. Browsing**

**D. Product details**

| ID | Situation | What they want | App behavior |
|---|---|---|---|
| C-16 | Entering home | Wants to see preferred products first | Recommendation feed (preference, season, recency, popularity) |
| C-17 | Scrolling home | Wants to see new styles too | Every 5th feed slot is an exploration slot (new products and different styles outside their taste) |
| C-18 | Search | Wants to search in English | English and Korean search; English terms matched to Korean product names and tags; typo correction |
| C-19 | Too many search results | Wants to narrow down | Filters (category, my size, price, color, free shipping) |
| C-20 | No search results | Wants alternatives | Similar products and a "ask the community" button |
| C-21 | Product they like | Wants to view it later | Wishlist. Notification when a wishlisted product goes on sale. |
| C-22 | Category browsing | Wants to browse by type | Major and minor categories; sorting (recommended, new, popular, price) |
| C-23 | Entering product details | Wants to read in their language | Translation is the default. Turning off "view in English" shows the Korean original. |
| C-24 | Text in Korean inside detail images | Wants to read text inside images as well | Translated images are default; switch to original images available |
| C-25 | Selecting size | Wants to choose based on their country | Size in their standard (e.g., US) plus measurements (cm, inch). Conversions are marked "for reference only." |
| C-26 | Selecting color | Wants to know the color name | Color name in their language + color swatch |
| C-27 | Wants to check cosmetic ingredients | Wants to verify the ingredients | Translated full ingredient list + Korean original |

---

<!-- pages 17-32 -->

## Consumer Flows (continued)

### E. Inquiry Chat (문의 채팅) and F. Cart and Order Sheet (장바구니·주문서)

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-28 | Wants to see the item worn by others (다른 사람 착용 모습) | See the real fit | List of OOTD posts and reviews tagging this product |
| C-29 | Sold-out option (품절 옵션) | Wants to know if it can be bought | Sold-out options shown as non-selectable |
| C-30 | Wants to show a friend | Share | Share link (opens the PWA product detail page) |
| C-31 | Has a question before buying (구매 전 궁금함) | Wants to ask the seller in their own language | "Ask seller" → chat room with product card attached; message delivered to seller in Korean |
| C-32 | Seller reply | Read the reply in own language | Translation displayed; tap a speech bubble to see the original text |
| C-33 | Wants to explain with a photo (사진으로 설명) | Send a photo | Photo attachment |
| C-34 | Seller does not reply within 24 business hours (영업일 24시간 안에 답하지 않음) | Get an answer | Automatically forwarded to admin CS; buyer sees "Kovil is contacting the seller" (코빌이 판매자에게 연락 중) |
| C-35 | Multiple sellers' products (여러 판매자 상품) | Pay once for all | Grouped by seller, shipping fee shown per seller, single payment |
| C-36 | Entering a delivery address in English (배송지 입력) | Search for an address in English | English and Korean address search; saved in Korean address format |
| C-37 | Recipient name (받는 사람) | Receive under own name | English name input allowed; Korean mobile phone number required |
| C-38 | Coupon discount (쿠폰 할인) | Get the largest discount | Automatically selects the largest discount among usable coupons |

### G. Payment (결제)

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-39 | Wants to use accumulated points (포인트) | Use points | Usable from 1,000P, in units of 1P |
| C-40 | Wants to know the final amount just before paying (결제 직전 최종 금액) | See the final total | Shows product price, shipping fee, coupon, points, and final payment amount |
| C-41 | Has no Alien Registration Card (외국인등록증이 없음) | Pay with an overseas card | Visa, Mastercard, JCB, UnionPay; charged in KRW (원화 결제); 3DS authentication. Overseas card refund notice shown before payment (see 2.9) |
| C-42 | Has a Korean card or bank account (한국 카드·계좌) | Pay with a Korean card or bank transfer | Domestic card standard payment; bank transfer (계좌이체). English guidance shown when the identity verification screen is in Korean |
| C-43 | Overseas card approval fails (해외카드 승인 실패) | Wants to know the reason and what to do | Failure reason shown (limit exceeded, authentication failure, overseas payment blocked) with guidance on other cards or methods |
| C-44 | Leaves during payment (결제 중 이탈) | Resume later | Cart and order sheet are preserved |
| C-45 | Wants payment confirmation (결제 완료 확인) | Confirmation | Completion screen, push notification, and email receipt |

### H. After Order and Delivery (주문 이후·배송)

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-46 | Changes mind right after payment completion (결제완료 직후 마음이 바뀜) | Cancel immediately | Immediate cancellation and refund if the seller has not yet changed the status to "preparing for shipment" (배송준비) |
| C-47 | Wants to cancel after shipment preparation has started (배송준비 이후 취소) | Cancel | Cancellation request → refund upon seller approval; if already shipped, guided to a return (반품) |
| C-48 | Shipped; wants to know where the item is (발송됨) | Track the item | Notification when the tracking number (송장) is registered; delivery tracking within the app |
| C-49 | Shipping deadline has passed (발송 기한이 지남) | Learn the reason | Delay notification; direct shortcut to seller chat |

### I. Exchange, Return, and Claims (교환·반품·클레임)

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-50 | Seller marks item as sold out (판매자가 품절 처리) | Get money back | Immediate full refund; coupons and points restored; similar product recommendations |
| C-51 | Wants to know when an overseas card refund will arrive (해외카드 환불) | Know timing | Shows cancellation completion time, card issuer posting period, exchange rate difference, and cancellation certificate |
| C-52 | Wants to confirm delivery (배송완료 확인) | Confirm | Delivery completion notification; purchase confirmation button (구매확정) |
| C-53 | Does not press confirm (확정을 누르지 않음) | Automatic handling | Automatic purchase confirmation 7 days after delivery completion |
| C-54 | Size does not fit (사이즈가 안 맞음) | Exchange | Order → select item → type (exchange, 교환) → reason → photo → desired option → start chat with seller |
| C-55 | Change of mind return (단순 변심 반품) | Return | Same questionnaire; notice that return shipping fee is borne by the buyer (반품 배송비 구매자 부담) |
| C-56 | Defective or wrong item (불량·오배송) | Seller bears cost | Photo required; return shipping fee borne by seller |
| C-57 | Wants to know how to send the return (반품 보내는 방법) | Know the procedure | After seller approval, return address and method displayed in the buyer's language |
| C-58 | Seller rejects the claim (판매자가 거절) | Request re-evaluation | "Ask Kovil for help" (코빌에 도움 요청) → admin participates |
| C-59 | Wants confirmation of refund completion (환불 완료 확인) | Confirmation | Refund completion notification and amount |

### J. Reviews, Community, and Points (리뷰·커뮤니티·포인트)

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-60 | Wants to leave a review after purchase confirmation (구매확정 후 후기) | Write a review | Review entry: star rating, perceived size (사이즈 체감), height and usual size (키·평소 사이즈), photos → points |
| C-61 | Wears a purchased item (산 옷을 입음) | Share the outfit | Write an OOTD post; tag purchased product → points |
| C-62 | Wants to comment on others' posts (다른 사람 글 의견) | Comment | Comment → points (daily limit) |
| C-63 | Likes others' posts (다른 사람 글이 좋음) | React, save | Like, save |
| C-64 | Wants advice on outfit or size (코디·사이즈 고민) | Ask a question | Question post; automatically translated so users in other languages can answer |
| C-65 | Offensive post or user (불쾌한 글·사용자) | Do not see it | Report, block |
| C-66 | Wants to edit or delete own post (내 글 고치거나 지우고 싶다) | Edit or delete | Edit and delete. Deleting a post that earned points reclaims those points |

### K. My Page and Account (마이·계정)

2.4 Seller Flows and User Stories

Sellers work only in Korean on the PC Seller Center (판매자 센터). Kovil automatically handles translation, size conversion, and chat translation. Order and chat screens can also be used in a mobile browser. New orders, chats, and claims are received via Kakao AlimTalk (알림톡).

Lifecycle: application for listing (입점 신청) → approval (승인) → store and staff setup (스토어·직원 설정) → product registration (상품 등록, immediately visible) → daily handling of today's tasks (오늘 할 일: order confirmation, tracking, chat, claims) → settlement check (정산 확인) → delisting (탈점).

| ID | Situation | Desired outcome | App behavior |
|---|---|---|---|
| C-67 | Order check (주문 확인) | View past orders | Order history, filter by status |
| C-68 | Wants to know point balance (포인트) | See balance | Balance, earning and usage history, points expiring within 30 days |
| C-69 | Wants to know usable coupons (쿠폰) | See coupons | Coupon box; near-expiry indicator |
| C-70 | Uses multiple addresses (배송지 여러 주소) | Manage addresses | Address list, default address |
| C-71 | Wants only desired notifications (알림) | Control notifications | Individual settings for order/delivery, chat, community, and marketing notifications |
| C-72 | Changes language or preferences (언어·취향 변경) | Change | Language change; edit style survey |
| C-73 | Views and edits personal information (개인정보) | View and edit | View and edit |
| C-74 | Wants to delete account (탈퇴) | Delete account | Cannot withdraw while orders are in progress (guidance shown); guidance on forfeiture of points and coupons before withdrawal |

## Seller Flows (continued)

Left side covers preparation for selling; right side covers daily operations.

### Onboarding and Setup (입점·설정)

**Seller MVP mind map · 7 areas**

| ID | Situation | Desired outcome | Center behavior |
|---|---|---|---|
| S-01 | Application for listing (입점 신청) | Apply simply | Business registration number (사업자등록번호), mail-order business report number (통신판매업 신고번호), representative, contact person phone and email, settlement account (정산 계좌), integrated management solution in use (used for the second-phase integration sequence), document upload |
| S-02 | Rejected due to missing documents (서류 미비로 반려) | Know what to fix | Rejection reason and resubmission after correction |
| S-03 | Approved (승인됨) | Start immediately | Approval AlimTalk; first login after agreeing to seller terms (판매자 약관 동의) |
| S-04 | Operating with staff (직원) | Divide permissions | Staff invitation; permissions: representative (대표), products (상품), orders and CS (주문·CS). Settlement account and sales revenue visible to representative only |
| S-05 | Basic store settings (스토어 설정) | Set basic information | Store introduction (automatically translated); shipping fee and free-shipping threshold (무료배송 기준); return address; return shipping fee; shipping deadline (default: 2 business days after payment confirmation, 결제완료 후 2영업일); AlimTalk phone number |

### Products, Orders, and Shipping (상품, 주문·배송)

| ID | Situation | Desired outcome | Center behavior |
|---|---|---|---|
| S-06 | Product registration (상품 등록) | Enter only in Korean | Korean input; on save, product name, description, and images are automatically translated |
| S-07 | Size entry (사이즈 입력) | Select Korean sizes only | Select Korean size → preview of conversion to US, EU, UK, JP; actual measurements required |
| S-08 | Color entry (색상 입력) | Choose from standard colors | Select from standard color list; free-text color names mapped to a standard color |
| S-09 | Translated product name is awkward (번역된 상품명이 어색함) | Edit | Edit product name per language; edited version takes priority |
| S-10 | Wants to check image translation (이미지 번역) | Review | Original and translated images side by side; re-translate option |
| S-11 | Exposure information (노출 정보) | Reach the right customers | Enter style, season, target gender and age group, body type, material, tags |
| S-12 | Cosmetics registration (화장품 등록) | Do not omit required fields | Registration blocked if required items are empty: full ingredient list (전성분), expiration period (사용기한), manufacturer (제조업자), etc. |
| S-13 | Registration complete (등록 완료) | Sell immediately | Automatic checks (required fields, prohibited words); visible immediately upon passing |
| S-14 | Admin deletes product (관리자가 삭제) | Know the reason | Deletion AlimTalk with reason; can be re-registered after correction |
| S-15 | Stock and price changes (재고·가격 변경) | Edit quickly | Direct editing of stock and price from the list; stop sales (판매 중지) |
| S-16 | Wants to sell stock quickly (재고를 빨리 팔고 싶음) | Discount | Period discount (discount rate and period); pre-discount price fixed to the previous selling price (직전 판매가) |
| S-17 | Start of day (출근) | See today's tasks | Home screen: new orders, approaching shipping deadlines, missing tracking numbers, chats awaiting reply, claims, deleted products |
| S-18 | Wants to know about new orders immediately (새 주문) | Be notified | AlimTalk |
| S-19 | Order confirmation (주문 확인) | Start packing | "Confirm order" → moves to preparing for shipment (배송준비); buyer cannot cancel immediately after this |

### Chat and Claims (채팅·클레임)

| ID | Situation | Desired outcome | Center behavior |
|---|---|---|---|
| S-20 | Shipping (발송) | Enter tracking number | Enter carrier and tracking number, or bulk upload via Excel; status becomes "in transit" (배송중) once found by the delivery tracking API |
| S-21 | Wrong tracking number (잘못된 송장) | Know immediately | Entry rejected if not found in tracking or if the same number is used for another order |
| S-22 | Shipping deadline approaching or exceeded (발송 기한 임박·초과) | Avoid missing it | AlimTalk the day before the deadline; if exceeded, delay notice sent to buyer and delay recorded |
| S-23 | Out of stock (재고가 없음) | Mark sold out | Sold-out cancellation (reason selection) → immediate refund to buyer; sold-out rate recorded |
| S-24 | Buyer cancellation request (구매자 취소 요청) | Process | Approve (refund) or reject (already shipped; tracking number required) |
| S-25 | Inquiry chat (문의 채팅) | Reply in Korean | Buyer messages shown in Korean; seller replies automatically translated into buyer's language |
| S-26 | Repeated questions (같은 질문 반복) | Reply quickly | Save and select frequently used replies |
| S-27 | Claim received (클레임 접수) | See everything at a glance | Summary card: order number, product and option, type, reason, photos, requested resolution |
| S-28 | Claim decision (클레임 판단) | Approve or reject | On approval, return address automatically provided; on rejection, reason required |
| S-29 | Return arrives (반품이 도착) | Refund or send exchange item | "Confirm return" → execute refund, or enter tracking number for exchange shipment |
| S-30 | Admin joins chat (관리자가 채팅에 참여) | Know the situation | Chat room shows "Kovil Admin" (코빌 관리자); AlimTalk |
| S-31 | Response delay or sold-out rate exceeds threshold (응답 지연·품절률 기준 초과) | Check warning | Warning notification. After 3 cumulative warnings, new product exposure is restricted |

### Sales, Settlement, and Contract (매출·정산·계약)

2.5 Admin Flows and User Stories

Kovil has no dedicated CS staff. Admins handle only exceptions outside the automated flows. There are four admin roles: General Manager (총괄), Product Inspection (상품 검수), CS, and Finance (재무).

Daily flow: check dashboard → inspection staff reviews products registered today and deletes problematic ones → CS handles overdue chats, claims requesting help, and abnormal tracking orders → Finance tracks refunds and settlements → General Manager manages seller listing review, commissions, coupon, and point policies.

| ID | Situation | Desired outcome | Center behavior |
|---|---|---|---|
| S-32 | Sales review (매출 확인) | See trends | Sales graph in the Sales and Settlement menu (daily, weekly, monthly) |
| S-33 | Settlement (정산) | Know how much and when | Expected settlement amount based on purchase-confirmed orders; per-order sales commission and payment fee breakdown; completed payment history |
| S-34 | Commission rate change notice (수수료율 변경 공지) | Know in advance | Notice and AlimTalk 30 days before effective date; orders before the effective date keep the existing rate |
| S-35 | Wants to leave the platform (탈점) | Delist | Delisting after in-progress orders, claims, and settlements are complete; products immediately hidden |

## Admin Flows (continued)

Left side covers rule-setting; right side covers daily monitoring.

### Accounts and Sellers (계정·판매자)

**Admin MVP mind map · 7 areas**

| ID | Situation | Desired outcome | Console behavior |
|---|---|---|---|
| A-01 | Adding an admin (관리자 추가) | Grant only needed permissions | Assign permissions (General Manager, Inspection, CS, Finance); two-factor authentication (2단계 인증) for all admins; processing history recorded |
| A-02 | Review of listing applications (입점 신청) | Check documents | View documents; approve or reject (reason required) |
| A-03 | Urgent contact with seller (급한 연락) | Call directly | Seller detail page shows contact person's phone and email |
| A-04 | Seller quality issues (판매자 품질 문제) | Know the seller | Sold-out rate, average response time, claim rate, shipping delay, warning history. Warning, exposure restriction, suspension |

### Products, Commissions, Coupons, and Points

| ID | Situation | Desired outcome | Console behavior |
|---|---|---|---|
| A-05 | Products registered today (오늘 등록된 상품) | View in one place | List of products registered by date (default: today), with translation and size conversion results |
| A-06 | Problematic product found (문제 상품) | Remove immediately | Deletion (reason selection) → immediately hidden; seller notified by AlimTalk. In-progress orders maintained |
| A-07 | Consumer-reported product (소비자 신고 상품) | Review | Report list → delete or keep |
| A-08 | Sales commission adjustment (판매수수료 조정) | Change by category | Edit rate per category with effective date. Decreases take effect immediately; increases can only be selected for dates at least 30 days after the change |
| A-09 | Payment fee adjustment (결제수수료 조정) | Align with PG contract changes | Edit rate per payment method (overseas card, Korean card, bank transfer) with effective date; same rules as A-08 |
| A-10 | Saving rate changes (요율 변경 저장) | Notify sellers | Automatic notice and AlimTalk; change history retained |
| A-11 | First-purchase incentive (첫 구매 유도) | Create coupon | Target (all, new users, survey completed, category, seller); fixed amount or percentage; minimum order amount; period; quantity |
| A-12 | Point policy (포인트 정책) | Adjust payout | Points per activity, daily limit, and validity period editable (see 2.14) |
| A-13 | Fraudulent point earning (부정 적립) | Reverse points | Automatic reclaim when a post is hidden or deleted; manual reclaim |

### Orders and CS (주문·CS)

| ID | Situation | Desired outcome | Console behavior |
|---|---|---|---|
| A-14 | Abnormal tracking (송장 이상) | Collect automatically | List of: missing entry past deadline; not collected within 48 hours; delivery completed without collection; duplicate tracking numbers |
| A-15 | Seller does not reply in chat (판매자 미응답 채팅) | Handle on their behalf | List of chats exceeding 24 business hours without reply; join chat; call the seller |

### Finance (재무)

| ID | Situation | Desired outcome | Console behavior |
|---|---|---|---|
| A-16 | Help request claim (도움 요청 클레임) | Mediate | View original and translated history and questionnaire; discretionary refund (직권 환불, requires Finance approval) |
| A-17 | Order inquiry (주문 문의) | Find order | Search by order number, member, seller, or tracking number |
| A-18 | Overseas card refund inquiry (해외카드 환불 문의) | Show progress | Look up cancellation approval number and cancellation date/time; resend cancellation certificate |
| A-19 | Settlement date (정산일) | Pay sellers | Once per week; settlement statement based on purchase-confirmed orders (payment amount − sales commission − payment fee); payout processing |

### Community, Members, and Notices (커뮤니티·회원·공지)

| ID | Situation | Desired outcome | Console behavior |
|---|---|---|---|
| A-20 | Reported posts and comments (신고된 게시글·댓글) | Clean up | Report list; hide or delete; user sanctions (writing restriction, suspension) |
| A-21 | Seeding the community at launch (출시 초기 커뮤니티) | Populate | Write seed posts and pin them using an operations account |
| A-22 | Member inquiry (회원 문의) | Find member | Member search; personal information masked, displayed only with a reason entered (access logged) |
| A-23 | Policy change notice (정책 변경) | Announce | Notices to consumers and sellers (consumer notices automatically translated) |
| A-24 | Recommendation quality (추천 품질) | Tune weights | Set recommendation weights and exploration slot ratio (see 2.12) |

## 2.6 Consumer App and Mobile Web Features and Screens

The consumer app (iOS, Android) and mobile web (PWA) have the same screens and features. The bottom tab bar has five tabs: Home, Categories, Community, Chat, and My Page. Screen language is English. Translated chat, community, and product translations follow the user's language setting.

| Screen | Non-member features |
|---|---|
| Start, login, sign-up (시작·로그인·가입) | Language selection; Google, Apple, or email; required and optional consents separated; email verification; password reset |
| Style survey (스타일 설문) | Style images, categories, usual size (based on own country's standard), budget; skip option; coupon on completion |
| Home browsing (홈 열람) | Recommendation feed, exploration slots, seasonal campaigns, new arrivals, popular community posts. Non-members see popularity-, season-, and recency-based content |
| Categories and search browsing (카테고리·검색 열람) | English and Korean search; filters (my size, price, color, free shipping); sorting |
| Product detail browsing (상품 상세 열람) | Translated details and images; switch to English view; size in own country's standard and actual measurements; color names; reviews and OOTD; "Ask seller"; wishlist (찜); share |
| Cart (장바구니) | Can add items; grouped by seller; shipping fees; non-member cart merged on login |
| Order sheet and payment (주문서·결제) | Members only: delivery address (English and Korean address search), automatic coupon selection, points, overseas card / Korean card / bank transfer, overseas card refund notice |
| Order history and details (주문 내역·상세) | Members only: status, delivery tracking, cancellation, purchase confirmation, "Something's wrong" (claim), refund progress |
| Chat (채팅) | Members only: conversation per seller, translation and original text, photos, claim questionnaire, ask Kovil for help |
| Community (커뮤니티) | Browse OOTD, questions, and review feed with automatic translation. Members can write (product tagging), comment, like, save, report, and block |
| My Page (마이) | Login prompt; orders, points, coupon box, wishlist, addresses, my posts, notification settings, language, style edit, personal information, terms and privacy policy, account deletion |
| Notification inbox (알림함) | Order and delivery, chat, comments, points, wishlist discounts |

## 2.7 Seller Center Features

The Seller Center (판매자 센터) is a PC web application. The Today's tasks, orders, and chat screens are responsive and usable in a mobile browser. New orders, chats, claims, shipping deadlines, and product deletions are notified via AlimTalk.

| Menu | Feature | Permission |
|---|---|---|
| Today's tasks (오늘 할 일, home screen) | New orders, approaching shipping deadlines, missing tracking numbers, chats awaiting reply, claims, cancellation requests, products deleted by admin | All |
| Products | Register and edit products; Korean sizes and standard colors → conversion preview; measurements; edit translated product names; check and re-run image translation; exposure attributes; stock; stop sales; period discounts | Representative, Products |
| Orders and shipping | List by status; order confirmation; tracking entry or Excel bulk upload; sold-out cancellation; process cancellation requests | Representative, Orders and CS |
| Chat and claims | Translated chat; saved replies; claim summary card; approve/reject; confirm return → refund or exchange shipment | Representative, Orders and CS |
| Sales and settlement (separate menu) | Sales graph; per-order sales commission and payment fee (rates at time of order); expected and completed settlements; settlement statement download | Representative |
| Store settings | Introduction; shipping fee; return address and return shipping fee; shipping deadline; staff and permissions; settlement account; AlimTalk number; delisting request | Representative |
| Notices | Commission rate change notices; policy changes; full warning history | All |

| Menu | Feature | Permission |
|---|---|---|
| Dashboard | Number of products registered today; chats past deadline; help-request claims; abnormal tracking count; daily transaction volume and sign-ups | All |
| Products registered today | List by date (default: today); view with translation and size conversion; delete (reason selection, seller automatically notified); reported products | General Manager, Inspection |
| Sellers | Listing review, approval, rejection; contact person phone and email; sold-out rate, response time, claim rate, shipping delay; warning, exposure restriction, suspension | General Manager, CS (contact lookup) |

## 2.8 Admin Console Features

The admin console is a PC web application; only the CS screens are responsive. All admins must pass two-factor authentication, and all actions are logged with who performed them and when.

## 2.9 Payment, Payment Fees, and Overseas Card Refund Notice

### Payment Methods

The MVP supports two payment method groups: overseas cards and Korean cards / bank transfer. Purchases are available to members only. The payment screen places overseas cards at the top.

Admin console menu (page 31):

| Menu | Feature | Permission |
|---|---|---|
| Sales commission (판매수수료) | Rate per category (all initially 3%), effective date, change history, automatic seller notice | General Manager |
| Payment fee (결제수수료) | Rate per payment method (overseas card, Korean card, bank transfer), effective date, change history, automatic seller notice | General Manager, Finance |
| Coupons | Target, fixed or percentage, minimum order amount, period, quantity, issuance and usage status (cost borne by Kovil) | General Manager |
| Points | Payout per activity, daily limit, validity period; per-member history; manual grant and reclaim; total issued, used, and expired | General Manager |
| Order and tracking monitoring | Search all orders; overdue missing entries; uncollected shipments; delivery completed without collection; duplicate tracking numbers | CS |
| Chat and claims | Overdue and help-request lists; join chat; original and translated history; discretionary refund request | CS |
| Refunds and settlement | Cancellation and refund history (cancellation approval number, resend cancellation certificate); approve discretionary refund; generate and pay weekly settlement statements | Finance |
| Community | Report list; hide or delete (automatic points reclaim); user sanctions; operations account posting and pinning | CS |
| Members | Member search; withdrawal processing; personal information access log | General Manager |
| Recommendation settings | Weights w₁–w₄; exploration slot ratio; new product exposure period | General Manager |
| Notices | Consumer notices (automatically translated) and seller notices | General Manager |

Payment methods table:

| Method
|---|---|---|
| Overseas cards | Visa, Mastercard, JCB, UnionPay | PG overseas card payment, charged in KRW (원화, KRW), 3DS authentication |
| Korean cards | Domestic issuer credit and debit cards | PG standard payment; identity verification step shows an English guidance screen first |
| Bank transfer (계좌이체) | Domestic bank accounts | PG bank transfer |

When overseas card approval fails, the reason returned by the PG is translated into the user's language (limit exceeded, authentication failure, overseas payment blocked), and alternatives (another card, Korean card, or bank transfer) are suggested. Virtual account (가상계좌, 무통장) payment will be added in phase 2 with automatic deposit confirmation.

### Commission and Fee Structure

Sellers bear two fees: sales commission (판매수수료) and payment fee (결제수수료). Buyers pay no additional amount.

Settlement formula:

$$\text{정산금} = \text{판매금액} - \text{판매금액} \times \text{판매수수료율(카테고리)} - \text{판매금액} \times \text{결제수수료율(결제수단)}$$

In words: Settlement amount (정산금) = Sales amount − (Sales amount × sales commission rate by category) − (Sales amount × payment fee rate by payment method).

- Sales commission rate: set per category; all categories initially 3%.
- Payment fee rate: set per payment method (overseas card, Korean card, bank transfer) equal to the PG contract rate. Overseas card fees are always charged separately.
- Both rates are edited on the Commission page of the admin console with an effective date. Decreases take effect immediately; increases take effect only after a notice 30 days before the effective date.
- Each order stores the two rates in effect at the time of order; settlement is calculated using the stored rates.
- Coupon and point discounts are borne by Kovil. Therefore, the sales amount is the amount before coupon and point discounts (product price + shipping fee); fees are calculated on this amount, and the discount portion is reimbursed to the seller.
- On cancellation or refund, no sales commission is charged. Payment fees are refunded to the extent returned by the PG.

### Overseas Card Refund Notice

An overseas card refund takes time to reflect in the issuing bank account even when Kovil cancels immediately. Because the payment is in KRW, the amount in the buyer's own currency may differ. The notice is therefore shown three times:

| Timing | Location | Notice content |
|---|---|---|
| Before payment | Expandable notice when an overseas card is selected on the order sheet | Charged in KRW; card issuer exchange rate and overseas transaction fees may apply. Refunds are also returned in KRW, so the amount in the buyer's currency may vary with the exchange rate |

2.9 continues on the next page (page 33, outside this range).

---

<!-- pages 33-48 -->

Partial cancellation (one item out of several sold out or returned) follows the same guidance.

### 2.10 Translated Chat and Claims

KOVIL has no customer-service agents. All inquiries and claims are handled through translated chat between buyer and seller. If the seller does not reply within the deadline, the administrator steps in. The original text and the translation are stored together; in a dispute, the original text is the basis for judgment.

**Refund deadline:** When the seller receives a return, the seller presses "Confirm return" and the refund is issued immediately. If the return has been delivered (per return tracking) and is not confirmed within 3 business days, the refund is issued automatically, so the statutory refund period (E-Commerce Act Article 18) is met.

**Refund status guidance**

| Timing | Location | Guidance content |
|---|---|---|
| Immediately after cancellation | Cancellation-complete screen, push, email | Cancellation completion time, refund amount (KRW), cancellation approval number, card statement posting (usually 3–10 business days; may take longer depending on the issuing bank), cancellation certificate (PDF) |
| Not yet posted | Order detail: "I don't see my refund" | How to show the cancellation approval number and cancellation certificate to the issuing bank. After 10 business days, the "Request help from KOVIL" button is activated → finance staff check the PG cancellation record |

**Inquiry vs. claim**

| Category | General inquiry | Claim (cancellation, exchange, return, defect, misshipment) |
|---|---|---|
| Start point | "Ask the seller" on product detail | "There is a problem" on order detail |
| Chat start | Product card attached automatically | Select order/item → type → reason (wrong size, defect, misshipment, change of mind, shipping delay) → photos (required for defect and misshipment) → desired resolution (exchange option or refund) |
| Seller screen | Korean translation of question, Korean summary card + chat | Same as left |
| Reply deadline | 24 business hours | 24 business hours |
| Deadline exceeded | Automatically moved to administrator list; seller notified | Same, plus administrator calls the seller |
| Administrator step | KakaoTalk resend | Same as left + administrator phones the seller |
| Buyer action | — | "Request help" (help request; objection to seller's rejection) |
| Cost burden | — | Change of mind / size: buyer bears round-trip shipping. Defect / misshipment / shipping delay: seller bears |

Partial cancellation (for example, one item out of several sold out or returned) is handled in the same way.

**Translation scope:** On user screens the translation is shown by default; tapping a speech bubble reveals the original text. Numbers, sizes, amounts, and dates are displayed as the original values even after translation, to prevent disputes caused by mistranslation.

### 2.11 Product Information: Translation, Size and Color, Registration and Deletion

**Translation**
- Translation is performed once at product registration and the result is saved, so consumers do not incur cost each time they view the product. MVP translation language: English.
- The translation API uses one service for text and one for images. At the start of development, the same 100 samples are used to evaluate quality; among the options that meet the quality threshold, the one with the lowest unit price is selected.

**Size and color conversion**
- The seller selects only Korean sizes and standard colors. KOVIL attaches US, EU, UK, and JP sizes using conversion tables by category (tops, bottoms, shoes, underwear).
- Actual measurements (category-specific items such as chest width, total length, waist width) are mandatory and are displayed in both cm and inches. FREE-size items must also have actual measurements entered to be registered.
- The standard color list includes pre-populated names per language and color swatches. Free-text color names entered by sellers must be linked to a standard color.
- Converted sizes are displayed as "for reference only." Exchanges or returns of items purchased based on converted sizes follow the same rule as ordinary change of mind (buyer bears shipping).

| Target | Method | Seller edit | Save unit |
|---|---|---|---|
| Product name | AI translation at registration (fashion glossary applied), possible | Edited version takes priority | Product × language |
| Product description | AI translation preview at registration | — | Product × language |
| Detail images, text in images | Text recognition (OCR) at registration → translation → overwrite image | Check result; re-translate if needed | Image hash × language; same image is reused |
| Store introduction / notices | AI translation preview at save | — | Document × language |
| Chat / community posts | Real-time translation at send/write — original + translated text | — | — |

**Registration and deletion**
1. Automatic check at registration: mandatory fields (price, options, actual measurements, representative image), prohibited words, mandatory cosmetics labels (full ingredient list, expiry/use-by date, manufacturer). Products that pass are displayed immediately.
2. The administrator's "Products registered today" page collects products registered or modified that day.
3. Problem products are deleted from that page. Deletion takes effect immediately (hidden), and the seller is notified with the reason via KakaoTalk notification. Orders already received are processed as normal.
4. Deletion reasons: false or exaggerated claims, missing mandatory labels, prohibited item for sale, image theft from others, pricing error, other (free text).

### 2.12 Recommendation Algorithm

The MVP home feed is sorted without advertising, using the sum of four scores. Weights can be changed in the administrator console. Initial values: preference 0.4, season 0.2, recency 0.2, popularity 0.2.

**Score**

Score = w₁ · (preference match) + w₂ · (seasonal fit) + w₃ · (recency) + w₄ · (popularity)

Initial weights: w₁ = 0.4, w₂ = 0.2, w₃ = 0.2, w₄ = 0.2.

Addressing the problem that only visible products are shown:
- **Exploration slot:** 1 of every 5 feed items ignores preference match and is drawn from new products or different styles.
- **Diversity cap:** no more than 2 consecutive products from the same seller; no more than 4 products from the same seller within the 20 feed items.
- **New product exposure:** for 7 days after registration, the recency score is set to maximum, so products are shown even without click data.
- **Popularity cap:** the popularity score stops at the value of the top 5%, so large sellers cannot monopolize the home feed.
- **Cold start:** non-members and members who skipped the style survey are sorted by season, recency, and popularity, without a preference score. At launch, the home feed is filled by seller attribute matching and seasonal campaigns created by the administrator.

| Element | Inputs |
|---|---|
| Preference match | Style survey + attributes of products viewed, favorited, or purchased in the last 30 days ↔ product attributes entered by seller (style, target, body type, price range) |
| Seasonal fit | Season attribute of product ↔ today's date |
| Recency | Higher the closer to the registration date |
| Popularity | Clicks, favorites, and purchases in the last 7 days; community tag count |

### 2.13 Order Status, Invoices, Sold-Out Refunds

**Order status**

Orders advance only in the order below. An order cannot move to "Shipping" unless an invoice can be found through the shipment-tracking API.

The dispatch deadline is 2 business days after payment completion (sellers may extend it per product; this is shown on the product detail page).

| Status | Condition to advance | Who |
|---|---|---|
| Payment completed | Seller presses "Confirm order" → Preparing for shipment / Sold-out cancellation / Buyer cancels immediately | Seller, buyer |
| Preparing for shipment | Courier + invoice number entered; shipment-tracking API lookup succeeds → Shipping | Seller |
| Shipping | Shipment tracking shows delivered → Delivered | Automatic |
| Delivered | Purchase confirmed by buyer, or automatically confirmed after 7 days → Purchase confirmed | Buyer, automatic |
| Purchase confirmed | Becomes eligible for next settlement; review points unlock | Automatic |

**Invoice monitoring**

The shipment-tracking API automatically collects four categories onto the administrator's invoice-monitoring screen:

| Type | Criterion | Action |
|---|---|---|
| Not entered | Dispatch deadline exceeded | Buyer receives delay notice; seller receives KakaoTalk notification; delay recorded |
| Not collected | No collection record 48 hours after invoice entry | Administrator contacts seller |
| Delivered without collection | Delivered without a collection record | Purchase confirmation and settlement held; seller asked to provide an explanation |
| Duplicate invoice | Same number as another order | Entry rejected; warning on repetition |

**Sold-out refunds**
1. Seller selects "Sold-out cancellation" on an order in payment-completed or preparing-for-shipment status and selects a reason.
2. Full payment is cancelled immediately (partial cancellation if only some items are affected). For overseas cards, the refund guidance in section 2.9 is sent.
3. Any coupon used is returned with its validity extended by 7 days; any points used are restored immediately.
4. The buyer receives a sold-out notification and recommendations for similar products.
5. The sold-out event is recorded in the seller's sold-out rate. If sold-out cancellations exceed 10% of orders in the last 30 days, a warning is issued. After 3 accumulated warnings, the seller's new product exposure is restricted for 14 days.

Immediate refunds for sold-out items satisfy the legal obligation to refund within 3 business days when goods cannot be supplied (E-Commerce Act Article 15).

### 2.14 Community and Points

The community is a space where foreign users reference Korean fashion. Points are a review fee paid for reviews, outfit photos, and comments on items purchased. Points can only be used for the next purchase, so community activity returns as repeat purchases.

**Community**
- Post types: OOTD (photo + product tag), questions (size, coordination, cosmetics skin type), reviews (purchase-confirmed products).
- All posts and comments are automatically translated into the reader's language.
- Tapping a product tag opens the product detail page; the product detail page shows posts tagged with that product.
- Non-members can read only; members can write, comment, like, save, report, and block.
- Automatic prohibited-word checks. When 3 reports accumulate, content is automatically hidden and then reviewed by the administrator.
- Before launch, seed posts are prepared by operator accounts and foreign beta testers.

**Point issuance**
- 1 P = 1 KRW. Points can be used in units of 1 P starting from 1,000 P at checkout. Validity: 1 year from the date earned.
- The cost of points is borne by KOVIL and does not affect seller settlement (see 2.9).
- If a point-earning post is deleted within 30 days or hidden by the administrator, the points are recovered. If an order is returned, the review and OOTD points earned for that product are also recovered.
- Reviews and OOTD posts that earned points carry a "Point-rewarded review" label, because compensated reviews must disclose that fact (in line with the intent of the endorsement/recommendation disclosure guidelines).

| Activity | Points | Conditions |
|---|---|---|
| Text review | 100 P | Purchase-confirmed product; once per order item; at least 20 characters |
| Photo review | 500 P | Purchase-confirmed product; once per order item; photo must be taken by the reviewer |
| OOTD share | 1,000 P | Tag a product purchase-confirmed on KOVIL and post a photo wearing it; once per order item |
| Comment | 10 P | Up to 10 comments per day (100 P); comments on one's own posts excluded |

Point amounts, limits, and validity periods are changed in the Points menu of the administrator console.

Earning points proportional to purchase amount is not provided. Charging a 3% sales commission and also a purchase-based point accrual would significantly reduce profit per order, whereas review and outfit points fill the product detail pages and community and drive purchases by other users.

### 2.15 Mobile Web (PWA)

The KOVIL mobile web is built as a PWA (Progressive Web App: a web app that can be installed on the home screen and used like a native app) and provides the same screens and functions as the consumer app. The purpose is to let someone who opens a shared link view, sign up, and buy without installing the app, converting link traffic into sales.

Implementation includes a web app manifest (app name, icons, start screen) and a service worker (caching and push). HTTPS is mandatory. iOS only delivers web push to apps added to the home screen, so email notifications supplement alerts.

| Item | Decision |
|---|---|
| Feature scope | Same as consumer app: guest browsing, sign-up/login, purchase (members only), chat, community, My page |
| Link behavior | A shared link is a single URL. If the app is installed on the phone, it opens in the app; if not, the same screen opens in the PWA (universal links / app links) |
| Link preview | Product and post pages are rendered server-side so messenger and SNS apps show image, product name, and price previews |
| Home screen prompt | Not shown on first visit; shown on the second visit or right after first order, with "Add to home screen" guidance (iOS: instructions with a picture of Share → Add to Home Screen) |
| App install banner | Top banner "Open in app"; once dismissed, not shown again for 7 days |
| Push notifications | PWA added to home screen: web push (orders, shipping, chat); not added: email notifications |
| Payment (PG) | Mobile web payment window (overseas card 3DS, Korean cards, bank transfer) |
| Login persistence | Same account as the app; cart and favorites saved in the PWA are carried over to the app |
| Offline | Recently viewed screens and image cache; when the connection is lost, an "Reconnect to the internet and try again" screen is shown |
| PC browser | The same PWA is provided as a centered-layout screen |

### 2.16 Operational Risks and Responses

| Risk | Response | Decision | Related section |
|---|---|---|---|
| Overseas card payment fees exceed the commission | Payment fee charged separately; rates per payment method editable in the administrator console | 2.9 | |
| Overseas card refund appears late, causing inquiries | Three-stage guidance (before payment / immediately after cancellation / not yet posted) and cancellation certificate | 2.9 | |
| Seller does not respond in chat | 24-business-hour deadline; on expiry, administrator list and phone call; return refund automatically 3 business days after delivery | 2.10 | |
| Disputes from translation errors | Original text takes precedence; numbers, sizes, and amounts shown as original values; claims centered on question items | 2.10 | |
| Problem product auto-approved | Deleted the same day from administrator's "Products registered today" page | 2.11 | |
| Buyers purchase based on converted sizes and then return | Accept the return risk; actual measurements mandatory and "for reference" label; ordinary change-of-mind rule applies | 2.11 | |
| Recommendation cold start | Preference survey, seller attribute matching, and administrator campaigns | 2.12 | |
| Fake or duplicate invoices | Shipment-tracking API verification and the four invoice-monitoring categories | 2.13 | |
| Disputes over timing of commission changes | Rate at time of order saved; increases announced 30 days in advance | 2.9 | |
| Abnormal point accrual | Only purchase-confirmed products; once per order item; daily comment limit; points recovered on deletion, hiding, or return | 2.14 | |
| Empty community screen | Seed posts + point-based review fee | 2.14 | |
| Link visitors leave to install the app | PWA allows browsing and purchase without installation | 2.15 | |
| Sign-up friction | Guest browsing, social login, return to original screen after login, cart merge | 2.3 | |
| Overseas card approval failure | Translated guidance on failure reasons and guidance on alternative payment methods | 2.9 | |
| Personal data transferred to overseas translation vendors | Disclose cross-border transfer in privacy policy; mask phone numbers and addresses in chat before translation | 2.10 | |

<!-- section 3 begins on page 40 -->

## 3. Phase 2 Model

### 3.1 Phase 2 Scope and Revenue Logic

Phase 2 corresponds to Steps 4–7 of the execution plan in Chapter 5. The goal is to widen payment methods to reduce payment abandonment, increase repeat purchases through seller coupons and learning-based recommendations, and increase the number of suppliers through registration on integrated management solution channels.

The revenue structure is the same as the MVP. KOVIL receives a sales commission, and payment fees are charged separately at the PG rate for each payment method. The rules defined in Phase 2 are as follows:

- Payment fees for virtual accounts and simple payments are set per method on the administrator's payment-fee page. The change rules are the same as in the MVP (decreases take effect immediately; increases are announced 30 days in advance; the rate at the time of order is saved).
- The discount portion of seller coupons is borne by the seller. The sales commission is calculated on the amount after the seller coupon is applied.
- KOVIL coupons and points are borne by KOVIL. As in the MVP, the sales commission is calculated on the sales amount before this discount is applied, and settlement to the seller is based on the pre-discount amount.

| Feature | Target | How it reaches revenue |
|---|---|---|
| Virtual account (가상계좌) (automatic PG deposit confirmation) | Consumers and administrator | Opens a payment method for Korean-resident foreigners without a card. Deposits are confirmed automatically via PG notification; no manual confirmation. |
| Simple payment (간편결제) (KakaoPay, Naver Pay, Toss Pay, PayPal) | Consumers | Reduces consumer payment steps to raise the payment conversion rate. |
| Seller coupon | Sellers and consumers | Seller-funded promotions increase transaction volume. |
| Integrated management solution integration (통합 관리 솔루션 연동) | Sellers | KOVIL is added as a sales channel of the seller's solution, so suppliers using that solution can list products on KOVIL with a single integrated registration. This is the route for acquiring suppliers. |
| Learning-based recommendation | Consumers | Learns weights from consumer click and purchase history to increase purchase conversion rate. |
| Seller mobile app | Sellers | Faster chat replies and invoice entry to reduce claims. |
| Screen language addition | Consumers | When the share of sign-ups from a nationality exceeds 10%, add that language to secure a new nationality. |

A seller coupon and a KOVIL coupon can be used together, one of each per order. The order of application is: seller coupon, then KOVIL coupon, then points.

### 3.2 Flow Changes in Phase 2

The consumer lifecycle flow (sign-up, browsing, purchase, delivery, review, repurchase) is the same as the MVP in Phase 2. Changes occur in three areas: payment, repurchase, and seller operations.

- **Consumer:** Simple payments and virtual accounts are added to the payment screen. When a virtual account is selected, the consumer receives an account number and a payment deadline (24 hours); when payment is deposited, the order is confirmed automatically. Seller coupons are obtained from product detail pages and the store and used at checkout.
- **Seller:** KOVIL is added to the sales-channel list of the integrated management solution. When products are registered through the solution with KOVIL selected, the products are also posted to KOVIL, and orders, inventory, and invoices are handled within the solution as well. Sellers receive order notifications in the seller app, reply to chat, and enter invoices by barcode. Sellers create coupons in the Seller Center and distribute them to store customers.
- **Administrator:** Virtual account deposit confirmation is automatic, so the administrator handles only deadline-expired cancellations, overpayments (과오납), and refund account errors. Payment fees per payment method and recommendation model experiments are set in the administrator console.

**Features added per role in the Phase 2 model**

| Role | Added features |
|---|---|
| Consumer (payment) | Simple payment ×4 (KakaoPay, Naver Pay, Toss Pay, PayPal), virtual account, display of payment fee per method, last-used method selected by default |
| Consumer (order) | Virtual account number, deadline, copy; deposit deadline notification; refund account registration |
| Consumer (coupons) | Coupon box separating seller and KOVIL coupons; expiry notification |
| Consumer (product / store) | Seller coupon claim; follow-coupon |
| Consumer (feed) | Learning-based recommendation, recommendation reason, "Not interested" |
| Consumer (settings) | Newly added display language |
| Seller (Seller Center) | Integrated management solution connection (API key issuance for the solution, product reception from the solution, inventory/order/invoice sync, error list); coupon management (creation, distribution method, stop, performance) |
| Seller (settlement) | Seller coupon discount item in settlement statement |
| Seller (seller app) | Order push, translated chat, invoice barcode entry, sold-out handling, return/exchange response, settlement inquiry, simplified product registration |
| Administrator (payment) | Virtual account status, overpayment and amount-error handling, refund account error handling, enable/disable payment methods |
| Administrator (payment fees) | Added simple payment ×4 and virtual account rates |
| Administrator (coupons) | Review and stop seller coupons; coupon stacking rules |
| Administrator (sellers) | Solution integration status; long-running error sellers |
| Administrator (recommendation) | Recommendation model A/B experiments, application, diversity rule values |
| Administrator (language) | Sign-up ratio by nationality; review of new language copy |

### 3.3 Phase 2 User Stories

Phase 2 user stories list only the additions to the MVP stories (C-01–C-74, S-01–S-35, A-01–A-24). There are 25 consumer stories, 20 seller stories, and 14 administrator stories.

**Consumer**

**A. Simple payment**

| ID | Story | Completion criteria |
|---|---|---|
| C2-01 | As a consumer without a Korean card, I want to pay with KakaoPay, Naver Pay, or Toss Pay | Selecting one on the payment screen moves to that app and returns to the payment-complete screen |
| C2-02 | As an overseas consumer, I want to pay with PayPal | Approving in the PayPal payment window confirms the order |
| C2-03 | As a consumer, I want to see the payment fee per method before paying | Each time I change method, the payment fee and final amount are recalculated and shown |
| C2-04 | As a consumer, I want the payment method I used last to be pre-selected | The previous method is selected by default on the next payment |
| C2-05 | As a consumer who quits in the simple-payment app, I want my cart to remain | Cancelling returns me to the payment screen and the cart is preserved |
| C2-06 | As a consumer who cancels a simple-payment purchase, I want a refund to the same method | Upon cancellation approval, a refund request to the original simple-payment method is sent immediately and the expected timing is shown |

**B. Virtual account**

| ID | Story | Completion criteria |
|---|---|---|
| C2-07 | As a consumer without a card, I want to pay by bank transfer | Selecting a virtual account shows the bank, account number, amount, and deposit deadline |
| C2-08 | As a consumer, I want to copy the account number easily | One tap on the copy button copies the account number |
| C2-09 | As a consumer who has deposited, I want the order to be confirmed without any extra notice | Within 1 minute after deposit, the order changes to payment-complete and a push is sent |
| C2-10 | As a consumer who forgot to deposit, I want a notice before the deadline | Push and email are sent 3 hours before the deadline |
| C2-11 | As a consumer whose deadline has passed, I want to know what happens to my order | After the deadline, the order is cancelled automatically and the coupon and points used are returned |
| C2-12 | As a consumer who deposited the wrong amount, I want my money back | If the amount differs, the deposit is rejected and a notice appears on the bank screen |
| C2-13 | As a consumer who bought by virtual account, I want to register a refund account | Only accounts in the consumer's own name can be registered; verified through account-holder lookup |
| C2-14 | As a consumer who bought by virtual account, I want to know when the refund arrives | Within 1 business day after refund confirmation, funds are deposited into the registered account and a notification is sent |

**C. Seller coupon**

| ID | Story | Completion criteria |
|---|---|---|
| C2-15 | As a consumer, I want to receive coupons usable on a product in its detail page | Receivable coupons are shown on the detail page; pressing "Claim" adds them to my coupon box |
| C2-16 | As a consumer, I want to receive a coupon when I follow a store | When the seller sets a follow coupon, it is issued immediately upon following |
| C2-17 | As a consumer, I want the largest available discount to be applied automatically at checkout | The checkout screen first selects the combination of seller coupon and KOVIL coupon with the largest total discount |
| C2-18 | As a consumer, I want a notice before a coupon expires | Push is sent 3 days before expiry |
| C2-19 | As a consumer who cancelled an order that used a coupon, I want the coupon returned | On cancellation the coupon is returned; if the remaining period is shorter than 7 days, it is extended to 7 days |

**D. Recommendation and language**

| ID | Story | Completion criteria |
|---|---|---|
| C2-20 | As a consumer, I want to see products that match what I have bought and viewed | The home feed is sorted by the learning-based model; diversity rules are the same as the MVP |
| C2-21 | As a consumer, I want to know why a product was recommended | Long-pressing a feed product shows one line of recommendation reason |
| C2-22 | As a consumer, I want to hide products I am not interested in | Pressing "Not interested" reduces products similar to it for 7 days |
| C2-23 | As a consumer using a newly added language, I want to use the app in my language | If the device language is the new language, it is displayed in that language from the first launch |
| C2-24 | As a consumer, I want product information and chat in my language too | Product translation and chat translation work in the new language |
| C2-25 | As a consumer, I want to change my language at any time | Changing the language in settings applies immediately |

**Seller**

| ID | Story | Completion criteria |
|---|---|---|
| S2-01 | As a seller, I want to add KOVIL as a sales channel in the integrated management solution I use | Issue an API key for the solution in the Seller Center and enter it in the solution's shop account management to connect |
| S2-02 | As a seller, I want to also post to KOVIL when I register products through integrated registration to other shops | Selecting KOVIL as a product transmission target registers the product on KOVIL after automatic translation and exposes it immediately |
| S2-03 | As a seller, I want inventory to be synchronized automatically | Solution inventory is reflected on KOVIL every 15 minutes |
| S2-04 | As a seller, I want KOVIL orders to pass to the solution immediately | Payment-complete orders appear in the solution within 1 minute |
| S2-05 | As a seller, I want invoices entered in the solution to be reflected on KOVIL | Solution invoices enter the KOVIL order within 15 minutes and change to Shipping |
| S2-06 | As a seller, I want to know about integration errors immediately | When an error occurs, a Seller Center notification and email are sent, and the error remains on the error list |
| S2-07 | As a seller, I want to disconnect the integration and revert to manual operation | After disconnection, products and orders remain on KOVIL and management reverts to manual |
| S2-08 | As a seller, I want to create coupons | Create by choosing the discount method (fixed amount or percentage), amount, minimum order amount, period, quantity, and target products |
| S2-09 | As a seller, I want to choose the coupon distribution method | Choose among: product-detail download, issue on follow, or issue to all followers |
| S2-10 | As a seller, I want to see coupon performance | Per coupon: number issued, number used, total discount, and order sales are shown |
| S2-11 | As a seller, I want to stop a coupon midway | Stopping halts new issuance only; coupons already received remain usable for their period |
| S2-12 | As a seller, I want to know how coupon costs are reflected in settlement | The settlement statement shows the seller coupon discount amount and the sales commission based on the post-discount amount separately |
| S2-13 | As a seller, I want to log in to the seller app on my phone | Log in with the Seller Center account and pass two-factor authentication |
| S2-14 | As a seller, I want to know about new orders immediately | Seller app push is sent immediately upon payment completion |
| S2-15 | As a seller, I want to reply to consumer chat on my phone | Seller app chat uses the same translation as the PC and the history continues |
| S2-16 | As a seller, I want to enter invoices by barcode | Photographing the invoice barcode with the camera enters the number and selects the courier |
| S2-17 | As a seller, I want to mark items sold out on my phone | In the seller app, sold-out status is turned on and off per option |
| S2-18 | As a seller, I want to respond to return and exchange requests on my phone | In the seller app, approve or reject (rejection requires a reason) |
| S2-19 | As a seller, I want to view settlements on my phone | The seller app shows the current expected settlement amount and payment history |
| S2-20 | As a seller, I want to easily register products on my phone | Register with photos, product name, price, options, and inventory only; detailed content is completed on PC |

**Administrator**

| ID | Story | Completion criteria |
|---|---|---|
| A2-01 | As an administrator, I want to see virtual account deposit status | Awaiting deposit, deposit completed, and deadline-cancelled orders are shown by date |
| A2-02 | As an administrator, I want to handle overpayments and amount-error cases | Cases from PG notifications that do not match orders appear in a list, and a refund can be processed |
| A2-03 | As an administrator, I want to handle refund account errors | When a refund transfer fails, it appears in the list and the consumer receives a notice to re-register the account |
| A2-04 | As an administrator, I want to set payment fees for simple payments and virtual accounts | A new method is added to the payment-fee page and changed under the same rules as the MVP |
| A2-05 | As an administrator, I want to turn payment methods on and off | Turning off a method's availability removes it from the payment screen immediately |
| A2-06 | As an administrator, I want to review seller coupons | The in-progress seller coupon list shows coupons with a discount rate above 70%, and they can be stopped |
| A2-07 | As an administrator, I want to set coupon stacking rules | Whether seller and KOVIL coupons can be used together is set in settings |
| A2-08 | As an administrator, I want to see solution integration status | Number of integrated sellers, sync success rate, and error count are shown |
| A2-09 | As an administrator, I want to help sellers with large integration errors | Sellers with errors persisting over 24 hours are shown separately and an assignee is designated |
| A2-10 | As an administrator, I want to experiment with the recommendation model | The new and existing models are shown 50:50 for 2 weeks |
| A2-11 | As an administrator, I want to switch models based on experiment results | When the purchase conversion rate rises by 5% or more, the "Apply new model" button is enabled |
| A2-12 | As an administrator, I want to change recommendation diversity rules | Exploration slots, consecutive exposure of the same seller, and new-product boost values are changed in settings |
| A2-13 | As an administrator, I want to know when to add a language | The sign-up ratio by nationality is shown, and nationalities above 10% are highlighted |
| A2-14 | As an administrator, I want to check translation quality for a new language | Before launch, the screen text list for the new language is downloaded, and review results are uploaded |

### 3.4 Additional Features by Role

**Role-screen additional features**

| Role | Additional features |
|---|---|
| Consumer | Simple payment ×4 (KakaoPay, Naver Pay, Toss Pay, PayPal), virtual account, display of payment fee per method, last-used method selected by default |
| Consumer (order details) | Virtual account number, deadline, copy; deposit deadline notification; refund account registration |

<!-- section 3.5 begins on page 47 -->

### 3.5 Detailed Design

**3.5.1 Virtual Account**

A virtual account works as follows: PG issues an account for each order, and when a deposit arrives, PG notification automatically confirms the order. There is no step where a person confirms the deposit.

1. When the consumer selects a virtual account, PG issues an account dedicated to that order. The account accepts only the amount for that order.
2. The deposit deadline is 24 hours after issuance. A push and email notice is sent 3 hours before the deadline.
3. When a deposit arrives, the order is changed to payment-complete within 1 minute of receiving the PG notification, and the seller is notified.
4. If the amount differs, the deposit is rejected at the bank stage. Overpayments that PG could not reject are listed in the administrator's overpayment list, and the administrator processes the refund.
5. If the deadline passes, the order is cancelled automatically and inventory, coupons, and points are restored.
6. Refunds are sent to the consumer's registered account in the consumer's own name. The account is verified through account-holder lookup, and funds are deposited within 1 business day after refund confirmation.
7. If a refund transfer fails, the consumer is notified to re-register the account and the case is placed on the administrator list.

The virtual account payment fee is a fixed fee per transaction and is set on the administrator's payment-fee page.

**3.5.2 Simple Payment**

The payment screen changes the order of methods depending on the connecting country. Korean connections show simple payments first; overseas connections show PayPal and overseas cards first.

PayPal refunds show exchange-rate difference guidance, the same as for overseas card refunds (same wording as the overseas card refund guidance in 2.9).

If the consumer quits in the simple-payment app, they return to the payment screen and the cart is preserved.

**3.5.3 Seller Coupon**

There are two discount methods: fixed amount, and percentage (maximum discount amount required).

There are three issuance methods: product-detail download, automatic issuance on follow, and issuance to all followers.

One seller coupon and one KOVIL coupon can be used together in an order; points are used after them.

Coupons with a discount rate above 70% are placed on the administrator's review list.

The discount portion of a seller coupon is borne by the seller, and the sales commission is charged on the amount after the seller coupon is applied.

On cancellation or sold-out, coupons are returned; if the remaining period is shorter than 7 days, it is extended to 7 days (same as the MVP rule).

**3.5.4 Integrated Management Solution Channel Registration**

An integrated management solution is a tool that lets a seller register a product once and list it on multiple shopping sites simultaneously. When KOVIL is added to the solution's sales-channel list, suppliers using that solution can list products on KOVIL without additional work.

The purpose of this integration is supplier acquisition, not operational convenience.

| Method | Target | Refund |
|---|---|---|
| KakaoPay | Korean-resident consumers | Immediate cancellation of original method |
| Naver Pay | Korean-resident consumers | Immediate cancellation of original method |
| Toss Pay | Korean-resident consumers | Immediate cancellation of original method |
| PayPal | Overseas-resident consumers | Cancellation of original method; reflection depends on PayPal (usually within 5 business days) |

---

*End of pages 33–48 (source pages 33–48 of 62).*

---

<!-- pages 49-62 -->

# KOVIL Service Plan v2 (English Translation), Pages 49-62

*(Continued from p.48: the solution-integration section. Page 49 opens mid-sentence.)*

## Page 49

Kovil will provide a seller-facing Open API (product registration and modification, inventory, order collection, invoice transmission, cancellation and returns). Kovil will also partner with solution providers to add a Kovil channel to their solutions. Sellers obtain an API key for the solution from the seller center and enter it in the solution's shopping-mall account management. Open-marketplace platforms already integrate this way with Sabangnet, Playauto and others (see the Cashdeal integration guide and the Toss Shopping solution integration).

**Partnering order.** The first solution is the one named most often in the "integrated management solution in use" answer of the MVP onboarding application. The second is the next most named. Because solution providers have their own channel-addition schedules, partnership talks start during MVP development (Step 2).

**Onboarding procedure.** Sellers arriving through a solution also go through Kovil onboarding review (business documents, settlement account). No API key is issued before onboarding.

**Product handling.** Products arriving through a solution are auto-translated and image-translated like MVP products, then go live immediately and appear in the admin "products registered today" list. Products without a size chart are set to "in progress" and the seller is asked to complete them in the seller center.

**Synchronization.** Inventory syncs every 15 minutes. Orders sync immediately upon payment completion. Invoices sync every 15 minutes. Kovil is the source of truth for orders, payments and claims. The solution is the source of truth for basic product information, inventory and invoices.

**Errors and disconnection.** Errors are reported in the seller-center error list and by email. Errors persisting over 24 hours are added to the admin list. If a solution integration is disconnected, products and orders remain in Kovil and switch to manual management.

### 3.5.5 Learning-based recommendation

The fixed MVP weights (0.4 / 0.2 / 0.2 / 0.2) are replaced by a model trained on click, save-to-wishlist and purchase history. The model is retrained weekly.

The MVP diversity rules remain unchanged: 1 in every 5 feed items is an exploration slot; the same seller may appear at most 2 consecutive times and at most 4 times per 20 items; new products receive a 7-day boost; and a ceiling applies to the top 5% of popular products.

A new model runs a 2-week 50:50 experiment and is applied only if purchase conversion rate rises by 5% or more. If it does not rise, the existing model is kept and the experiment is repeated in the next training cycle.

Products that a user marks "Not interested," and products similar to them, have their exposure score lowered for 7 days.

### 3.5.6 Seller mobile app

Released for iOS and Android. Login uses the seller-center account with two-factor authentication (2FA).

Features: order push notifications, translated chat, invoice barcode entry, sold-out processing, return/exchange responses, settlement lookup, and simple product registration.

Simple product registration accepts only photos, product name, price, options and inventory. Detailed information and size charts are completed in the seller center. Until completed, the product is not shown as live and remains "in progress."

Coupon creation, solution integration and settlement account changes are available only in the seller center (PC).

## Page 50

### 3.5.7 Adding display languages

The admin console aggregates the share of sign-ups by nationality daily. When one nationality exceeds 10%, that language is included in the next quarter's launch.

A new language is launched together with: UI text, product translation, chat translation, and overseas-card refund guidance.

UI text is reviewed by a native speaker before launch.

### 3.6 Operational risks and responses

| Risk | Response |
|---|---|
| Missed PG notification after virtual account (가상계좌) deposit | Reconcile PG deposit records every 10 minutes; cases with missing notifications are automatically marked as payment complete. |
| Virtual account refund account misuse | Accept only accounts in the buyer's own name; verify via account-holder lookup. If the names differ, the account is not registered. |
| Excessive seller coupon discounts | Coupons with a discount rate above 70% are placed on the admin review list; the admin suspends them immediately. |
| Coupon stacking increases Kovil cost | An order may use at most 1 seller coupon and 1 Kovil coupon. The stacking rule is changeable via admin settings. |
| Inventory mismatch from solution integration errors | Inventory syncs every 15 minutes; errors trigger immediate alerts; errors exceeding 24 hours are assigned to an admin owner. Sold-out status caused by a mismatch follows the MVP sold-out rules (restoration of coupons/points, seller warning). |
| Learning-based recommendations concentrate on a few products | Keep the MVP diversity rules unchanged; apply only models with a confirmed conversion-rate improvement of 5% or more. |
| Translation quality for new languages | Launch UI text only after native-speaker review; admins correct sentences frequently reported in chat-translation reports. |
| Incorrect sold-out or invoice processing in the seller app | All seller-app changes are recorded in the seller-center history; the seller may reverse an invoice entry within 30 minutes of entry. |

## Page 51

## 4. Phase 3 model

### 4.1 Phase 3 scope and revenue logic

Phase 3 corresponds to Steps 8–9 of the execution plan in Section 5. The goal is to widen revenue sources beyond commission to advertising and live shopping, and to lower customer acquisition cost by having existing customers bring in friends.

Advertising fees are charged separately from the sales commission. Orders generated through advertising remain subject to the sales commission and payment fee.

The live commission rate is set by the admin; initially it equals the category commission rate.

Shared-reward costs are borne by Kovil.

### 4.2 Flow changes in Phase 3

**Consumers.** Sharing a product or an OOTD post creates a link containing the user's referral code. If a friend signs up through that link and confirms a first purchase within 30 days, the user receives 3,000P and the friend receives a first-purchase coupon. In the Live tab on the home screen, users can set reminders for scheduled broadcasts; they watch broadcasts with subtitles in their language and can ask questions. Products marked "Ad" appear in the feed and search, up to 1 in every 10 feed items.

**Sellers.** In the seller center, sellers choose the products to advertise, a daily budget and a maximum cost-per-click (CPC) bid; ads run immediately. For live shopping, sellers apply, are approved, then schedule the broadcast, stream from the seller app, and attach live-only coupons.

**Admins.** Admins review ads after the fact and suspend problematic ones. They automatically filter shared-reward abuse and then review suspicious cases. For live broadcasts, admins receive prohibited-word detection alerts and may force-end a broadcast if necessary.

### How each feature reaches revenue

| Feature | Target | Revenue mechanism |
|---|---|---|
| Product advertising (CPC) | Sellers and consumers | Sellers pay per click. This is a new revenue source. |
| Shared reward | Consumers | When a referred friend confirms a purchase, the referrer receives 3,000P. A cheaper customer-acquisition tool than advertising. |
| Live shopping | Sellers and consumers | Real-time subtitle translation broadcasts increase gross merchandise value (GMV); Kovil earns the live commission. |
| Personalization upgrade | Consumers and sellers | Per-user click and purchase probability prediction sorts recommendations and ads together, raising conversion and ad efficiency. |

## Page 52

### 4.3 Phase 3 user stories

Phase 3 user stories list only what is added on top of the MVP and Phase 2 stories. There are 18 consumer stories, 14 seller stories and 12 admin stories.

**Consumers**

**A. Shared reward**

Functions added per role in the Phase 3 model.

| ID | Story | Completion criteria |
|---|---|---|
| C3-01 | As a consumer, I want to share a product I like with a friend. | The Share button on the product detail page creates a link containing my referral code and sends it via messenger or SNS. |
| C3-02 | As a consumer, I want to share my OOTD post. | Referral links are created for OOTD posts in the same way. |
| C3-03 | As a friend who received a link, I want to view the product without the app. | The link opens the product page as a PWA, and the referral code is saved for 30 days. |
| C3-04 | As a friend who came through a link, I want the sign-up benefit. | Signing up with a referral code places a first-purchase 3,000 KRW coupon (for purchases of 30,000 KRW or more) in the coupon wallet. |

## Page 53

**B. Live shopping**

**C. Advertising**

| ID | Story | Completion criteria |
|---|---|---|
| C3-05 | As a referrer, I want a reward when a friend makes a purchase. | When my friend's first order is purchase-confirmed, 3,000P is credited and a push notification is sent. |
| C3-06 | As a referrer, I want to see my referral status. | My page shows counts of link visits, sign-ups, purchase confirmations pending, and payouts completed. |
| C3-07 | As a referrer, I want to know the reward cap. | Up to 10 people per month (30,000P) are paid; the remaining count for this month is shown. |
| C3-08 | As a referrer, I want to know why a reward was not paid. | Each unpaid case shows a reason (return, period exceeded, same device/payment method/shipping address). |
| C3-09 | As a consumer, I want to see scheduled live broadcasts. | The Live tab on the home screen separates upcoming, in-progress and replay broadcasts. |
| C3-10 | As a consumer, I want a notification when a live broadcast starts. | When a broadcast I subscribed to starts, a push notification is sent. |
| C3-11 | As a consumer who does not understand Korean, I want to follow the broadcast. | Real-time subtitles in my language appear during the broadcast. |
| C3-12 | As a consumer, I want to ask questions in my language during a broadcast. | My question is shown to the seller in Korean and to other viewers in their own languages. |
| C3-13 | As a consumer, I want to buy a product during a broadcast immediately. | From the product list on the broadcast screen, I choose options and add to cart or buy directly. |
| C3-14 | As a consumer, I want live-only discounts. | Live coupons usable only during the broadcast are applied automatically. |
| C3-15 | As a consumer in a different time zone, I want to watch past broadcasts. | Replays are kept for 90 days with subtitles. |
| C3-16 | As a consumer, I want to distinguish advertised products. | Advertised products in the feed and search carry an "Ad" label. |

## Page 54

**Consumers (continued)**

| ID | Story | Completion criteria |
|---|---|---|
| C3-17 | As a consumer, I want to know why an ad is shown to me. | Tapping "Why am I seeing this ad?" shows the reason in one line. |
| C3-18 | As a consumer, I want to turn off personalized ads. | When turned off in settings, only category-based ads are shown without behavioral information. |

**Sellers**

| ID | Story | Completion criteria |
|---|---|---|
| S3-01 | As a seller, I want to top up my ad balance. | Top-ups are made in units of 50,000 KRW in the seller center, and a tax invoice is issued. |
| S3-02 | As a seller, I want my ads to keep running even when my balance is zero. | If settlement deduction is enabled, any shortfall is deducted from the next settlement payment. |
| S3-03 | As a seller, I want to create an ad. | Choosing a product, daily budget (minimum 10,000 KRW) and maximum CPC bid (minimum 100 KRW) starts delivery immediately. |
| S3-04 | As a seller, I want to know an appropriate bid. | The average CPC of the past 7 days for each category is shown next to the input field. |
| S3-05 | As a seller, I want to see ad performance. | Impressions, clicks, CTR, amount spent, ad-driven orders, sales and return on ad spend (ROAS) are shown by day for each ad. |
| S3-06 | As a seller, I want to pause an ad or change its budget. | Changes take effect within 5 minutes. |
| S3-07 | As a seller, I do not want to pay for invalid clicks. | Clicks by the same user within 24 hours are not billed. |
| S3-08 | As a seller, I want to apply for live shopping. | Submitting a live application sends it to an admin for approval. |
| S3-09 | As a seller, I want to schedule a broadcast and link products. | I set the broadcast date and time, title, products for sale (up to 20), and a live coupon. |
| S3-10 | As a seller, I want to broadcast from my phone. | Streaming is done from the seller app; broadcasts last up to 2 hours. |
| S3-11 | As a seller, I want to read viewer questions in Korean during a broadcast. | Viewer questions are translated into Korean and shown in the seller app. |

## Page 55

**Sellers (continued)**

| ID | Story | Completion criteria |
|---|---|---|
| S3-12 | As a seller, I want to pin a product during a broadcast. | Tapping a product in the seller app pins it to the top of the viewer screen. |
| S3-13 | As a seller, I want to see live performance. | Viewer count, peak concurrent viewers, live orders and sales are shown after the broadcast. |
| S3-14 | As a seller, I want to know live sales settlement. | The settlement statement shows live sales and live commission separately. |

**Admins**

| ID | Story | Completion criteria |
|---|---|---|
| A3-01 | As an admin, I want to set the advertising ratio. | The feed ad cap (default 1 in 10 items) and search ad slots (default top 2) are changed in settings. |
| A3-02 | As an admin, I want to set the minimum ad bid. | The minimum bid per category is changed and applies from the next day. |
| A3-03 | As an admin, I want to stop a problematic ad. | Suspension is done per product in the ad list, and the reason is sent to the seller. |
| A3-04 | As an admin, I want to see ad revenue. | Daily ad revenue, clicks, average CPC and number of advertising sellers are shown. |
| A3-05 | As an admin, I want to filter out invalid clicks. | Repeated clicks and abnormal patterns are excluded automatically, and the number of excluded clicks is shown. |
| A3-06 | As an admin, I want to set shared-reward conditions. | Referrer reward, friend coupon, link validity period and monthly cap are changed in settings. |
| A3-07 | As an admin, I want to prevent reward abuse. | Cases where the device, payment method or shipping address match are automatically left unpaid and placed on the suspicious list. |
| A3-08 | As an admin, I want to recover improperly paid rewards. | Pressing "Recover" on a suspicious case deducts the points, and the account receives a warning. |
| A3-09 | As an admin, I want to approve live sellers. | Applications are approved or rejected from the live application list. |
| A3-10 | As an admin, I want to monitor ongoing broadcasts. | When a prohibited word is detected, an alert is sent and I can view the broadcast screen immediately. |

## Page 56

### 4.4 Additional functions by role

| ID | Story | Completion criteria |
|---|---|---|
| A3-11 | As an admin, I want to end a problematic broadcast. | Pressing "Force end" ends the broadcast, and the reason is sent to the seller. |
| A3-12 | As an admin, I want to set the live commission rate. | Live commission rates are changed per category and follow the same change rules as the payment fee. |

| Role | Screen | Additional functions |
|---|---|---|
| Consumer | Product detail, OOTD | Share referral link |
| Consumer | My page | Referral status, remaining rewards for this month, reasons for unpaid rewards |
| Consumer | Home Live tab | Upcoming / in progress / replay; "Ad" label in feed; "Why am I seeing this ad?" |
| Consumer | Live viewing | Real-time subtitles, translated chat, product list, direct purchase, live coupons |
| Consumer | Settings | Turn off personalized ads |
| Consumer | PWA | Referral link landing (referral code saved 30 days, linked on sign-up) |
| Seller | Seller center | Ad top-up and settlement deduction, create ads, ad reports, live application / scheduling / product linking, live report |
| Seller | Seller app | Live broadcasting, viewing questions (in Korean), pinning products |
| Seller | Settlement statement | Ad balance deduction, live sales and live commission |
| Admin | Ads | Ad ratio and minimum bid settings, ad suspension, ad revenue, invalid clicks |
| Admin | Rewards | Reward condition settings, abuse suspicion list, recovery |
| Admin | Live | Seller approval, prohibited-word alerts, forced end, live commission rate |
| Admin | Recommendation | Prediction model metrics (CTR, purchase conversion rate, ROAS) |

## Page 57

### 4.5 Detailed design

### 4.5.1 Product advertising (CPC)

Ads are billed per click (CPC). Display order is determined by a score equal to the bid multiplied by the expected click-through rate (the recommendation score), so an ad that does not match a user's taste does not rise to the top regardless of bid.

The new-product boost (7 days) and exploration slots (1 in 5 feed items) are maintained separately from ad slots, so new sellers who do not advertise are still shown.

#### Ad rules

| Item | Decision |
|---|---|
| Billing | Per click. The actual charge is the amount needed to beat the next-ranked ad plus 10 KRW, not exceeding the bid. |
| Minimum bid | 100 KRW per click (admin adjusts per category) |
| Daily budget | Minimum 10,000 KRW. Delivery stops for the day once the budget is spent. |
| Feed impression cap | 1 in 10 feed items. Ads from the same seller are not shown consecutively. |
| Search impressions | Top 2 slots of search results, then 1 every 20 results. |
| Same-user impressions | The same ad is shown to a given user at most 3 times per day. |
| Invalid clicks | If the same user clicks the same ad again within 24 hours, it is not billed. Abnormal patterns are excluded automatically. |
| Payment | Prepaid top-up in units of 50,000 KRW is the default. If settlement deduction is enabled, any shortfall is deducted from the next settlement. |
| Review | Only products currently on sale can be advertised. Ads run without prior review; admins suspend them after the fact. |
| Labeling | All ads carry an "Ad" label and a "Why am I seeing this ad?" link. |
| Personalized ads | Consent is obtained at sign-up. If turned off in settings, only category-based ads are shown. |

### 4.5.2 Shared reward

1. Sharing from a product detail page or OOTD post creates a link containing the referral code.
2. When a friend opens the link, the referral code is saved for 30 days. If the app is not installed, the link opens as a PWA.

## Page 58

3. If the friend signs up within 30 days, they receive a first-purchase 3,000 KRW coupon (for purchases of 30,000 KRW or more).
4. When the friend's first order is purchase-confirmed, the referrer receives 3,000P. No reward is paid if the order is returned.
5. Referrer rewards are capped at 10 people per month (30,000P).
6. If the referrer and friend share any of device, payment method or shipping address, no reward is paid and the case is placed on the suspicious list.

The reward amount, friend coupon, validity period and monthly cap are changeable via admin settings. Point rules (1P = 1 KRW, expire after 1 year, minimum use 1,000P) are the same as in the MVP.

### 4.5.3 Live shopping

For the first 3 months after launch, only 20 sellers selected by the admin may broadcast. After that, sellers who apply are approved by the admin.

Broadcasts are streamed from the seller app and last up to 2 hours. Up to 20 products may be offered per broadcast.

Consumers see real-time subtitles in their screen language, and chat is translated in both directions.

Live coupons are a type of seller coupon that applies automatically only during the broadcast. The seller bears the cost.

The live commission rate is set by the admin per category; initially it equals the category commission rate. Change rules follow those of the payment fee (decreases take effect immediately; increases are announced 30 days in advance).

When a prohibited term (e.g., exaggerated efficacy claims, false country-of-origin) is detected in subtitles, an alert is sent to the admin, who may force-end the broadcast.

Replays are kept with subtitles for 90 days. Original recordings for dispute handling are kept for 1 year.

### 4.5.4 Personalization upgrade

The Phase 2 learned weights are replaced by a per-user click and purchase probability prediction model. The recommendation feed and ad ranking use the same prediction score.

The MVP diversity rules (exploration slots, same-seller consecutive limits, new-product boost, popularity ceiling) remain unchanged.

As in Phase 2, the new model runs a 2-week 50:50 experiment and is applied if purchase conversion rate rises by 5% or more.

### 4.6 Operational risks and responses

| Risk | Response |
|---|---|
| Ads erode trust in recommendations | Cap at 1 in 10 feed items; ranking by bid × expected CTR; ad labeling and "why" explanation |
| Ad monopolization by large sellers | No consecutive ads from the same seller; new-product boost and exploration slots kept separate from ads |

## Page 59

| Risk | Response |
|---|---|
| Seller complaints about invalid clicks | Repeat clicks within 24 hours are not billed; abnormal patterns are excluded automatically; the number of exclusions is shown in the seller report |
| Share reward abuse | Paid after purchase confirmation; not paid if device, payment method or shipping address match; 10-person monthly cap; improperly paid rewards are recovered |
| Live costs exceed revenue | 3-month pilot with 20 sellers; live commission covers subtitle translation costs |
| False or exaggerated claims during live broadcasts | Prohibited-expression guidance before broadcast; alert on prohibited-word detection; forced termination; originals kept for 1 year |
| Privacy issues with personalized ads | Consent to use behavioral information at sign-up; can be turned off in settings; reflected in the privacy policy |

## Page 60

## 5. Step-by-step execution plan

Kovil proceeds by Step order, not by calendar. Each Step moves to the next once its exit condition is met. The longest external wait is the card-company review after the Toss Payments contract (up to 10–14 business days). Therefore, the minimum purchase path needed for review is built first and submitted for review, and the rest of the MVP is built during that period.

### 5.1 Steps at a glance

| Step | Model | Work | Exit condition | External schedule being waited on | Dev size (3 developers, estimate) |
|---|---|---|---|---|---|
| 0. Preparation | MVP | Business registration, mail-order business report (통신판매업 신고), drafting of terms of service, privacy policy and mail-order intermediary notice; Toss Payments consultation request (domestic cards and account transfer, overseas cards, payment agency) | Mail-order business report number issued | Without the report number, the KB Kookmin Card review cannot proceed | No development |
| 1. Review purchase path | MVP | Sign-up, minimal seller center (product registration), product detail, cart, checkout (test key), business information in footer, shipping and refund policy pages. Real product registration by the first seller. | Toss Payments contract completed and card-company review submitted | Card-company review, up to 10–14 business days | 3 weeks |
| 2. MVP main development | MVP | Translated chat and claims, product translation and size conversion, recommendations, community and points, full seller center, admin console (including payment fee page), PWA, payout and seller KYC integration. Seller pre-onboarding and start of solution partner talks. | Card-company review passed; MVP features complete | Solution partner talks, 8–10 weeks | Not legible in extracted text |
| 3. Launch | MVP | Switch to live keys; real-payment and cancellation tests per payment method (including overseas-card refund guidance); App Store submission; PWA made public first, then the app made public upon app approval. Apply for additional payment methods immediately after launch (easy pay, virtual account, PayPal). | MVP launched | App review; review of additional payment-method contracts | 2 weeks |
| 4. Supplier expansion | Phase 2 | Seller Open API; registration of the first integrated management solution channel; seller onboarding via the solution. Confirm a real seller's products transferred from the solution to Kovil, order collection and invoice retrieval. | Above confirmed end to end | Solution provider channel-addition schedule | 4–5 weeks |
| 5. Payment expansion | Phase 2 | Virtual account (PG automatic deposit confirmation); KakaoPay, Naver Pay, Toss Pay; PayPal; add methods to the payment fee page | Real payment and refund tests passed for each method | None (applied for in Step 3) | 3 weeks |
| 6. Seller operations | Phase 2 | Seller mobile app, seller coupons, second solution channel | Seller app store approval | App review | 6 weeks |
| 7. Data features | Phase 2 | Learning-based recommendation (2-week A/B test); addition of display languages | Decision on whether to apply the new recommendation model; new language launched | Native-speaker review, 4 weeks | Not legible in extracted text |
| 8. Ads and rewards | Phase 3 | CPC advertising, shared reward | Confirmation of ad execution, billing and invalid-click handling for real sellers | None | 6 weeks |
| 9. Live | Phase 3 | Live pilot (20 sellers, 3 months), then open full applications | End of 3-month pilot | Seller app update review | 8 weeks |

## Page 61

### 5.2 Reasons for this order

**The Toss review goes first.** It is the longest external wait, and passing it is required before receiving real payments. Step 1 narrows to a minimal screen set that satisfies only the review requirements, so the review is submitted as early as possible.

**Review waiting overlaps with development.** Step 2 starts right after the Step 1 submission, so the review period is used as development time.

**App review does not block launch.** Even if consumer-app review is delayed, the PWA is made public first, so sales can begin once the payment review passes.

**Additional payment methods are applied for right after launch.** Easy pay, virtual account and PayPal also require separate contracts and reviews, so they are applied for at the end of Step 3 and overlap with Step 4 development.

**The first Phase 2 task is solution channel registration.** It is the Phase 2 feature that brings in the most suppliers, and because partner talks begin in Step 2, development can start immediately.

**Data-dependent features come later.** Learning-based recommendation, advertising and live shopping need click and purchase records and visitors accumulated in earlier Steps to be effective.

### 5.3 Card-company review checklist for Step 1 completion

Checklist items required for card-company review:

- At least one product that can be bought immediately (not sold out or a sample); the product price matches the payment amount; images display correctly.
- Shipping and refund policies are published.
- Footer shows business registration number, trade name, address, representative (matching the business registration certificate), customer service contact and email, and the mail-order business report number.

## Page 62

Items continued:

- Because purchase is limited to members, submit a test account or a payment-route file for review.
- The payment window works in both test and live environments.
- Review products priced under 5,000,000 KRW (products at or above this amount require additional review, 3–4 business days).

*Sources: Toss Payments, card-company review pass checklist; Toss Payments, payment agency service basic policy; Toss Payments PayPal. Development sizes are estimates based on a service of the same scope; external review periods follow the sources above.*
