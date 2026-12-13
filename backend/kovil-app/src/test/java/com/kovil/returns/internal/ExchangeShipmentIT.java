package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** S-29 replacement waybill on real SQL: columns, view mapping, once-only and duplicate rules. */
class ExchangeShipmentIT extends PostgresIntegrationTest {

  private static final Instant AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

  private static JdbcClient jdbc;
  private static ReturnRepository repo;
  private long buyer;
  private long seller;
  private UUID orderId;
  private UUID sellerOrderId;
  private UUID lineId;
  private long variantId;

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
    repo = new ReturnRepository(jdbc);
  }

  @BeforeEach
  void seedOrder() {
    buyer = user();
    seller = user();
    variantId = variant();
    orderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,
              total_krw, reservation_expires_at, paid_at)
            VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 30000, 0, 30000, now(), now())
            """)
        .param("id", orderId)
        .param("no", "EX-" + orderId)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
    sellerOrderId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)
            VALUES (:id, :order, :seller, 'DELIVERED', 30000, 30000)
            """)
        .param("id", sellerOrderId)
        .param("order", orderId)
        .param("seller", seller)
        .update();
    lineId = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
              product_title, size, color, qty, unit_price_krw, line_total_krw, status,
              carrier_code, tracking_no, shipped_at)
            VALUES (:id, :order, :so, :sku, gen_random_uuid(), 'Denim', '26', 'Light blue', 1,
              30000, 30000, 'SHIPPED', 'CJ_LOGISTICS', :tracking, now())
            """)
        .param("id", lineId)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("sku", variantId)
        .param("tracking", "OUT" + System.nanoTime())
        .update();
  }

  @Test
  void passedExchangeShipsOnceAndShowsOnTheView() {
    UUID id = claim("EXCHANGE");
    String tracking = waybill();

    boolean first = repo.markExchangeShipped(id, CarrierCode.HANJIN, tracking, AT);
    boolean second = repo.markExchangeShipped(id, CarrierCode.HANJIN, waybill(), AT);

    assertThat(first).isTrue();
    assertThat(second).isFalse();
    ReturnView view = ReturnViews.of(repo.lockForSeller(id, seller).orElseThrow());
    assertThat(view.exchangeCarrier()).isEqualTo(CarrierCode.HANJIN);
    assertThat(view.exchangeTrackingNo()).isEqualTo(tracking);
    assertThat(view.exchangeShippedAt()).isEqualTo(AT);
    assertThat(repo.findForBuyer(id, buyer).orElseThrow().exchangeTrackingNo()).isEqualTo(tracking);
  }

  @Test
  void returnClaimNeverTakesAnExchangeWaybill() {
    UUID id = claim("RETURN");

    assertThat(repo.markExchangeShipped(id, CarrierCode.HANJIN, waybill(), AT)).isFalse();
    assertThat(repo.findForBuyer(id, buyer).orElseThrow().exchangeShippedAt()).isNull();
  }

  @Test
  void waybillUsedByAnotherExchangeOrderOrPickupIsInUse() {
    UUID shipped = claim("EXCHANGE");
    String tracking = waybill();
    repo.markExchangeShipped(shipped, CarrierCode.LOTTE, tracking, AT);
    String outbound =
        jdbc.sql("SELECT tracking_no FROM order_lines WHERE id = :id")
            .param("id", lineId)
            .query(String.class)
            .single();
    UUID other = UUID.randomUUID();

    assertThat(repo.waybillInUse(CarrierCode.LOTTE, tracking, other)).isTrue();
    assertThat(repo.waybillInUse(CarrierCode.LOTTE, tracking, shipped)).isFalse();
    assertThat(repo.waybillInUse(CarrierCode.HANJIN, tracking, other)).isFalse();
    assertThat(repo.waybillInUse(CarrierCode.CJ_LOGISTICS, outbound, other)).isTrue();
    assertThat(repo.waybillInUse(CarrierCode.CJ_LOGISTICS, "111122223333", other)).isTrue();
    assertThat(repo.waybillInUse(CarrierCode.CJ_LOGISTICS, "111122223333", shipped)).isTrue();
  }

  @Test
  void uniqueIndexRefusesTheSameWaybillOnTwoExchanges() {
    UUID first = claim("EXCHANGE");
    String tracking = waybill();
    repo.markExchangeShipped(first, CarrierCode.EPOST, tracking, AT);
    UUID second = secondClaimOnNewLine();

    assertThatThrownBy(() -> repo.markExchangeShipped(second, CarrierCode.EPOST, tracking, AT))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /** A COMPLETED claim on the seeded line; pickup waybill 111122223333 by CJ. */
  private UUID claim(String kind) {
    UUID id = UUID.randomUUID();
    insertClaim(id, lineId, kind, "111122223333");
    return id;
  }

  private UUID secondClaimOnNewLine() {
    UUID line = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
              product_title, size, color, qty, unit_price_krw, line_total_krw)
            VALUES (:id, :order, :so, :sku, gen_random_uuid(), 'Denim', '28', 'Light blue', 1,
              30000, 30000)
            """)
        .param("id", line)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("sku", variantId)
        .update();
    UUID id = UUID.randomUUID();
    insertClaim(id, line, "EXCHANGE", waybill());
    return id;
  }

  private void insertClaim(UUID id, UUID line, String kind, String pickupTracking) {
    jdbc.sql(
            """
            INSERT INTO return_request (id, order_id, seller_order_id, order_line_id, buyer_id,
              seller_id, kind, reason_code, qty, exchange_sku_id, status, pickup_carrier_code,
              pickup_tracking_no)
            VALUES (:id, :order, :so, :line, :buyer, :seller, :kind, 'SIZE_MISMATCH', 1, :sku,
              'COMPLETED', 'CJ_LOGISTICS', :pickup)
            """)
        .param("id", id)
        .param("order", orderId)
        .param("so", sellerOrderId)
        .param("line", line)
        .param("buyer", buyer)
        .param("seller", seller)
        .param("kind", kind)
        .param("sku", "EXCHANGE".equals(kind) ? variantId : null)
        .param("pickup", pickupTracking)
        .update();
  }

  private static String waybill() {
    return "EX" + System.nanoTime();
  }

  private long variant() {
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
            .param("s", "ex-" + System.nanoTime())
            .query(Long.class)
            .single();
    long product =
        jdbc.sql(
                "INSERT INTO products (seller_id, category_id, title, price_krw, status)"
                    + " VALUES (:seller, :cat, 'Denim', 30000, 'LIVE') RETURNING id")
            .param("seller", seller)
            .param("cat", category)
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO product_variant (product_id, size, color, stock)"
                + " VALUES (:p, '28', 'Light blue', 6) RETURNING id")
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
