package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Outbox claims are due-only and dedupe is first-writer-wins. */
class EventOutboxIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static EventOutboxRepository outbox;
  private static ProcessedMessageRepository processed;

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
    outbox = new EventOutboxRepository(jdbc);
    processed = new ProcessedMessageRepository(jdbc);
  }

  @Test
  void claimsOnlyDueQueuedRowsAndLeasesThem() {
    UUID id = UUID.randomUUID();
    outbox.insert(id, "notify", "https://q/notify", "type.Shipped", "{\"id\":\"" + id + "\"}");
    Instant now = Instant.now();

    assertThat(outbox.claimDue(now, now.plusSeconds(300), 10))
        .extracting(EventOutboxRepository.OutboxRow::id)
        .contains(id);
    assertThat(outbox.claimDue(now, now.plusSeconds(300), 10))
        .extracting(EventOutboxRepository.OutboxRow::id)
        .doesNotContain(id);
  }

  @Test
  void dedupeClaimsEachMessageOnce() {
    UUID message = UUID.randomUUID();

    assertThat(processed.markIfNew("notify", message)).isTrue();
    assertThat(processed.markIfNew("notify", message)).isFalse();
    assertThat(processed.markIfNew("search", message)).isTrue();
  }
}
