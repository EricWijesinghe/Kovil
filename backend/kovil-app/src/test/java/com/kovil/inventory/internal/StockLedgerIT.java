package com.kovil.inventory.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Covers V10: no oversell under concurrent holds, commit and release. */
class StockLedgerIT extends PostgresIntegrationTest {

  private static final int STOCK = 5;
  private static final int CONTENDERS = 20;
  private static final int THREADS = 8;

  private static JdbcClient jdbc;
  private static StockLedger ledger;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    ledger = new StockLedger(jdbc, event -> {});
  }

  private static long newSku(int stock) {
    long userId =
        jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:p, :u) RETURNING id")
            .param(
                "p", "+8210" + UUID.randomUUID().toString().substring(0, 8).replaceAll("\\D", "1"))
            .param("u", UUID.randomUUID())
            .query(Long.class)
            .single();
    long categoryId =
        jdbc.sql("INSERT INTO categories (public_id, slug) VALUES (:u, :s) RETURNING id")
            .param("u", UUID.randomUUID())
            .param("s", "c-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    long productId =
        jdbc.sql(
                "INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)"
                    + " VALUES (:u, :seller, :cat, 'LIVE', 'Tee', 10000) RETURNING id")
            .param("u", UUID.randomUUID())
            .param("seller", userId)
            .param("cat", categoryId)
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO product_variant (public_id, product_id, size, color, stock)"
                + " VALUES (:u, :p, 'M', 'BLK', :stock) RETURNING id")
        .param("u", UUID.randomUUID())
        .param("p", productId)
        .param("stock", stock)
        .query(Long.class)
        .single();
  }

  @Test
  void concurrentHoldsNeverOversell() throws Exception {
    long sku = newSku(STOCK);
    ExecutorService pool = Executors.newFixedThreadPool(THREADS);
    List<Future<Boolean>> results = new ArrayList<>();
    Instant expires = Instant.now().plusSeconds(900);
    try {
      for (int i = 0; i < CONTENDERS; i++) {
        Callable<Boolean> hold = () -> tryHold(sku, expires);
        results.add(pool.submit(hold));
      }
      int held = 0;
      for (Future<Boolean> f : results) {
        if (f.get()) {
          held++;
        }
      }
      assertThat(held).isEqualTo(STOCK);
    } finally {
      pool.shutdownNow();
    }
    assertThat(ledger.available(sku)).isZero();
  }

  private static boolean tryHold(long sku, Instant expires) {
    try {
      ledger.hold(UUID.randomUUID(), Map.of(sku, 1), expires);
      return true;
    } catch (com.kovil.shared.web.ApiException e) {
      return false;
    }
  }

  @Test
  void commitDropsOnHandAndReleaseRestocks() {
    long sku = newSku(3);
    UUID order = UUID.randomUUID();
    ledger.hold(order, Map.of(sku, 2), Instant.now().plusSeconds(900));
    assertThat(ledger.available(sku)).isEqualTo(1);

    assertThat(ledger.commit(order)).isTrue();
    assertThat(ledger.available(sku)).isEqualTo(1);

    ledger.release(order);
    assertThat(ledger.available(sku)).isEqualTo(3);
    ledger.release(order);
    assertThat(ledger.available(sku)).isEqualTo(3);
  }

  @Test
  void releasedHoldCannotBeCommitted() {
    long sku = newSku(2);
    UUID order = UUID.randomUUID();
    ledger.hold(order, Map.of(sku, 1), Instant.now().plusSeconds(900));
    ledger.release(order);
    assertThat(ledger.commit(order)).isFalse();
    assertThat(ledger.available(sku)).isEqualTo(2);
  }
}
