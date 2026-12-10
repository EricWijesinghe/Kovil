package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.testing.PostgresIntegrationTest;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Standard colour link and size chart persistence for a seller draft. */
class ProductOptionsIT extends PostgresIntegrationTest {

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
  void linkedStandardColourAndFreeNameArePersisted() {
    long product = insertProduct();
    ProductRepository repo = new ProductRepository(jdbc);

    repo.updateColor(product, "ivory", "크림");

    assertThat(colorOf(product)).containsExactly("ivory", "크림");
  }

  @Test
  void clearedColourStoresNull() {
    long product = insertProduct();
    ProductRepository repo = new ProductRepository(jdbc);
    repo.updateColor(product, "ivory", "크림");

    repo.updateColor(product, null, null);

    assertThat(colorOf(product)).containsExactly(null, null);
  }

  @Test
  void sizeChartIsReplacedAndReadBackInOrder() {
    long product = insertProduct();
    ProductRepository repo = new ProductRepository(jdbc);

    repo.replaceSizeChart(
        product,
        List.of(
            new SizeRow("55", new BigDecimal("56"), null, new BigDecimal("58"), null, null),
            new SizeRow("66", new BigDecimal("58"), null, new BigDecimal("60"), null, null)));
    repo.replaceSizeChart(
        product, List.of(new SizeRow("77", new BigDecimal("60"), null, null, null, null)));

    assertThat(repo.sizeChart(product)).extracting(SizeRow::size).containsExactly("77");
  }

  private static List<String> colorOf(long product) {
    return jdbc.sql("SELECT color_code, color_name FROM products WHERE id = :id")
        .param("id", product)
        .query((rs, n) -> Arrays.asList(rs.getString("color_code"), rs.getString("color_name")))
        .single();
  }

  private static long insertProduct() {
    long seller = insertUser();
    long category =
        jdbc.sql("SELECT id FROM categories WHERE slug = 'tops'").query(Long.class).single();
    return jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, description, price_krw)
            VALUES (:pid, :seller, :cat, 'DRAFT', 'draft', '', 39000) RETURNING id
            """)
        .param("pid", UUID.randomUUID())
        .param("seller", seller)
        .param("cat", category)
        .query(Long.class)
        .single();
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
}
