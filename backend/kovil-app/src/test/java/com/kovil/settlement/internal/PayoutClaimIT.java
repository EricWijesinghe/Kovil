package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** Needs Docker (CI). A second claim within the lease must not see the same payouts. */
class PayoutClaimIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

  private static PayoutRepository repository;
  private static JdbcClient jdbc;
  private static TransactionTemplate tx;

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
    tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
    repository = new PayoutRepository(jdbc);
  }

  @Test
  void leasedRowsAreNotClaimedTwiceUntilTheLeaseLapses() {
    long seller = seedUser();
    long proposer = seedUser();
    UUID journal = UUID.randomUUID();
    // Ledger journals must balance at commit (deferred trigger), so journal and entries go
    // together.
    tx.executeWithoutResult(
        s -> {
          jdbc.sql(
                  "INSERT INTO ledger_journal (id, event_type, source_id) VALUES (:j, 'payout_requested', :s)")
              .param("j", journal)
              .param("s", UUID.randomUUID())
              .update();
          postEntry(journal, "payout_clearing", 1_000L);
          postEntry(journal, "refund_payable", -1_000L);
        });
    UUID payout = UUID.randomUUID();
    jdbc.sql(
            "INSERT INTO payout (id, seller_id, amount_krw, status, proposed_by, approved_by,"
                + " journal_id, decided_at) VALUES (:id, :s, 1000, 'APPROVED', :p, NULL, :j, :d)")
        .param("id", payout)
        .param("s", seller)
        .param("p", proposer)
        .param("j", journal)
        .param("d", java.sql.Timestamp.from(NOW.minusSeconds(3600)))
        .update();

    Instant cutoff = NOW.minusSeconds(300);
    List<PayoutRow> first = repository.claimStale(NOW, cutoff, NOW.plusSeconds(600), 10);
    List<PayoutRow> second = repository.claimStale(NOW, cutoff, NOW.plusSeconds(600), 10);
    List<PayoutRow> afterLease =
        repository.claimStale(NOW.plusSeconds(601), cutoff, NOW.plusSeconds(1201), 10);

    assertThat(first).extracting(PayoutRow::id).contains(payout);
    assertThat(second).extracting(PayoutRow::id).doesNotContain(payout);
    assertThat(afterLease).extracting(PayoutRow::id).contains(payout);
  }

  private static void postEntry(UUID journal, String account, long amountKrw) {
    jdbc.sql(
            "INSERT INTO ledger_entry (id, journal_id, account_code, amount_krw) VALUES (:id, :j, :a, :m)")
        .param("id", UUID.randomUUID())
        .param("j", journal)
        .param("a", account)
        .param("m", amountKrw)
        .update();
  }

  /** A user with a seller profile: the claim query joins seller_profiles to build each row. */
  private static long seedUser() {
    long id =
        jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
            .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
            .query(Long.class)
            .single();
    jdbc.sql(
            "INSERT INTO seller_profiles (user_id, shop_name, status, public_id)"
                + " VALUES (:u, :n, 'APPROVED', :pid)")
        .param("u", id)
        .param("n", "shop-" + id)
        .param("pid", UUID.randomUUID())
        .update();
    return id;
  }
}
