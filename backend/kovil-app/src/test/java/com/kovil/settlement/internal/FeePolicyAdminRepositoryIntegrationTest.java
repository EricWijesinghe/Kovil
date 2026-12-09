package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.settlement.api.FeePolicyDtos.FeeVersionView;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Fee history keeps who changed a rate and when; affected sellers come from
 * products.
 */
class FeePolicyAdminRepositoryIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static FeePolicyAdminRepository repository;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repository = new FeePolicyAdminRepository(jdbc);
  }

  private long newUser() {
    return jdbc.sql(
            "INSERT INTO users (phone, public_id) VALUES (:phone, gen_random_uuid()) RETURNING id")
        .param("phone", "+8217" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private long newCategory() {
    return jdbc.sql("INSERT INTO categories (slug) VALUES (:slug) RETURNING id")
        .param("slug", "fee-test-" + System.nanoTime())
        .query(Long.class)
        .single();
  }

  private void newProduct(long sellerId, long categoryId) {
    jdbc.sql(
            """
            INSERT INTO products (seller_id, category_id, title, price_krw)
            VALUES (:seller, :cat, 'fee fixture', 1000)""")
        .param("seller", sellerId)
        .param("cat", categoryId)
        .update();
  }

  @Test
  void commissionVersionRecordsActorAndChangeTime() {
    long admin = newUser();
    long categoryId = newCategory();
    UUID id = UUID.randomUUID();
    Instant changedAt = Instant.parse("2027-02-01T03:00:00Z");

    repository.insertCommission(
        id, 1, categoryId, 300, 100, changedAt.minusSeconds(60), admin, changedAt);

    FeeVersionView row =
        repository.commissionHistory().stream()
            .filter(v -> v.id().equals(id))
            .findFirst()
            .orElseThrow();
    assertThat(row.changedBy()).isEqualTo(admin);
    assertThat(row.changedAt()).isEqualTo(changedAt);
  }

  @Test
  void paymentVersionRecordsActorAndChangeTime() {
    long admin = newUser();
    Instant changedAt = Instant.parse("2027-02-02T03:00:00Z");
    UUID id = UUID.randomUUID();

    repository.insertPayment(id, 2, "BANK_TRANSFER", 140, changedAt, admin, changedAt);

    assertThat(repository.paymentHistory())
        .filteredOn(v -> v.id().equals(id))
        .singleElement()
        .satisfies(
            v -> {
              assertThat(v.changedBy()).isEqualTo(admin);
              assertThat(v.changedAt()).isEqualTo(changedAt);
            });
  }

  @Test
  void affectedSellersAreThoseWithProductsInTheCategoryOrAll() {
    long inCategory = newUser();
    long elsewhere = newUser();
    long categoryId = newCategory();
    long otherCategory = newCategory();
    newProduct(inCategory, categoryId);
    newProduct(inCategory, categoryId);
    newProduct(elsewhere, otherCategory);

    assertThat(repository.sellersAffected(categoryId)).containsExactly(inCategory);
    List<Long> everyone = repository.sellersAffected(null);
    assertThat(everyone).contains(inCategory, elsewhere);
  }
}
