package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). The dashboard's deleted-products count must equal the seller's DELETED tab,
 * which is the product list filtered to status TAKEN_DOWN for the caller.
 */
class SellerProductCounterIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SellerProductCounter counter;
  private static ProductRepository products;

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
    counter = new SellerProductCounter(jdbc);
    products = new ProductRepository(jdbc);
  }

  @Test
  void countsOnlyTheCallersTakenDownProducts() {
    long seller = user();
    long other = user();
    long category = category();
    product(seller, category, "TAKEN_DOWN");
    product(seller, category, "TAKEN_DOWN");
    product(seller, category, "LIVE");
    product(seller, category, "DELISTED");
    product(seller, category, "REJECTED");
    product(other, category, "TAKEN_DOWN");

    assertThat(counter.takenDownCount(seller)).isEqualTo(2L);
    assertThat(counter.takenDownCount(other)).isEqualTo(1L);
  }

  @Test
  void matchesTheDeletedListFilter() {
    long seller = user();
    long category = category();
    product(seller, category, "TAKEN_DOWN");
    product(seller, category, "PAUSED");

    int listed = products.pageBySeller(seller, ProductStatus.TAKEN_DOWN, 0L, 100).size();

    assertThat(counter.takenDownCount(seller)).isEqualTo(listed).isEqualTo(1L);
  }

  @Test
  void zeroForASellerWithNoProducts() {
    assertThat(counter.takenDownCount(user())).isZero();
  }

  private static void product(long seller, long category, String status) {
    jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, status, title, price_krw)
            VALUES (:s, :c, :st, :t, 10000)
            """)
        .param("s", seller)
        .param("c", category)
        .param("st", status)
        .param("t", "deleted-count-" + UUID.randomUUID())
        .update();
  }

  private static long category() {
    return jdbc.sql("INSERT INTO categories (slug) VALUES (:s) RETURNING id")
        .param("s", "delcount-" + UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone, role) VALUES (:p, 'CUSTOMER') RETURNING id")
        .param(
            "p", "+8210" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000)))
        .query(Long.class)
        .single();
  }
}
