package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.loyalty.api.LoyaltyApi.PointsReversal;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnQuoteView;
import com.kovil.returns.api.ReturnQuoteView.SellerSplit;
import com.kovil.returns.internal.ReturnQuoteService.RequestedLine;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Quote and completion money on real SQL. Order: A 2 x 30,000 (seller 1), B 1 x 40,000 (seller 2),
 * platform coupon 10,000 with minimum spend 80,000 (ADR-MRP-1 rev.1 worked example).
 */
class ReturnQuoteIT extends PostgresIntegrationTest {

  private static final long ITEMS_KRW = 100_000L;
  private static final long DISCOUNT_KRW = 10_000L;

  private static JdbcClient jdbc;
  private static ReturnQuoteService quotes;
  private static long buyer;
  private static long sellerOne;
  private static long sellerTwo;
  private static UUID orderId;
  private static UUID lineA;
  private static UUID lineB;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    LoyaltyApi noPoints =
        new LoyaltyApi() {

          public void spendAtCheckout(long b, UUID o, long p, long t) {}

          public PointsReversal previewReversal(long b, UUID o, long r) {
            return new PointsReversal(0L, 0L);
          }

          public long earnOotd(long b, Collection<UUID> products) {
            return 0L;
          }

          public long earnComment(long u, long c) {
            return 0L;
          }
        };
    quotes =
        new ReturnQuoteService(new ReturnQuoteRepository(jdbc), noPoints, mock(PaymentApi.class));
  }

  @BeforeEach
  void seedFreshOrder() {
    buyer = user();
    sellerOne = user();
    sellerTwo = user();
    seedOrder();
  }

  @Test
  void quoteMatchesAdrWorkedExampleAndCompletionKeepsSameNumbers() {
    // Act
    ReturnQuoteView quote = quotes.quote(buyer, orderId, List.of(new RequestedLine(lineA, 2)));

    // Assert: 60,000 returned, 40,000 left is below 80,000, so the discount is withdrawn.
    assertThat(quote.grossKrw()).isEqualTo(60_000L);
    assertThat(quote.refundKrw()).isEqualTo(50_000L);
    assertThat(quote.couponRecoveryKrw()).isEqualTo(10_000L);
    assertThat(quote.coupons()).hasSize(1);
    assertThat(quote.coupons().get(0).withdrawn()).isTrue();

    // Act: completion of the same return, excluding its own (not yet completed) row
    ReturnQuoteService.Settled settled =
        quotes.settle(orderId, UUID.randomUUID(), lineA, 2, sellerOne);

    // Assert: same number, all of the recovery is platform-funded
    assertThat(settled.step().refundKrw()).isEqualTo(quote.refundKrw());
    assertThat(settled.step().platformRecoveryKrw()).isEqualTo(10_000L);
    assertThat(settled.step().sellerRecoveryKrw()).isZero();
    assertThat(settled.lineFullyReturned()).isTrue();
  }

  @Test
  void secondReturnOnlyRefundsTheRemainderAfterCompletedReturn() {
    // Arrange: line A already completed as a return
    UUID completed = UUID.randomUUID();
    insertCompletedReturn(completed, lineA, 2, sellerOne);

    // Act
    ReturnQuoteService.Settled settled =
        quotes.settle(orderId, UUID.randomUUID(), lineB, 1, sellerTwo);

    // Assert: cumulative 90,000 paid minus 50,000 already refunded = 40,000
    assertThat(settled.step().refundKrw()).isEqualTo(40_000L);
    assertThat(settled.step().recoveryKrw()).isZero();
    assertThat(settled.lineFullyReturned()).isTrue();
  }

  @Test
  void requestingMoreThanRemainingQtyIsRefused() {
    // Arrange: line A has 2 units, both already returned
    insertCompletedReturn(UUID.randomUUID(), lineA, 2, sellerOne);
    List<RequestedLine> tooMany = List.of(new RequestedLine(lineA, 1));

    // Act and assert
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> quotes.quote(buyer, orderId, tooMany))
        .isInstanceOf(com.kovil.shared.web.ApiException.class);
  }

  @Test
  void cancelOfOpenOrderSplitsCashAndRecoveryPerSeller() {
    // Act
    List<SellerSplit> splits = quotes.cancelSplits(orderId);

    // Assert: cash equals what was captured (90,000); the 10,000 platform coupon is recovered.
    assertThat(splits).hasSize(2);
    assertThat(splits.stream().mapToLong(SellerSplit::refundKrw).sum()).isEqualTo(90_000L);
    assertThat(splits.stream().mapToLong(SellerSplit::recoveryKrw).sum()).isEqualTo(10_000L);
    assertThat(splits.stream().mapToLong(SellerSplit::sellerRecoveryKrw).sum()).isZero();
  }

  @Test
  void cancelAfterPartialReturnRefundsOnlyTheRemainder() {
    // Arrange: line A already returned and refunded 50,000
    insertCompletedReturn(UUID.randomUUID(), lineA, 2, sellerOne);

    // Act
    List<SellerSplit> splits = quotes.cancelSplits(orderId);

    // Assert: 90,000 captured minus 50,000 refunded = 40,000 for line B
    assertThat(splits).hasSize(1);
    assertThat(splits.get(0).grossKrw()).isEqualTo(40_000L);
    assertThat(splits.get(0).refundKrw()).isEqualTo(40_000L);
  }

  private static void seedOrder() {
    long categoryId =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "rq-" + System.nanoTime())
            .query(Long.class)
            .single();
    long skuOne = sku(sellerOne, categoryId, 30_000L);
    long skuTwo = sku(sellerTwo, categoryId, 40_000L);
    orderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,
              total_krw, reservation_expires_at, paid_at)
            VALUES (:id, :no, :buyer, :addr, 'PREPARING', :items, :discount, :total, now(), now())
            """)
        .param("id", orderId)
        .param("no", "RQ-" + orderId)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .param("items", ITEMS_KRW)
        .param("discount", DISCOUNT_KRW)
        .param("total", ITEMS_KRW - DISCOUNT_KRW)
        .update();
    UUID soOne = sellerOrder(sellerOne, 60_000L);
    UUID soTwo = sellerOrder(sellerTwo, 40_000L);
    lineA = line(soOne, skuOne, 30_000L, 2, 60_000L);
    lineB = line(soTwo, skuTwo, 40_000L, 1, 40_000L);
    insertPlatformCoupon();
  }

  private static void insertPlatformCoupon() {
    UUID coupon = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO promo_coupon (id, code_hash, name, funding, kind, value_krw, min_spend_krw,
              starts_at, ends_at)
            VALUES (:id, encode(sha256(convert_to(:seed, 'UTF8')), 'hex'), 'Spring', 'PLATFORM', 'FIXED',
              :value, :min, now() - interval '1 day', now() + interval '1 day')
            """)
        .param("id", coupon)
        .param("seed", coupon.toString())
        .param("value", DISCOUNT_KRW)
        .param("min", 80_000L)
        .update();
    jdbc.sql(
            """
            INSERT INTO promo_redemption (id, coupon_id, user_id, order_id, discount_krw, state)
            VALUES (:id, :coupon, :buyer, :order, :discount, 'COMMITTED')
            """)
        .param("id", UUID.randomUUID())
        .param("coupon", coupon)
        .param("buyer", buyer)
        .param("order", orderId)
        .param("discount", DISCOUNT_KRW)
        .update();
  }

  private static void insertCompletedReturn(UUID id, UUID line, int qty, long seller) {
    jdbc.sql(
            """
            INSERT INTO return_request (id, order_id, seller_order_id, order_line_id, buyer_id,
              seller_id, kind, reason_code, qty, status)
            SELECT :id, ol.order_id, ol.seller_order_id, ol.id, :buyer, :seller, 'RETURN',
              'CHANGED_MIND', :qty, 'COMPLETED'
            FROM order_lines ol WHERE ol.id = :line
            """)
        .param("id", id)
        .param("buyer", buyer)
        .param("seller", seller)
        .param("qty", qty)
        .param("line", line)
        .update();
  }

  private static UUID sellerOrder(long seller, long subtotal) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :order, :seller, 'PREPARING', :sub, :sub)
            """)
        .param("id", id)
        .param("order", orderId)
        .param("seller", seller)
        .param("sub", subtotal)
        .update();
    return id;
  }

  private static UUID line(UUID sellerOrderId, long sku, long unit, int qty, long total) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
              product_title, size, color, qty, unit_price_krw, line_total_krw)
            VALUES (:id, :order, :so, :sku, gen_random_uuid(), 'Coat', 'M', 'Black', :qty,
              :unit, :total)
            """)
        .param("id", id)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("sku", sku)
        .param("qty", qty)
        .param("unit", unit)
        .param("total", total)
        .update();
    return id;
  }

  private static long sku(long seller, long categoryId, long price) {
    long product =
        jdbc.sql(
                "INSERT INTO products (seller_id, category_id, title, price_krw, status)"
                    + " VALUES (:seller, :cat, 'Coat', :price, 'LIVE') RETURNING id")
            .param("seller", seller)
            .param("cat", categoryId)
            .param("price", price)
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO product_variant (product_id, size, color, stock) VALUES (:p, 'M', 'Black', 9)"
                + " RETURNING id")
        .param("p", product)
        .query(Long.class)
        .single();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }
}
