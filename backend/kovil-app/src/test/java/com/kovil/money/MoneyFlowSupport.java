package com.kovil.money;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.loyalty.internal.LoyaltyLedger;
import com.kovil.money.MoneyFakesConfig.FakeToss;
import com.kovil.order.internal.CheckoutService;
import com.kovil.order.internal.OrderService;
import com.kovil.order.internal.SellerOrderService;
import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.api.RefundAccountBody;
import com.kovil.payment.internal.PaymentConfirmService;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.internal.ReturnQuoteService;
import com.kovil.returns.internal.ReturnService;
import com.kovil.returns.internal.SellerReturnService;
import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Full application context on the shared Postgres container, Toss replaced by {@link FakeToss}.
 * Flows run through the real services; SQL is used only to seed catalog, cart and promo rows. Needs
 * Docker (CI).
 */
@SpringBootTest
@ActiveProfiles("local")
@Import(MoneyFakesConfig.class)
abstract class MoneyFlowSupport extends PostgresIntegrationTest {

  /** Fresh 32-byte keys per run, base64. Nothing persisted outside the throwaway container. */
  private static final String DATA_KEY = randomKey();

  private static final String BLIND_KEY = randomKey();
  private static final Duration WAIT = Duration.ofSeconds(60);

  /** Carrier polling runs once a minute; a delivery can take a full cycle to appear. */
  static final Duration DELIVERY_WAIT = Duration.ofSeconds(180);

  @Autowired protected JdbcClient jdbc;
  @Autowired protected FakeToss toss;
  @Autowired protected LoyaltyLedger loyaltyLedger;
  @Autowired protected PaymentConfirmService payments;
  @Autowired protected OrderService orders;
  @Autowired protected CheckoutService checkout;
  @Autowired protected SellerOrderService sellerOrders;
  @Autowired protected ReturnService returns;
  @Autowired protected SellerReturnService sellerReturns;
  @Autowired protected ReturnQuoteService quotes;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("kovil.crypto.data-key", () -> DATA_KEY);
    registry.add("kovil.crypto.blind-index-key", () -> BLIND_KEY);
    registry.add("kovil.auth.jwt-jwk", MoneyFlowSupport::signingJwk);
    registry.add("kovil.juso.base-url", () -> "http://127.0.0.1:9");
    registry.add("kovil.juso.confm-key", () -> "it-key");
    // Refund reconciliation sweeps stay out of the test window; the AFTER_COMMIT settle is
    // exercised.
    registry.add("kovil.payment.refund-reconcile-ms", () -> "3600000");
  }

  private static String randomKey() {
    byte[] key = new byte[32];
    new SecureRandom().nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }

  private static String signingJwk() {
    try {
      return new ECKeyGenerator(Curve.P_256).keyID("it").generate().toJSONString();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  @BeforeEach
  void resetFakes() {
    toss.clear();
    setTossClientKey("test_ck_money_it");
  }

  /**
   * Toss is live for checkout unless a test clears it; the stored value is JSON, as in
   * system_settings.
   */
  protected void setTossClientKey(String key) {
    jdbc.sql(
            "UPDATE system_settings SET value = CAST(:v AS jsonb) WHERE key = 'integrations.toss.client_key'")
        .param("v", "\"" + key + "\"")
        .update();
  }

  protected long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + Math.floorMod(System.nanoTime(), 100_000_000L))
        .query(Long.class)
        .single();
  }

  /** A LIVE product with one size/colour variant. Returns the sku id and its public id. */
  protected Sku liveSku(long sellerId, long priceKrw, int stock) {
    long categoryId =
        jdbc.sql(
                "INSERT INTO categories (slug, names) VALUES (:s, '{}'::jsonb)"
                    + " ON CONFLICT (slug) DO UPDATE SET slug = EXCLUDED.slug RETURNING id")
            .param("s", "it-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    long productId =
        jdbc.sql(
                """
                INSERT INTO products (seller_id, category_id, status, title, price_krw, stock)
                VALUES (:seller, :cat, 'LIVE', 'it product', :price, :stock) RETURNING id
                """)
            .param("seller", sellerId)
            .param("cat", categoryId)
            .param("price", priceKrw)
            .param("stock", stock)
            .query(Long.class)
            .single();
    UUID publicId = UUID.randomUUID();
    long skuId =
        jdbc.sql(
                """
                INSERT INTO product_variant (public_id, product_id, size, color, stock)
                VALUES (:pub, :p, 'M', 'BLACK', :stock) RETURNING id
                """)
            .param("pub", publicId)
            .param("p", productId)
            .param("stock", stock)
            .query(Long.class)
            .single();
    return new Sku(skuId, publicId, sellerId);
  }

  /** Puts sku in the buyer cart. SQL, not CartService: its view also needs seller identity rows. */
  protected void setCart(long buyerId, Sku sku, int qty) {
    jdbc.sql("INSERT INTO cart (user_id) VALUES (:u) ON CONFLICT (user_id) DO NOTHING")
        .param("u", buyerId)
        .update();
    jdbc.sql(
            """
            INSERT INTO cart_item (cart_id, sku_id, qty)
            SELECT id, :s, :q FROM cart WHERE user_id = :u
            ON CONFLICT (cart_id, sku_id) DO UPDATE SET qty = EXCLUDED.qty
            """)
        .param("s", sku.skuId())
        .param("q", qty)
        .param("u", buyerId)
        .update();
  }

  /** FIXED coupon in the buyer's wallet. Returns the coupon id. */
  protected UUID platformCoupon(long buyerId, long valueKrw) {
    UUID coupon = Ids.newUuidV7();
    jdbc.sql(
            """
            INSERT INTO promo_coupon (id, code_hash, name, funding, kind, value_krw, starts_at,
                                      ends_at, per_user_limit, status)
            VALUES (:id, :hash, 'it coupon', 'PLATFORM', 'FIXED', :value,
                    now() - interval '1 day', now() + interval '30 days', 1, 'ACTIVE')
            """)
        .param("id", coupon)
        .param("hash", UUID.randomUUID().toString().replace("-", "") + "0123456789abcdef".repeat(2))
        .param("value", valueKrw)
        .update();
    jdbc.sql("INSERT INTO promo_wallet (id, coupon_id, user_id) VALUES (:id, :c, :u)")
        .param("id", Ids.newUuidV7())
        .param("c", coupon)
        .param("u", buyerId)
        .update();
    return coupon;
  }

  /** Time deal open now with one sku at dealPriceKrw. */
  protected void timeDeal(Sku sku, long dealPriceKrw, int stockCap) {
    long dealId =
        jdbc.sql(
                """
                INSERT INTO time_deal (public_id, title, starts_at, ends_at, created_by)
                VALUES (:pub, 'it deal', now() - interval '1 hour', now() + interval '1 day',
                        :admin)
                RETURNING id
                """)
            .param("pub", UUID.randomUUID())
            .param("admin", sku.sellerId())
            .query(Long.class)
            .single();
    jdbc.sql(
            """
            INSERT INTO time_deal_item (deal_id, sku_id, deal_price_krw, stock_cap, per_user_limit)
            VALUES (:d, :s, :p, :cap, 5)
            """)
        .param("d", dealId)
        .param("s", sku.skuId())
        .param("p", dealPriceKrw)
        .param("cap", stockCap)
        .update();
  }

  /** Seller-side order group id for this buyer order and seller. */
  protected UUID sellerOrderId(UUID orderId, long sellerId) {
    return jdbc.sql("SELECT id FROM seller_orders WHERE order_id = :o AND seller_id = :s")
        .param("o", orderId)
        .param("s", sellerId)
        .query(UUID.class)
        .single();
  }

  protected UUID orderLineId(UUID orderId, Sku sku) {
    return jdbc.sql("SELECT id FROM order_lines WHERE order_id = :o AND sku_id = :s")
        .param("o", orderId)
        .param("s", sku.skuId())
        .query(UUID.class)
        .single();
  }

  protected String sellerOrderStatus(UUID orderId, long sellerId) {
    return jdbc.sql("SELECT status FROM seller_orders WHERE order_id = :o AND seller_id = :s")
        .param("o", orderId)
        .param("s", sellerId)
        .query(String.class)
        .single();
  }

  /** Seller profile in APPROVED state (the seller onboarding path is out of scope here). */
  protected UUID approvedSeller(long userId) {
    return jdbc.sql(
            """
            INSERT INTO seller_profiles (user_id, public_id, shop_name, status)
            VALUES (:u, :pub, :shop, 'APPROVED') RETURNING public_id
            """)
        .param("u", userId)
        .param("pub", UUID.randomUUID())
        .param("shop", "it-shop-" + userId)
        .query(UUID.class)
        .single();
  }

  protected long pointsBalance(long userId) {
    return jdbc.sql("SELECT COALESCE((SELECT balance FROM points_account WHERE user_id = :u), 0)")
        .param("u", userId)
        .query(Long.class)
        .single();
  }

  protected long ledgerTotal() {
    return jdbc.sql("SELECT COALESCE(SUM(amount_krw), 0) FROM ledger_entry")
        .query(Long.class)
        .single();
  }

  protected long unbalancedJournals() {
    return jdbc.sql(
            """
            SELECT count(*) FROM (SELECT journal_id FROM ledger_entry
             GROUP BY journal_id HAVING SUM(amount_krw) <> 0) u
            """)
        .query(Long.class)
        .single();
  }

  protected long payableBalance(long sellerId) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(amount_krw), 0) FROM ledger_entry
             WHERE account_code = :code
            """)
        .param("code", "seller_payable:" + sellerId)
        .query(Long.class)
        .single();
  }

  protected String orderStatus(UUID orderId) {
    return jdbc.sql("SELECT status FROM orders WHERE id = :id")
        .param("id", orderId)
        .query(String.class)
        .single();
  }

  /** Order-level captured amount: payment rows of the order's intent, status APPROVED. */
  protected long captured(UUID orderId) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(p.amount_krw), 0) FROM payment p
              JOIN payment_intent i ON i.id = p.intent_id WHERE i.order_id = :o
            """)
        .param("o", orderId)
        .query(Long.class)
        .single();
  }

  protected long refunded(UUID orderId) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(p.refunded_krw), 0) FROM payment p
              JOIN payment_intent i ON i.id = p.intent_id WHERE i.order_id = :o
            """)
        .param("o", orderId)
        .query(Long.class)
        .single();
  }

  /** Polls until the condition holds; the PAID transition runs in an async module listener. */
  protected static void await(String what, BooleanSupplier condition) {
    await(what, WAIT, condition);
  }

  /** Same as {@link #await(String, BooleanSupplier)} with an explicit budget. */
  protected static void await(String what, Duration budget, BooleanSupplier condition) {
    Instant deadline = Instant.now().plus(budget);
    while (!condition.getAsBoolean()) {
      if (Instant.now().isAfter(deadline)) {
        throw new AssertionError("timed out waiting for " + what);
      }
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new AssertionError(e);
      }
    }
  }

  protected List<MoneyFakesConfig.Cancel> tossCancels() {
    return toss.cancels();
  }

  /** Seeds the buyer's points through the real ledger (kind EARN_REFERRAL, unique source key). */
  protected void grantPoints(long buyerId, long points) {
    loyaltyLedger.earn(buyerId, "EARN_REFERRAL", "it-grant:" + UUID.randomUUID(), points);
  }

  /** Card payment through the real confirm path; waits for the async PAID transition. */
  protected void payAndAwaitPaid(long buyerId, UUID orderId, long amountKrw, String paymentKey) {
    payments.confirm(buyerId, new ConfirmRequest(paymentKey, orderId, amountKrw));
    await("order PAID", () -> "PAID".equals(orderStatus(orderId)));
  }

  /**
   * Files, approves, picks up, receives and passes one return of the line; returns the refunded
   * amount. account is the buyer's refund account (virtual-account orders only).
   */
  protected long completeReturn(
      long buyer, long seller, UUID orderId, Sku sku, RefundAccountBody account) {
    UUID returnId =
        returns
            .request(
                buyer,
                orderId,
                new CreateReturnRequest(
                    orderLineId(orderId, sku),
                    ReturnKind.RETURN,
                    ReturnReason.NOT_AS_DESCRIBED,
                    null,
                    1,
                    null,
                    List.of(),
                    account))
            .id();
    // Approval snapshots the seller's return address, so the store must have one (C-57).
    jdbc.sql(
            "INSERT INTO seller_profiles (user_id, public_id, shop_name, status)"
                + " VALUES (:s, :pub, :shop, 'APPROVED') ON CONFLICT (user_id) DO NOTHING")
        .param("s", seller)
        .param("pub", UUID.randomUUID())
        .param("shop", "it-shop-" + seller)
        .update();
    jdbc.sql(
            "INSERT INTO seller_store_settings (user_id, return_address) VALUES (:s, :a)"
                + " ON CONFLICT (user_id) DO UPDATE SET return_address = EXCLUDED.return_address")
        .param("s", seller)
        .param("a", "서울특별시 성동구 성수이로 1 반품센터")
        .update();
    sellerReturns.approve(seller, returnId);
    sellerReturns.schedulePickup(seller, returnId, CarrierCode.CJ_LOGISTICS, "IT-PICKUP");
    sellerReturns.receive(seller, returnId);
    sellerReturns.inspect(seller, returnId, new InspectionRequest(true, null));
    return jdbc.sql("SELECT amount_krw FROM payment_refund WHERE id = :id")
        .param("id", returnId)
        .query(Long.class)
        .single();
  }

  /** Amount of the most recent Toss cancel. */
  protected long lastCancelAmount() {
    List<MoneyFakesConfig.Cancel> all = tossCancels();
    return all.get(all.size() - 1).amountKrw();
  }

  protected record Sku(long skuId, UUID publicId, long sellerId) {}
}
