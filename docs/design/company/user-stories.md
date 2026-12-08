# Kovil MVP User Stories → Screen Mapping (English)

Translated from `user-stories.csv` (133 stories). Every row kept.

| Story ID | Story | Screen ID | Screen name |
|---|---|---|---|
| C-01 | View a product without installing via share link | c-pwa-product c-pwa-a2hs | Product opened from share link (mobile web) / Mobile web · Add to home screen guidance |
| C-02 | Device language set automatically; can be changed | c-lang-first c-lang-sheet c-settings | Language selection (first run) / Change language sheet / Language and style settings |
| C-03 | Guest browsing | c-pwa-product c-home-guest c-community-guest c-post-guest c-my-guest | Product opened from share link (mobile web) / Home (guest) / Community OOTD (guest) / Post detail (guest) / My page (guest) |
| C-04 | Guest taps buy, wishlist, chat or write → returns to the same place after login | c-login-sheet c-home-back c-cart-guest c-community-guest c-post-guest c-my-guest | Login sheet (guest taps buy, wishlist, chat or write) / Return to original screen after signup + cart merge / Cart (guest) / Community OOTD (guest) / Post detail (guest) / My page (guest) |
| C-05 | Guest cart merged into account on login | c-home-back c-cart c-cart-guest | Return to original screen after signup + cart merge / Cart (multiple sellers) / Cart (guest) |
| C-06 | Google, Apple or email signup | c-login-sheet c-email-signup c-login-email | Login sheet (guest taps buy, wishlist, chat or write) / Email signup / Email login |
| C-07 | Terms: required and optional separated, translation + original | c-terms c-terms-doc | Terms agreement / Full terms (translation + original) |
| C-08 | Signup blocked under 14 years old | c-age-block | Signup blocked for under 14 |
| C-09 | Email verification | c-email-signup c-email-inbox | Email signup / Verification email notice |
| C-10 | Email already registered another way | c-email-exists | Email already registered |
| C-11 | Password reset | c-login-email c-forgot | Email login / Password reset |
| C-12 | Style survey | c-quiz-1 c-quiz-2 c-quiz-3 c-quiz-4 | Style survey 1 · Style / Style survey 2 · Category / Style survey 3 · Usual size / Style survey 4 · Budget |
| C-13 | Survey completion coupon | c-quiz-done | Survey complete · First-purchase coupon |
| C-14 | Survey skipped → survey card on Home and My | c-home-skip c-home c-my | Survey skipped → Home / Home (member, recommended feed) / My page (member) |
| C-15 | Notification permission right after first order | c-order-done c-push-permission c-pwa-a2hs | Payment complete / Notification permission request (right after first order) / Mobile web · Add to home screen guidance |
| C-16 | Recommended feed | c-home-guest c-home | Home (guest) / Home (member, recommended feed) |
| C-17 | Exploration tile | c-home | Home (member, recommended feed) |
| C-18 | English and Korean search, typo correction | c-search c-search-results | Search (before typing) / Search results (typo correction · filters) |
| C-19 | Filters | c-category-list c-search-results c-filter-sheet | Category product list + sort / Search results (typo correction · filters) / Filter sheet |
| C-20 | No search results → similar products, ask community | c-search-empty c-write-question | No search results / Write question |
| C-21 | Wishlist, wishlist discount alert | c-wishlist c-wishlist-empty c-product-soldout c-notif | Wishlist / Wishlist (empty state) / Product detail · All options sold out / Notification inbox |
| C-22 | Category main/sub, sorting | c-category c-category-list c-sort-sheet | Categories / Category product list + sort / Sort sheet |
| C-23 | Translated details, switch to original | c-product c-product-original | Product detail · Details / Product detail · Korean original view |
| C-24 | Detail image translation, switch to original image | c-product c-product-original | Product detail · Details / Product detail · Korean original view |
| C-25 | Size for my country + actual measurements, for reference | c-quiz-3 c-product c-product-size c-option | Style survey 3 · Usual size / Product detail · Details / Product detail · Size / Option selection sheet |
| C-26 | Color name in my language + color dot | c-product c-product-beauty c-option | Product detail · Details / Product detail · Cosmetics (full ingredients) / Option selection sheet |
| C-27 | Cosmetics full ingredients translated + original | c-product-beauty | Product detail · Cosmetics (full ingredients) |
| C-28 | Tagged OOTD and reviews | c-product-reviews c-product-ootd c-post-guest c-post | Product detail · Reviews / Product detail · OOTD / Post detail (guest) / Post detail (OOTD) |
| C-29 | Sold-out options cannot be selected | c-option c-product-soldout c-cart-option | Option selection sheet / Product detail · All options sold out / Cart option change sheet |
| C-30 | Share link | c-pwa-product c-share c-share-done | Product opened from share link (mobile web) / Share / Link copied |
| C-31 | Ask seller (chat from product card) | c-claim-chat c-chat-list c-chat-empty c-chat-room | Claim chat starts (summary card) / Chat list / Chat list (empty state) / Inquiry chat room (translated) |
| C-32 | Translate seller reply, view original | c-claim-approved c-chat-list c-chat-room c-chat-original | Seller approved · How to send the return / Chat list / Inquiry chat room (translated) / View original message |
| C-33 | Photo attachment | c-claim-4 c-chat-room c-chat-photo | Claim questionnaire 4 · Photos (required for defect or wrong item) / Inquiry chat room (translated) / Photo attachment sheet |
| C-34 | No reply for 24 hours → Kovil contacts | c-claim-admin c-chat-delayed | Kovil admin joins / Seller no response for 24 hours |
| C-35 | Pay for multiple sellers at once | c-cart-added c-cart c-cart-option c-cart-empty c-checkout-multi | Added to cart / Cart (multiple sellers) / Cart option change sheet / Cart (empty state) / Checkout (multiple sellers at once) |
| C-36 | Overseas or Korean address search | c-checkout c-address-list c-address-search c-address-form | Checkout (overseas card selected) / Shipping address selection · list / Address search (English or Korean) / Recipient and detail address input (with errors) |
| C-37 | English name, Korean mobile number required | c-checkout c-address-form | Checkout (overseas card selected) / Recipient and detail address input (with errors) |
| C-38 | Largest-discount coupon auto-selected | c-coupon-get c-checkout c-coupon-sheet | Get product coupon / Checkout (overseas card selected) / Coupon selection sheet |
| C-39 | Points usable from 1,000P | c-checkout c-checkout-points c-checkout-pts-applied | Checkout (overseas card selected) / Checkout · Points input (with errors) / Checkout · Points applied |
| C-40 | Final amount summary | c-checkout c-checkout-multi c-checkout-pts-applied | Checkout (overseas card selected) / Checkout (multiple sellers at once) / Checkout · Points applied |
| C-41 | Overseas card KRW payment, 3DS, refund notice | c-product c-checkout c-pay-3ds | Product detail · Details / Checkout (overseas card selected) / Overseas card payment window · 3DS verification |
| C-42 | Korean card or bank transfer, English identity verification guidance | c-checkout-kr c-checkout-bank c-kr-guide c-kr-pg | Checkout (Korean card selected) / Checkout (bank transfer selected) / English guide for Korean payment identity verification / Korean PG verification window + English help |
| C-43 | Overseas card approval failure reason and alternatives | c-pay-fail | Overseas card approval failed |
| C-44 | Continue after leaving mid-payment | c-checkout-resume | Reopen after leaving mid-payment |
| C-45 | Payment complete screen, push, email | c-order-done c-email-receipt | Payment complete / Email receipt |
| C-46 | Instant cancel right after payment | c-order-paid c-cancel-sheet c-cancel-done | Order detail · Paid (instant cancel possible) / Instant cancel confirmation / Cancel complete · Overseas card refund notice |
| C-47 | Cancel request after preparation starts | c-order-preparing c-cancel-requested | Order detail · Preparing (cancel request) / Cancel request sent / seller response |
| C-48 | Shipping notice, tracking lookup | c-order-shipped c-tracking c-exchange-shipped c-notif | Order detail · Shipped / Shipment tracking / Exchange item shipped / Notification inbox |
| C-49 | Shipping delay notice, chat | c-order-delayed c-notif | Shipping delay notice / Notification inbox |
| C-50 | Sold-out immediate refund, coupon and point restoration, recommendations | c-order-soldout c-notif | Sold-out cancel · Immediate refund / Notification inbox |
| C-51 | Overseas card refund time, period, certificate | c-cancel-done c-refund-missing c-order-soldout | Cancel complete · Overseas card refund notice / Refund not showing (third-stage notice) / Sold-out cancel · Immediate refund |
| C-52 | Delivered, purchase confirmation | c-order-delivered c-confirm-sheet c-notif | Order detail · Delivered (purchase confirmation) / Purchase confirmation → review points guidance / Notification inbox |
| C-53 | Auto-confirmed after 7 days | c-order-delivered | Order detail · Delivered (purchase confirmation) |
| C-54 | Exchange questionnaire → chat | c-claim-1 c-claim-2 c-claim-3 c-claim-5 c-claim-chat | Claim questionnaire 1 · Select product / Claim questionnaire 2 · Type / Claim questionnaire 3 · Reason + cost responsibility / Claim questionnaire 5 · Desired resolution / Claim chat starts (summary card) |
| C-55 | Change-of-mind return, buyer pays shipping | c-claim-1 c-claim-2 c-claim-3 | Claim questionnaire 1 · Select product / Claim questionnaire 2 · Type / Claim questionnaire 3 · Reason + cost responsibility |
| C-56 | Defect or wrong item: photos required, seller pays | c-claim-1 c-claim-3 c-claim-4 | Claim questionnaire 1 · Select product / Claim questionnaire 3 · Reason + cost responsibility / Claim questionnaire 4 · Photos (required for defect or wrong item) |
| C-57 | Return address and method in my language | c-claim-approved c-exchange-shipped | Seller approved · How to send the return / Exchange item shipped |
| C-58 | Seller rejects → request help from Kovil | c-claim-rejected c-claim-admin | Seller rejected → request help from Kovil / Kovil admin joins |
| C-59 | Refund complete notice | c-cancel-done c-refund-done c-notif | Cancel complete · Overseas card refund notice / Refund complete notice / Notification inbox |
| C-60 | Review write → points | c-product-reviews c-confirm-sheet c-community-reviews c-review-write c-review-done | Product detail · Reviews / Purchase confirmation → review points guidance / Community reviews tab / Write review / Review posted |
| C-61 | OOTD + tag purchased product → points | c-community c-post c-write-ootd c-tag-picker c-post-done | Community OOTD feed / Post detail (OOTD) / Write OOTD / Choose product tags / OOTD posted · points earned |
| C-62 | Daily comment points limit | c-post c-comment-points c-post-q | Post detail (OOTD) / Comment → points (daily limit) / Question post detail (auto-translated answers) |
| C-63 | Likes and saves | c-community c-post | Community OOTD feed / Post detail (OOTD) |
| C-64 | Question posts, answers in other languages | c-community-q c-post-q c-write-question | Community questions tab / Question post detail (auto-translated answers) / Write question |
| C-65 | Report and block | c-report-sheet | Report · block sheet |
| C-66 | Edit or delete my posts, points reclaimed | c-my-posts c-delete-post | My posts (edit · delete) / Delete post confirmation (points reclaimed) |
| C-67 | Order history status filter | c-orders c-orders-empty c-order-paid c-my | Order history (status filter) / Order history (empty state) / Order detail · Paid (instant cancel possible) / My page (member) |
| C-68 | Point balance, history, expiry | c-my c-points | My page (member) / Points |
| C-69 | Coupon wallet, expiring soon | c-my c-coupons | My page (member) / Coupon wallet |
| C-70 | Address list, default address | c-address-list c-my | Shipping address selection · list / My page (member) |
| C-71 | Individual notification settings | c-my c-notif-settings | My page (member) / Notification settings |
| C-72 | Language and style change | c-lang-sheet c-my c-settings | Change language sheet / My page (member) / Language and style settings |
| C-73 | View and edit personal info | c-my c-account | My page (member) / Account · personal info |
| C-74 | Withdrawal (blocked during orders, expiry notice) | c-my c-account c-withdraw-blocked c-withdraw | My page (member) / Account · personal info / Withdrawal not allowed (orders in progress) / Withdrawal confirmation |
| S-01 | Seller application | s-apply s-apply-done | Seller application form / Application complete · Under review |
| S-02 | Rejected for missing documents → reapply | s-apply-rejected | Rejected for missing documents → reapply |
| S-03 | Approved → agree to terms → first login | s-approved | Approved · First login after agreeing to seller terms |
| S-04 | Staff invitation and permissions | s-staff | Staff invitation · permissions |
| S-05 | Store settings | s-store | Store settings |
| S-06 | Register product in Korean, auto-translation | s-reg-1 s-reg-5 | Product registration 1 · Basic info (Korean only) / Product registration 5 · Translation preview · edit product name |
| S-07 | Korean size → conversion preview, measurements required | s-reg-2 s-reg-3 | Product registration 2 · Korean size → conversion preview · standard colors / Product registration 3 · Measurements (required, error state) |
| S-08 | Standard colors, free color name linked | s-reg-2 | Product registration 2 · Korean size → conversion preview · standard colors |
| S-09 | Edit translated product name | s-reg-5 | Product registration 5 · Translation preview · edit product name |
| S-10 | Image original and translation side by side, re-translate | s-reg-4 | Product registration 4 · Image original / translation side by side |
| S-11 | Display info | s-reg-6 | Product registration 6 · Display info |
| S-12 | Cosmetics required fields | s-reg-done s-reg-cosmetic | Registration result (auto-check passed / failed) / Cosmetics required fields (registration blocked if empty) |
| S-13 | Immediate exposure after automatic check passes | s-reg-done | Registration result (auto-check passed / failed) |
| S-14 | Admin deletion reason, re-registration | s-alimtalk s-deleted | AlimTalk (new order · deadline · deletion) / Product deleted by admin · reason |
| S-15 | Edit stock and price directly, stop selling | s-products | Product list (edit stock and price directly) |
| S-16 | Time-limited discount | s-products s-discount | Product list (edit stock and price directly) / Time-limited discount settings |
| S-17 | Today's tasks | s-today s-today-mobile | Today's tasks (home screen) / Today's tasks (mobile browser) |
| S-18 | New order AlimTalk | s-today s-alimtalk s-orders | Today's tasks (home screen) / AlimTalk (new order · deadline · deletion) / Order list · Order confirmation |
| S-19 | Order confirmation → preparing | s-orders | Order list · Order confirmation |
| S-20 | Tracking number entry, bulk Excel | s-invoice | Tracking number entry · bulk Excel |
| S-21 | Invalid tracking number rejected | s-invoice-error | Invalid tracking number rejected |
| S-22 | Deadline approaching or exceeded | s-today s-alimtalk | Today's tasks (home screen) / AlimTalk (new order · deadline · deletion) |
| S-23 | Sold-out cancel | s-soldout | Sold-out cancel |
| S-24 | Handle buyer cancel request | s-cancel-req | Handle buyer cancel request |
| S-25 | Chat translated into Korean | s-chat | Inquiry chat (reply in Korean) |
| S-26 | Frequently used replies | s-chat | Inquiry chat (reply in Korean) |
| S-27 | Claim summary card | s-claim | Claim summary card · approve / reject |
| S-28 | Claim approve or reject (reason required) | s-claim s-claim-reject s-claim-approve | Claim summary card · approve / reject / Reject claim (reason required) / Claim approved → awaiting return |
| S-29 | Return confirmed → refund or exchange tracking | s-claim-approve s-return-confirm | Claim approved → awaiting return / Return confirmed → refund / exchange tracking |
| S-30 | Admin joins chat | s-alimtalk s-admin-joined | AlimTalk (new order · deadline · deletion) / Admin joins the chat |
| S-31 | Warnings, exposure limited after 3 cumulative | s-today s-notices | Today's tasks (home screen) / Notices · fee change notice · warning history |
| S-32 | Sales graph | s-sales | Sales graph |
| S-33 | Settlement scheduled and completed, per-order fees | s-settle | Settlement (scheduled · completed, per-order fees) |
| S-34 | Fee change notice 30 days in advance | s-notices | Notices · fee change notice · warning history |
| S-35 | Leave the platform | s-withdraw | Request to leave the platform |
| A-01 | Admin permissions, two-factor authentication, history | a-login a-admins | Admin login · two-factor authentication / Admin accounts · permissions |
| A-02 | Onboarding review: approve or reject | a-sellers a-seller-reject | Seller list · onboarding review / Onboarding rejection (reason required) |
| A-03 | Seller contact | a-seller-detail | Seller detail (contact · quality metrics · sanctions) |
| A-04 | Seller quality metrics and sanctions | a-sellers a-seller-detail a-seller-sanction | Seller list · onboarding review / Seller detail (contact · quality metrics · sanctions) / Seller sanction confirmation modal |
| A-05 | Products registered today | a-dash a-today | Dashboard / Products registered today (review) |
| A-06 | Product deletion (reason) | a-today a-delete | Products registered today (review) / Product deletion (reason selectable) |
| A-07 | Reported products | a-reported | Products reported by consumers |
| A-08 | Sales commission rates by category | a-fee | Sales commission (rates by category) |
| A-09 | Payment commission rates by payment method | a-payfee | Payment commission (rates by payment method) |
| A-10 | Rate change notice and history | a-fee a-fee-confirm a-payfee | Sales commission (rates by category) / Rate change save confirmation · automatic notice / Payment commission (rates by payment method) |
| A-11 | Coupon creation | a-coupons | Coupon creation · status |
| A-12 | Point policy | a-points | Point policy · per-member history · reclaim |
| A-13 | Point reclaim | a-points a-points-reclaim a-community | Point policy · per-member history · reclaim / Manual point reclaim (improper earning) / Community reports · sanctions |
| A-14 | Four tracking anomaly types | a-dash a-invoice | Dashboard / Order and tracking monitoring (4 anomaly types) |
| A-15 | Seller unresponsive chats | a-dash a-chats a-claim | Dashboard / Seller unresponsive chats (overdue) / Help-request claim mediation · forced refund |
| A-16 | Help-request claim mediation and forced refund | a-dash a-claim a-force-refund a-refunds | Dashboard / Help-request claim mediation · forced refund / Forced refund request (awaiting finance approval) / Refund history · resend cancellation certificate · forced refund approval |
| A-17 | Order search | a-invoice a-order-search | Order and tracking monitoring (4 anomaly types) / Order search · detail |
| A-18 | Overseas card refund lookup, certificate resend | a-order-search a-refunds | Order search · detail / Refund history · resend cancellation certificate · forced refund approval |
| A-19 | Weekly settlement | a-settle | Weekly settlement statement creation · payout |
| A-20 | Reported posts, user sanctions | a-community | Community reports · sanctions |
| A-21 | Operator account seed posts, pinning | a-seed | Operator account seed posts · pin |
| A-22 | Member search, personal info masking, view log | a-members a-member-reveal | Member search (personal info masked) / Enter reason to reveal personal info |
| A-23 | Consumer and seller notices | a-notices | Write notice (consumer auto-translated / seller) |
| A-24 | Recommendation weights | a-reco | Recommendation settings (weights · exploration tiles) |
