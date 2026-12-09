package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Member sanctions: a posting limit or suspension blocks writes until it expires or is lifted. */
class CommunityModerationRepositoryIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final AtomicLong PHONE = new AtomicLong(System.nanoTime() % 100_000_000L);

  private static JdbcClient jdbc;
  private static CommunityModerationRepository repo;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DriverManagerDataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new CommunityModerationRepository(jdbc);
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + String.format("%08d", PHONE.incrementAndGet()))
        .query(Long.class)
        .single();
  }

  @Test
  void postingLimitBlocksUntilItExpires() {
    long member = newUser();
    long staff = newUser();
    repo.insertSanction(member, "POSTING_LIMIT", "spam", NOW.plusSeconds(60), staff, NOW);

    assertThat(repo.isRestricted(member, NOW)).isTrue();
    assertThat(repo.isRestricted(member, NOW.plusSeconds(61))).isFalse();
  }

  @Test
  void suspensionBlocksUntilLifted() {
    long member = newUser();
    long staff = newUser();
    repo.insertSanction(member, "SUSPENSION", "abuse", null, staff, NOW);

    assertThat(repo.isRestricted(member, NOW.plusSeconds(10_000_000))).isTrue();
    assertThat(repo.liftActive(member, NOW)).isTrue();
    assertThat(repo.isRestricted(member, NOW)).isFalse();
    assertThat(repo.liftActive(member, NOW)).isFalse();
  }

  @Test
  void newSanctionReplacesTheActiveOneAfterLifting() {
    long member = newUser();
    long staff = newUser();
    repo.insertSanction(member, "POSTING_LIMIT", "first", NOW.plusSeconds(60), staff, NOW);
    repo.liftActive(member, NOW);
    repo.insertSanction(member, "SUSPENSION", "second", null, staff, NOW);

    assertThat(repo.isRestricted(member, NOW)).isTrue();
  }

  @Test
  void unknownMemberIsNotRestricted() {
    assertThat(repo.isRestricted(newUser(), NOW)).isFalse();
  }
}
