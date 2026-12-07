package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Needs Docker (CI). The database, not the application, must refuse unbalanced or edited journals.
 */
class LedgerConstraintsIntegrationTest extends PostgresIntegrationTest {

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
  }

  @Test
  void balancedJournalCommits() throws SQLException {
    try (Connection c = connection()) {
      c.setAutoCommit(false);
      UUID journal = insertJournal(c, "payment_confirmed", UUID.randomUUID());
      insertEntry(c, journal, "pg_clearing", 1_000L);
      insertEntry(c, journal, "buyer_receivable", -1_000L);

      c.commit();
    }
  }

  @Test
  void unbalancedJournalIsRejectedAtCommit() throws SQLException {
    try (Connection c = connection()) {
      c.setAutoCommit(false);
      UUID journal = insertJournal(c, "payment_confirmed", UUID.randomUUID());
      insertEntry(c, journal, "pg_clearing", 1_000L);
      insertEntry(c, journal, "buyer_receivable", -999L);

      assertThatThrownBy(c::commit).hasMessageContaining("unbalanced");
    }
  }

  @Test
  void postedEntriesCannotBeUpdated() throws SQLException {
    try (Connection c = connection()) {
      c.setAutoCommit(false);
      UUID journal = insertJournal(c, "payment_confirmed", UUID.randomUUID());
      insertEntry(c, journal, "pg_clearing", 500L);
      insertEntry(c, journal, "buyer_receivable", -500L);
      c.commit();

      try (PreparedStatement ps =
          c.prepareStatement("UPDATE ledger_entry SET amount_krw = 1 WHERE amount_krw = 500")) {
        assertThatThrownBy(ps::executeUpdate).hasMessageContaining("append-only");
      }
    }
  }

  private static Connection connection() throws SQLException {
    return DriverManager.getConnection(
        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
  }

  private static UUID insertJournal(Connection c, String eventType, UUID sourceId)
      throws SQLException {
    UUID id = Ids.newUuidV7();
    try (PreparedStatement ps =
        c.prepareStatement(
            "INSERT INTO ledger_journal (id, event_type, source_id) VALUES (?, ?, ?)")) {
      ps.setObject(1, id);
      ps.setString(2, eventType);
      ps.setObject(3, sourceId);
      ps.executeUpdate();
    }
    return id;
  }

  private static void insertEntry(Connection c, UUID journal, String account, long amount)
      throws SQLException {
    try (PreparedStatement ps =
        c.prepareStatement(
            "INSERT INTO ledger_entry (id, journal_id, account_code, amount_krw)"
                + " VALUES (?, ?, ?, ?)")) {
      ps.setObject(1, Ids.newUuidV7());
      ps.setObject(2, journal);
      ps.setString(3, account);
      ps.setLong(4, amount);
      ps.executeUpdate();
    }
  }
}
