package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Binds Instants through the same SQL the scheduled sweep runs. */
class ReplyDeadlineRepositoryIT extends PostgresIntegrationTest {

  private static final Instant SENT = Instant.parse("2026-12-07T01:00:00Z");
  private static final Instant DUE = Instant.parse("2026-12-09T07:00:00Z");

  private static ReplyDeadlineRepository repository;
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
    repository = new ReplyDeadlineRepository(jdbc);
  }

  @Test
  void buyerMessageStartsClockThenSweepBreachesAndEscalates() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);

    repository.applyMessage(thread, buyer, DUE);
    assertThat(dueAt(thread)).isEqualTo(DUE);

    assertThat(repository.markBreached(DUE.minusSeconds(1))).isZero();
    assertThat(repository.markBreached(DUE.plusSeconds(1))).isEqualTo(1);
    assertThat(repository.markBreached(DUE.plusSeconds(60))).isZero();

    assertThat(repository.escalations(10))
        .anySatisfy(e -> assertThat(e.threadId()).isEqualTo(thread));
  }

  @Test
  void sellerReplyStopsClockAndClearsEscalation() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);
    repository.applyMessage(thread, buyer, DUE);
    repository.markBreached(DUE.plusSeconds(1));

    repository.applyMessage(thread, seller, SENT);

    assertThat(repository.escalations(10)).noneMatch(e -> e.threadId().equals(thread));
    assertThat(
            jdbc.sql("SELECT reply_due_at IS NULL FROM chat_thread WHERE id = :id")
                .param("id", thread)
                .query(Boolean.class)
                .single())
        .isTrue();
  }

  @Test
  void claimHelpEscalatesThreadOnceAndKeepsFirstMark() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);

    assertThat(repository.markClaimHelp(buyer, seller, SENT)).isEqualTo(1);
    assertThat(repository.markClaimHelp(buyer, seller, DUE)).isZero();

    assertThat(repository.escalations(10))
        .anySatisfy(
            e -> {
              assertThat(e.threadId()).isEqualTo(thread);
              assertThat(e.delayedAt()).isEqualTo(SENT);
            });
  }

  @Test
  void escalationWithoutSellerProfileHasNoSellerPublicId() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);
    repository.applyMessage(thread, buyer, DUE);
    repository.markBreached(DUE.plusSeconds(1));

    assertThat(repository.escalations(10))
        .filteredOn(e -> e.threadId().equals(thread))
        .singleElement()
        .satisfies(e -> assertThat(e.sellerPublicId()).isNull());
  }

  private static Instant dueAt(UUID thread) {
    return jdbc.sql("SELECT reply_due_at FROM chat_thread WHERE id = :id")
        .param("id", thread)
        .query((rs, n) -> rs.getTimestamp(1).toInstant())
        .single();
  }

  private static UUID seedThread(long buyer, long seller) {
    UUID id = UUID.randomUUID();
    jdbc.sql("INSERT INTO chat_thread (id, buyer_id, seller_id) VALUES (:id, :b, :s)")
        .param("id", id)
        .param("b", buyer)
        .param("s", seller)
        .update();
    return id;
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
