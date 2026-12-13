package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Needs Docker (CI). Payment confirm on real SQL: the seller's shipping joins the sale amount, the
 * category (or its parent's) commission row and the payment method's PG rate are snapshotted, and
 * the balance trigger accepts the journal.
 */
class SettlementSaleAmountIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static SettlementService service;
  private static FeePolicyRepository policies;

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
    tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
    SettlementRepository repository = new SettlementRepository(jdbc);
    policies = new FeePolicyRepository(jdbc);
    LedgerPoster poster = new LedgerPoster(new LedgerRepository(jdbc));
    Clock clock = Clock.systemUTC();
    service =
        new SettlementService(
            repository, policies, poster, new SettlementPosting(repository, poster, clock), clock);
  }

  @Test
  void domesticCardOrderSettlesItemsPlusShippingAtCategoryAndDomesticCardRates() {
    // Arrange: 58,000 items + 3,000 shipping, default 3 % category, Korean card
    long seller = user();
    long category = category(null);
    UUID orderId = UUID.randomUUID();
    UUID sellerOrder = sellerOrder(orderId, seller, 58_000L, 3_000L);
    line(orderId, sellerOrder, variant(seller, category), 58_000L);
    UUID paymentId = payment(orderId, 61_000L, "CARD", "신한카드");

    // Act
    tx.executeWithoutResult(s -> service.onPaymentConfirmed(orderId, paymentId, 61_000L));

    // Assert: rates read back because other ITs share this database and may add fee versions
    int commissionBp = policies.current(category, Instant.now()).rateBp();
    int pgBp = policies.paymentMethodBp("DOMESTIC_CARD", Instant.now()).orElseThrow();
    long commission = 61_000L * commissionBp / 10_000L;
    long pgFee = 61_000L * pgBp / 10_000L;
    assertThat(settlementRow(sellerOrder))
        .containsEntry("gross_krw", 61_000L)
        .containsEntry("commission_krw", commission)
        .containsEntry("pg_fee_krw", pgFee)
        .containsEntry("payable_krw", 61_000L - commission - pgFee)
        .containsEntry("commission_rate_bp", commissionBp)
        .containsEntry("pg_fee_rate_bp", pgBp);
    assertThat(leg(paymentId, "buyer_receivable")).isEqualTo(-61_000L);
    assertThat(leg(paymentId, "pg_clearing")).isEqualTo(61_000L);
  }

  @Test
  void childCategoryUsesItsParentsCommissionRowAndOverseasCardRate() {
    // Arrange: parent category at 5 %, product in its child, VISA-issued card at 3.4 %
    long seller = user();
    long parent = category(null);
    long child = category(parent);
    commission(parent, 500);
    UUID orderId = UUID.randomUUID();
    UUID sellerOrder = sellerOrder(orderId, seller, 40_000L, 0L);
    line(orderId, sellerOrder, variant(seller, child), 40_000L);
    UUID paymentId = payment(orderId, 40_000L, "CARD", "VISA");

    // Act
    tx.executeWithoutResult(s -> service.onPaymentConfirmed(orderId, paymentId, 40_000L));

    // Assert: 40,000 * 5 % = 2,000 from the parent row; PG at the overseas card rate
    int pgBp = policies.paymentMethodBp("OVERSEAS_CARD", Instant.now()).orElseThrow();
    assertThat(settlementRow(sellerOrder))
        .containsEntry("commission_krw", 2_000L)
        .containsEntry("commission_rate_bp", 500)
        .containsEntry("pg_fee_krw", 40_000L * pgBp / 10_000L)
        .containsEntry("pg_fee_rate_bp", pgBp);
  }

  @Test
  void categoryWithoutItsOwnRowFallsBackToTheDefault() {
    long category = category(null);

    FeePolicy policy = policies.current(category, Instant.now());

    assertThat(policy.rateBp()).isEqualTo(policies.current(null, Instant.now()).rateBp());
  }

  @Test
  void sellerOrderWrittenWithoutShippingDefaultsToZero() {
    long seller = user();
    UUID orderId = UUID.randomUUID();
    order(orderId, 10_000L, 0L);
    UUID sellerOrder = UUID.randomUUID();
    jdbc.sql(
            "INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)"
                + " VALUES (:id, :o, :s, 'PENDING_PAYMENT', 10000, 10000)")
        .param("id", sellerOrder)
        .param("o", orderId)
        .param("s", seller)
        .update();

    Long shipping =
        jdbc.sql("SELECT shipping_krw FROM seller_orders WHERE id = :id")
            .param("id", sellerOrder)
            .query(Long.class)
            .single();

    assertThat(shipping).isZero();
  }

  private static UUID sellerOrder(UUID orderId, long seller, long items, long shipping) {
    order(orderId, items, shipping);
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw,
                                       shipping_krw)
            VALUES (:id, :o, :s, 'PENDING_PAYMENT', :sub, :sub, :ship)""")
        .param("id", id)
        .param("o", orderId)
        .param("s", seller)
        .param("sub", items)
        .param("ship", shipping)
        .update();
    return id;
  }

  private static void order(UUID orderId, long items, long shipping) {
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, shipping_krw,
                                total_krw, reservation_expires_at)
            VALUES (:id, :no, :b, :addr, 'PENDING_PAYMENT', :items, :ship, :total,
                    now() + interval '1 day')""")
        .param("id", orderId)
        .param("no", "ORD-" + orderId)
        .param("b", user())
        .param("addr", UUID.randomUUID())
        .param("items", items)
        .param("ship", shipping)
        .param("total", items + shipping)
        .update();
  }

  private static void line(UUID orderId, UUID sellerOrder, long variant, long amount) {
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
                product_title, size, color, qty, unit_price_krw, line_total_krw)
            VALUES (:id, :o, :so, :sku, :spid, 't', 'M', 'BLK', 1, :amt, :amt)""")
        .param("id", UUID.randomUUID())
        .param("o", orderId)
        .param("so", sellerOrder)
        .param("sku", variant)
        .param("spid", UUID.randomUUID())
        .param("amt", amount)
        .update();
  }

  private static UUID payment(UUID orderId, long amount, String method, String cardBrand) {
    UUID intent = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO payment_intent (id, order_id, buyer_id, amount_krw, state, expires_at)
            VALUES (:id, :o, :b, :amt, 'CONFIRMED', now() + interval '1 day')""")
        .param("id", intent)
        .param("o", orderId)
        .param("b", user())
        .param("amt", amount)
        .update();
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO payment (id, intent_id, toss_payment_key, amount_krw, method, card_brand)
            VALUES (:id, :i, :k, :amt, :m, :brand)""")
        .param("id", id)
        .param("i", intent)
        .param("k", "pk-" + id)
        .param("amt", amount)
        .param("m", method)
        .param("brand", cardBrand)
        .update();
    return id;
  }

  private static long variant(long seller, long category) {
    long product =
        jdbc.sql(
                """
                INSERT INTO products (seller_id, category_id, status, title, price_krw)
                VALUES (:s, :c, 'LIVE', :t, 10000) RETURNING id""")
            .param("s", seller)
            .param("c", category)
            .param("t", "settle-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO product_variant (product_id, size, color) VALUES (:p, 'M', 'BLK')"
                + " RETURNING id")
        .param("p", product)
        .query(Long.class)
        .single();
  }

  private static long category(Long parent) {
    return jdbc.sql("INSERT INTO categories (slug, parent_id) VALUES (:s, :p) RETURNING id")
        .param("s", "settle-" + UUID.randomUUID())
        .param("p", parent, Types.BIGINT)
        .query(Long.class)
        .single();
  }

  private static void commission(long category, int rateBp) {
    jdbc.sql(
            """
            INSERT INTO fee_policy (id, version, category_id, rate_bp, pg_pass_through_bp,
                                    effective_from)
            VALUES (:id, 1, :c, :r, 150, now() - interval '1 day')""")
        .param("id", UUID.randomUUID())
        .param("c", category)
        .param("r", rateBp)
        .update();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param(
            "p", "+8210" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000)))
        .query(Long.class)
        .single();
  }

  private static Map<String, Object> settlementRow(UUID sellerOrder) {
    return jdbc.sql(
            """
            SELECT gross_krw, commission_krw, pg_fee_krw, payable_krw, commission_rate_bp,
                   pg_fee_rate_bp
              FROM seller_settlement WHERE seller_order_id = :id""")
        .param("id", sellerOrder)
        .query()
        .singleRow();
  }

  private static long leg(UUID sourceId, String account) {
    return jdbc.sql(
            "SELECT e.amount_krw FROM ledger_entry e JOIN ledger_journal j ON j.id = e.journal_id"
                + " WHERE j.source_id = :s AND e.account_code = :a")
        .param("s", sourceId)
        .param("a", account)
        .query(Long.class)
        .single();
  }
}
