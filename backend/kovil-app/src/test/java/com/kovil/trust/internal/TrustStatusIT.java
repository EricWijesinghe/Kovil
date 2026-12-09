package com.kovil.trust.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SubjectType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Runs V1..V63, then checks in-force sanction lookups against real rows. */
class TrustStatusIT extends PostgresIntegrationTest {

  private static final AtomicLong PHONE_SEQ = new AtomicLong();
  private static final Clock CLOCK = Clock.systemUTC();
  private static JdbcClient jdbc;
  private static TrustSanctionRepository sanctions;
  private static TrustStatusService status;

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
    sanctions = new TrustSanctionRepository(jdbc);
    status = new TrustStatusService(sanctions, new TrustSubjects(jdbc), CLOCK);
  }

  @Test
  void accountSuspensionBlocksOnlyWhileInForce() {
    long user = insertUser();
    UUID id = UUID.randomUUID();
    Instant now = CLOCK.instant();
    sanctions.insert(
        id,
        sanction(
            SubjectType.USER,
            user,
            null,
            SanctionKind.ACCOUNT_SUSPENSION,
            now.plus(Duration.ofDays(1))),
        user,
        now);

    assertThat(status.accountSuspended(user)).isTrue();
    assertThat(status.sellingSuspended(user)).isTrue();

    sanctions.lift(id, user, now);
    assertThat(status.accountSuspended(user)).isFalse();
  }

  @Test
  void expiredSuspensionNoLongerBlocks() {
    long user = insertUser();
    Instant started = CLOCK.instant().minus(Duration.ofMinutes(1));
    sanctions.insert(
        UUID.randomUUID(),
        sanction(
            SubjectType.USER, user, null, SanctionKind.SELLING_SUSPENSION, started.plusSeconds(30)),
        user,
        started);

    assertThat(status.sellingSuspended(user)).isFalse();
    assertThat(status.accountSuspended(user)).isFalse();
  }

  @Test
  void postingRestrictionBlocksPostingOnly() {
    long user = insertUser();
    Instant now = CLOCK.instant();
    sanctions.insert(
        UUID.randomUUID(),
        sanction(SubjectType.USER, user, null, SanctionKind.POSTING_RESTRICTION, null),
        user,
        now);

    assertThat(status.postingRestricted(user)).isTrue();
    assertThat(status.sellingSuspended(user)).isFalse();
    assertThat(status.accountSuspended(user)).isFalse();
  }

  @Test
  void listingRemovalAppliesToProductOnly() {
    long seller = insertUser();
    long product = insertProduct(seller);
    UUID productPublicId = publicIdOf(product);
    Instant now = CLOCK.instant();
    sanctions.insert(
        UUID.randomUUID(),
        sanction(SubjectType.PRODUCT, seller, product, SanctionKind.LISTING_REMOVAL, null),
        seller,
        now);

    assertThat(status.listingRemoved(productPublicId)).isTrue();
    assertThat(status.accountSuspended(seller)).isFalse();
  }

  @Test
  void unknownProductFailsClosed() {
    assertThat(status.listingRemoved(UUID.randomUUID())).isTrue();
  }

  private static NewSanction sanction(
      SubjectType type, long owner, Long product, SanctionKind kind, Instant expires) {
    return new NewSanction(type, owner, product, kind, "test", null, null, expires);
  }

  private static long insertUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", String.format("+82108%08d", PHONE_SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }

  private static long insertProduct(long seller) {
    long category =
        jdbc.sql("SELECT id FROM categories ORDER BY id LIMIT 1").query(Long.class).single();
    return jdbc.sql(
            """
            INSERT INTO products (public_id, seller_id, category_id, status, title, brand, price_krw)
            VALUES (gen_random_uuid(), :seller, :cat, 'LIVE', 'Bag', 'Kovil', 39000) RETURNING id
            """)
        .param("seller", seller)
        .param("cat", category)
        .query(Long.class)
        .single();
  }

  private static UUID publicIdOf(long product) {
    return jdbc.sql("SELECT public_id FROM products WHERE id = :id")
        .param("id", product)
        .query(UUID.class)
        .single();
  }
}
