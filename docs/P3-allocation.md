# P3 Commerce core · build allocation

Binding inputs: `00-decisions.md` (ADR-004, 007, 031, 032, 034, 041), `03-architecture.md` §9.3–9.4 (cart, orders, payments), §10.6–10.7 (idempotency, webhooks), §11.5–11.7 (events, outbox, checkout saga), `05-roadmap.md` P3 exit (confirm amount check, webhook replay tests, stock reservation TTL 15 min), `backlog.yaml` E05, E06, E11. Contract: `packages/api/openapi.yaml` v0.3.0 (P3 paths below). Owned by the other workflow and not touched here: ads, content, address, integration.juso, V20–V22, `.github/workflows`, `e2e/`, `load/`, `security/`, `mocks/`.

## 1. Contract surface (openapi.yaml)

| Area | Operations (operationId) | Auth / x-permission | Idempotency-Key |
|---|---|---|---|
| Cart | `getCart`, `setCartItemQty` (PUT `/v1/cart/items/{skuId}`), `removeCartItem` | self (CUSTOMER) | no (PUT is idempotent) |
| Checkout | `createOrderFromCart` (POST `/v1/orders`, 201 `CheckoutOrder` with `toss` client params) | self | required |
| Orders | `listMyOrders`, `getMyOrder`, `cancelMyOrder` (POST `/v1/orders/{id}/cancel`) | self, own rows | cancel: required |
| Payments | `confirmPayment` (POST `/v1/payments/confirm`), `handleTossFailRedirect` (GET `/v1/payments/fail`, 302) | self / public, state-checked by Toss re-fetch | confirm: required |
| Webhook | `receiveTossWebhook` (POST `/v1/webhooks/toss`) | none, `tosspayments-webhook-signature` verified | n/a |
| Seller orders | `listMySellerOrders`, `markSellerOrderPreparing`, `markSellerOrderShipped` (carrierCode, trackingNo) | `seller:order:read` / `seller:order:write`, own rows | no |
| Admin orders | `listAdminOrders` (status, orderNo filter; buyer as id only) | `order:read` (STAFF+) | n/a |
| Notify and consent | `getNotificationPreferences`, `updateNotificationPreferences`, `listMyConsents`, `setMarketingConsent` (PUT `/v1/me/consents/marketing`) | self | no |

Every operation has an operationId and sits under `/v1/`. Every operation declares `x-permission` or `security: []` (webhook and fail redirect only). New components: `OrderStatus`, `SellerOrderStatus`, `Cart*`, `CheckoutOrder`, `TossClientParams`, `Order*`, `SellerOrder*`, `Shipment*`, `PaymentConfirm*`, `TossWebhook`, `AdminOrder*`, `NotifyChannels`, `NotificationPreferences*`, `Consent*`, `MarketingConsentUpdate`, params `SkuId`, `IdempotencyKeyRequired`.

## 2. Migrations (Flyway, `backend/kovil-app/src/main/resources/db/migration`)

Existing: V1–V9 (P1 and baseline), V20–V22 (other workflow). P3 takes V10–V13. Every migration starts with `SET lock_timeout = '3s'`.

| Migration | Owner | Content |
|---|---|---|
| `V10__cart_inventory.sql` | Builder A | `cart` (uuid PK, user_id, unique per user). `cart_item` (cart_id, sku_id → `product_variant.id`, qty 1–99, unique (cart_id, sku_id)). `inventory_level` (sku_id, location, on_hand ≥ 0, reserved ≥ 0, check reserved ≤ on_hand; seeded from `product_variant.stock`). `stock_reservation` (uuid, order_id, sku_id, qty, state HELD/COMMITTED/RELEASED, expires_at; index (state, expires_at) for the 15-min expiry worker). `processed_message` (consumer, message_id PK) for consumer idempotency (§11.6). |
| `V11__orders.sql` | Builder A | Rename legacy V2 `orders`, `order_items`, `payments` to `*_legacy` (FKs follow). New `orders` (uuid PK = UUIDv7 = Toss orderId, buyer_id, order_no unique `KV-YYYYMMDD-seq`, status CREATED/PAID/PARTIAL/CANCELLED/FAILED, items/discount/shipping/total KRW with check total = items − discount + shipping, currency 'KRW', address_id (sealed address row, V22; no plaintext snapshot), reservation_expires_at, paid_at, cancelled_at, version for optimistic lock). `seller_orders` (order_id, seller_id, unique (order_id, seller_id), subtotal, fee default 0, payable check = subtotal − fee, status, carrier_code, tracking_no, shipped_at, delivered_at, confirmed_at, release_at, fee_policy_id null until P4). `order_lines` (seller_order_id, sku_id, title snapshot, qty, unit and line KRW). `checkout_saga_step` (append-only audit of S1–S7). |
| `V12__payments_idempotency.sql` | Builder B | `payment_intent` (uuid = Toss Idempotency-Key, order_id, amount_krw, state CREATED/CONFIRMING/CONFIRMED/FAILED/EXPIRED, toss_payment_key unique null, expires_at). `payment` (intent_id, amount_krw, method CARD/EASY_PAY/VBANK, is_domestic_card, status, approved_at; deferred trigger amount = intent amount, §9.4). `webhook_inbox` (provider, dedupe_key, raw_body bytea, signature_ok, received_at, processed_at; unique (provider, dedupe_key); 90-day retention, §10.7). `idempotency_key` (principal_id, key PK pair, request_hash, status IN_PROGRESS/DONE, response_status, response_body jsonb, expires_at = created + 30 d; ≥15 d required). Refund tables deferred to P5 (F06-03 partial). |
| `V13__notify.sql` | Builder C | `notification_preference` (user_id PK, service and marketing channel booleans; marketing defaults false, SMS for marketing opt-in only). `notify_message` (uuid, user_id, channel PUSH/SMS/EMAIL/INAPP, category SERVICE/MARKETING, template_key, locale, status QUEUED/SENT/DELIVERED/FAILED/DLQ, attempts, next_attempt_at, provider_message_id; retry 6 then DLQ, §10.7). Partial unique index on `consent (user_id, kind)` WHERE `withdrawn_at IS NULL` for MARKETING (table from V7). SOLAPI delivery reports reuse `webhook_inbox` with provider = SOLAPI. |

Legacy conflicts (blocking for Builder A, decide before V11 runs): V2 `orders`/`order_items`/`payments` use BIGINT PKs, which ADR-003 and §9.8 do not allow. V5 `notify_outbox` is an older channel outbox that V13 does not touch until Builder C confirms it is unused. Option chosen: rename and keep for one release, drop in P5 after a zero-row check.

## 3. Package ownership (Spring Modulith, `com.kovil.*`)

| Builder | Packages | Scope |
|---|---|---|
| **A: cart + order** (one builder) | `cart`, `order` | V10, V11. Cart service (per-seller grouping, identity block from `seller`). Checkout saga S1–S7 (`order` orchestrates). Stock reservation TTL 15 min and expiry worker. Endpoints: cart, checkout, orders, cancel, seller orders, admin orders list. Coupon hook stub (F05-04) returns no discount. |
| **B: payment + integration.toss** (one builder) | `payment`, `integration.toss` | V12. Confirm path with amount check before Toss call and no DB tx open during the call. Fail redirect re-fetch. Webhook: signature verify, raw store, 200 within 10 s, async process, re-fetch by orderId, replay tests. Toss client adapter (test keys from env only). Owns `shared.idempotency` (new package, the only P3 touch to committed P1 code, documented here). |
| **C: notify + integration.solapi** (one builder) | `notify`, `integration.solapi` | V13. Consent registry (marketing separate from service, owns `/v1/me/consents*` and notification preferences). Quiet hours 21:00–08:00 for ad-type messages (Assumption, verify). Channels: SOLAPI SMS/알림톡 (OTP and push-undeliverable fallback only), SES email (adapter port), Expo Push, in-app inbox. Templates versioned per locale. Unsubscribe on ads. Consent writes go through `user`'s `consent` table via a port (minimal hook). |
| **D: apps** | `apps/customer`, console app | Customer checkout (cart, address pick, Toss SDK `requestPayment` with `toss` params, success/fail handling), orders list and detail, cancel, notification settings. Seller area `(seller)/orders` (list, preparing, shipped form with carrier and tracking). Console orders list (STAFF). Client calls the generated types from `packages/api`. |

Dependency rules (§11.3): `order` calls `payment` and `cart` through their public API packages only. `payment` never imports `order` internals. `notify` consumes events and never calls back synchronously.

## 4. Events (outbox via Modulith, envelope per §11.5)

| Event | Producer | Consumers | Notes |
|---|---|---|---|
| `OrderPlaced` | order | inventory (reservation check), payment (intent), analytics | Emitted at checkout creation (S1–S3 done) |
| `PaymentConfirmed` | payment | order (→ PAID), settlement (journal, P4), notify | After successful DB write (S6) |
| `PaymentFailed` | payment | order (→ FAILED), inventory (release) | Only after Toss re-fetch or intent expiry |
| `OrderCancelled` | order | inventory (release), payment (full Toss cancel), notify | Pre-shipment only |
| `OrderShipped` | order | notify | Emitted by seller shipment POST |

Also used (from §11.5): `OrderPaid` (inventory commit, notify seller). Consumers are idempotent via `processed_message`; no ordering assumed.

## 5. Decisions and open items

1. Order id equals the Toss orderId (UUIDv7, 36 chars, within `[A-Za-z0-9_-]{6,64}`). Chosen to keep one identifier.
2. `SellerOrderStatus` adds PREPARING and CANCELLED beyond §9.4 (the seller "mark preparing" step needs it). Add to 03 §9.4 in the next doc pass.
3. Toss return is a browser GET to `failUrl` (also used for buyer cancel, code PAY_PROCESS_CANCELED). No separate cancel endpoint. UNVERIFIED against Toss docs.
4. Webhook signature header name `tosspayments-webhook-signature` and dedupe header are UNVERIFIED (03 §10.7, C4). Spike in P3; fallback dedupe key `paymentKey + status + timestamp`.
5. Guest cart (§10.12 anon token) deferred: P3 cart is authenticated only.
6. Refund endpoints (`/v1/payments/{id}/refunds`) deferred to P5. Cancel in P3 is full-amount only.
7. Coupon/promo hook (F05-04) is a stub returning zero discount.
8. `customerKey` format for Toss is UNVERIFIED.
9. Pre-existing gap: `packages/api/test/openapi.test.mjs` asserts `components.headers.IdempotencyKey`, which the P1 file keeps under `components.parameters`. Not changed here. Fix in the test or in the contract.
10. Carrier code registry (for `ShipmentRequest.carrierCode`) is an open owner item.
11. Customer checkout needs the address module's `addressId` (other workflow); this file references it as a plain Id.

## 6. Verification

- `packages/api/openapi.yaml` parses (PyYAML safe_load). 61 paths, 69 operations, all operationIds unique, all paths under `/v1/`, every `$ref` resolves (checked by script).
- `openapi.test.mjs` not run (no `node_modules`, no install per task). Item 9 above.
- Docker daemon down; no Testcontainers run. Migrations not executed.

## 7. Builder D status (apps)

- Customer: `src/api/commerce.ts` (P3 paths, Idempotency-Key on checkout, confirm, cancel), `src/api/commerceTypes.ts`. Cart is server-backed for signed-in users (`CartProvider`, `src/cart/serverCart.ts`). Checkout (`app/(shop)/checkout.tsx`, address placeholder, disabled until P3 address picker), Toss success/fail routes (`app/(shop)/checkout/{success,fail}.tsx`), orders list/detail with cancel, seller orders with preparing and shipped (`app/(seller)/orders`).
- Web Toss: `src/payment/toss.ts` loads `https://js.tosspayments.com/v2/standard` by script tag (no npm dependency, UNVERIFIED against Toss docs).
- Native Toss WebView flow: NOT built. `react-native-webview` is not installed. Native throws `NATIVE_UNSUPPORTED`, UI shows `order.nativePaymentPending`.
- Console: `screens/Orders.tsx` reads `/v1/admin/orders` (AdminOrderItem). No status filter yet.
- Not built: notification-preference and marketing-consent screens (API functions exist in `commerce.ts`), orders cursor paging.
- Verification: pure logic smoke-run with Node type stripping (cart math, server cart mapping, cancel rules, shipment validation, redirect parsing). Vitest and typecheck not run (no `node_modules`). `scripts/check-i18n.mjs` passes.

## 7. Builder C status (notify + integration.solapi)

- Shipped: `V13__notify.sql`; `com.kovil.notify` (api: `NotifyApi`, `DeliveryGateway`, `NotifyController`; internal: dispatcher, channel chain, quiet hours, templates ko/en with en fallback, consent registry, preferences); `com.kovil.integration.solapi.internal.SolapiSmsGateway` (HMAC header, UNVERIFIED); SES (`SesEmailGateway`, AWS SDK v2 `sesv2` 2.31.0, unverified pin) and Expo (`ExpoPushGateway`).
- Not wired: order/payment events (`OrderPlaced`, `PaymentConfirmed`, `OrderShipped`) have no published types yet; call `NotifyApi.enqueue` from their listeners when those land. Auth OTP: `auth.internal.OtpSender` is package-private, so an adapter needs `OtpSender`/`OtpChannel` made public (auth edit, not done).
- Push: no device-token registry in contract, so PUSH resolves to no address and falls through to SMS/email.
- Local: `kovil.integration.solapi.base-url` may point at WireMock (8089); existing `mocks/wiremock/mappings/solapi.json` covers `/messages/v4/send`, left untouched.
- Consent history gained `channel` (WEB/APP/API) in V13 and in `openapi.yaml`.

## 7. Builder B status (payment, integration.toss, shared.idempotency)

- Shipped: V12 (`payment_intent`, `payment` with deferred amount trigger, `webhook_inbox`, `idempotency_key`, `payment:confirm` seed); `com.kovil.shared.idempotency`; `com.kovil.payment` (`api`: controllers, `PaymentApi`, `PaymentGateway` port, events, DTOs; `internal`: transitions, confirm, reconcile, webhook); `com.kovil.integration.toss` (RestClient-free `SimpleClientHttpRequestFactory` adapter, timeouts 3 s/10 s, Basic auth from env).
- Minimal hooks in committed P1 code: `auth/internal/SecurityConfig` permits `POST /v1/webhooks/toss` and `GET /v1/payments/fail`; `shared/web/ErrorCode` gains `IDEMPOTENCY_KEY_REUSED`, `IDEMPOTENCY_IN_PROGRESS`.
- Order-facing contract (builder A calls, no event class needed from payment): `PaymentApi.openIntent(orderId, buyerId, amountKrw)` at checkout (replaces the OrderPlaced listener, which needs the order event type); `PaymentApi.cancelForOrder(orderId, reason)` on cancel (replaces the OrderCancelled listener). Both must run inside builder A's transaction for openIntent.
- Confirm: amount compared to intent before any Toss call (mismatch → 422 + audit `payment.amount_mismatch`); intent CREATED→CONFIRMING claimed in a short tx; Toss call outside any tx; Toss 4xx → FAILED + `PaymentFailed`; timeout/5xx → stays CONFIRMING (502), resolved by webhook or fail redirect re-fetch.
- Webhook: signature check (UNVERIFIED HMAC-SHA256 base64 scheme) → `webhook_inbox` claim keyed `paymentKey|status|createdAt` → Toss re-fetch by paymentKey → guarded state change. Replays are no-ops (`WebhookInboxRepository.claim` returns false only for finished rows).
- Refund: full cancel via Toss with `payment.id` as Idempotency-Key; partial/refund tables deferred to P5.
- Open: Toss header name, dedupe header, customerKey format, Korean method labels (mapped in `TossPayloadMapper`) all UNVERIFIED. Intent expiry worker (15 min) not built; `idempotency_key` cleanup job not built.
- Verification run: main sources compile (Gradle, `-Werror` relaxed by a scratch init script because other modules emit deprecation warnings); 14 unit tests pass via JUnit launcher; `ArchitectureTest` has no `payment` violations (remaining failures are in other builders' code). `PaymentReplayIT` compiles but not run (Docker down; needs V11 orders columns as named here).
