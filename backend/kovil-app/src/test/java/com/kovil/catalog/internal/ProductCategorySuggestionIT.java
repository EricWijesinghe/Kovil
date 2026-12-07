package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Covers V57: suggestion upsert, Korean name lookup, staff override. */
class ProductCategorySuggestionIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ProductCategorySuggestionRepository repo;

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
    repo = new ProductCategorySuggestionRepository(jdbc);
  }

  @Test
  void upsertThenFindReturnsKoreanNameAndConfidence() {
    long product = insertProduct();
    long tops = categoryId("tops");

    repo.upsert(product, tops, 0.8, "RULES");

    var row = repo.find(product, "ko");
    assertThat(row).isPresent();
    assertThat(row.get().categoryName()).isEqualTo("상의");
    assertThat(row.get().confidence()).isEqualTo(0.8);
    assertThat(row.get().source()).isEqualTo("RULES");
  }

  @Test
  void overrideIsRecordedAndResubmitClearsIt() {
    long product = insertProduct();
    long tops = categoryId("tops");
    long bags = categoryId("bags");
    repo.upsert(product, tops, 0.8, "RULES");

    repo.recordOverride(product, bags, userId());
    Integer overridden =
        jdbc.sql(
                "SELECT count(*) FROM product_category_suggestion WHERE product_id = :p AND overridden_category_id = :c")
            .param("p", product)
            .param("c", bags)
            .query(Integer.class)
            .single();
    repo.upsert(product, tops, 0.6, "EMBEDDING");

    assertThat(overridden).isEqualTo(1);
    Integer stillOverridden =
        jdbc.sql(
                "SELECT count(*) FROM product_category_suggestion WHERE product_id = :p AND overridden_category_id IS NOT NULL")
            .param("p", product)
            .query(Integer.class)
            .single();
    assertThat(stillOverridden).isZero();
  }

  private static long categoryId(String slug) {
    return jdbc.sql("SELECT id FROM categories WHERE slug = :s")
        .param("s", slug)
        .query(Long.class)
        .single();
  }

  private static long userId() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param(
            "p",
            "+8210"
                + String.format(
                    "%08d", Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000_000L)))
        .query(Long.class)
        .single();
  }

  private static long insertProduct() {
    return jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)
            VALUES (:pid, :seller, :cat, 'PENDING_REVIEW', 'linen shirt', 39000) RETURNING id
            """)
        .param("pid", UUID.randomUUID())
        .param("seller", userId())
        .param("cat", categoryId("clothes"))
        .query(Long.class)
        .single();
  }
}
