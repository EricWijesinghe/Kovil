package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Covers V9: clothing tree, LIVE-only search, FTS on title and brand. */
class CatalogSearchIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;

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
  }

  @Test
  void clothingTreeHasSevenChildren() {
    Integer children =
        jdbc.sql(
                "SELECT count(*) FROM categories c JOIN categories p ON p.id = c.parent_id WHERE p.slug = 'clothes'")
            .query(Integer.class)
            .single();
    assertThat(children).isEqualTo(7);
  }

  @Test
  void searchReturnsLiveProductsOnly() {
    long seller = insertUser();
    long category =
        jdbc.sql("SELECT id FROM categories WHERE slug = 'tops'").query(Long.class).single();
    insertProduct(seller, category, "Linen shirt", "Kovil", "LIVE");
    insertProduct(seller, category, "Linen draft", "Kovil", "DRAFT");

    CatalogQueryRepository repo = new CatalogQueryRepository(jdbc);
    List<CatalogQueryRepository.SummaryRow> rows =
        repo.listLive(
            new ProductQuery(null, "linen", null, null, null, null, ProductSort.NEWEST, "en"),
            null,
            50);

    assertThat(rows).extracting(CatalogQueryRepository.SummaryRow::title).contains("Linen shirt");
    assertThat(rows)
        .extracting(CatalogQueryRepository.SummaryRow::title)
        .doesNotContain("Linen draft");
  }

  private static long insertUser() {
    String phone =
        "+8210"
            + String.format(
                "%08d", Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000_000L));
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", phone)
        .query(Long.class)
        .single();
  }

  private static void insertProduct(
      long seller, long category, String title, String brand, String status) {
    jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, brand, price_krw)
            VALUES (:pid, :seller, :cat, :status, :title, :brand, 39000)
            """)
        .param("pid", UUID.randomUUID())
        .param("seller", seller)
        .param("cat", category)
        .param("status", status)
        .param("title", title)
        .param("brand", brand)
        .update();
  }
}
