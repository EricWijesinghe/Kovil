package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The coupon-recovery refund journal on real SQL: the deferred balance trigger must accept the
 * split journal and reject one that does not balance (ADR-MRP-1 rev.1).
 */
class LedgerCouponRecoveryIT extends PostgresIntegrationTest {

  private static final long GROSS = 60_000L;
  private static final long RECOVERY = 10_000L;
  private static final long SELLER_SHARE = 4_000L;

  private static JdbcClient jdbc;
  private static TransactionTemplate tx;
  private static LedgerPoster poster;

  @BeforeAll
  static void setUp() {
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
    poster = new LedgerPoster(new LedgerRepository(jdbc));
  }

  @Test
  void splitRefundJournalIsBalancedAndPostedWithEveryLeg() {
    // Arrange: seller-funded share 4,000 and platform share 6,000 of the 10,000 recovery
    long seller = 700_000L + System.nanoTime() % 100_000L;
    UUID refundId = UUID.randomUUID();

    // Act
    // Production posts inside the caller's transaction; the balance trigger is deferred to commit.
    tx.executeWithoutResult(
        s ->
            poster.postOnce(
                "refund_issued",
                refundId,
                LedgerJournals.refundIssued(seller, GROSS, RECOVERY, SELLER_SHARE)));

    // Assert: four legs, net zero, with the expected amounts per account
    assertThat(legSum(refundId)).isZero();
    assertThat(amount(refundId, "buyer_receivable")).isEqualTo(GROSS);
    assertThat(amount(refundId, "pg_clearing")).isEqualTo(-(GROSS - RECOVERY));
    assertThat(amount(refundId, "platform_fee_revenue")).isEqualTo(-(RECOVERY - SELLER_SHARE));
    assertThat(amount(refundId, "seller_payable:" + seller)).isEqualTo(-SELLER_SHARE);
  }

  @Test
  void databaseRejectsAnUnbalancedRecoveryJournal() {
    // Arrange: buyer leg 60,000 with only 50,000 leaving PG and no recovery leg
    UUID journal = UUID.randomUUID();

    // Act and assert: the deferred trigger fails the commit
    assertThatThrownBy(
            () ->
                tx.executeWithoutResult(
                    s -> {
                      jdbc.sql(
                              "INSERT INTO ledger_journal (id, event_type, source_id)"
                                  + " VALUES (:j, 'refund_issued', :s)")
                          .param("j", journal)
                          .param("s", UUID.randomUUID())
                          .update();
                      leg(journal, "buyer_receivable", GROSS);
                      leg(journal, "pg_clearing", -(GROSS - RECOVERY));
                    }))
        .isInstanceOf(RuntimeException.class);
  }

  private static void leg(UUID journal, String account, long amountKrw) {
    jdbc.sql(
            "INSERT INTO ledger_entry (id, journal_id, account_code, amount_krw)"
                + " VALUES (:id, :j, :a, :m)")
        .param("id", UUID.randomUUID())
        .param("j", journal)
        .param("a", account)
        .param("m", amountKrw)
        .update();
  }

  private static long legSum(UUID sourceId) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(e.amount_krw), 0) FROM ledger_entry e"
                + " JOIN ledger_journal j ON j.id = e.journal_id WHERE j.source_id = :s")
        .param("s", sourceId)
        .query(Long.class)
        .single();
  }

  private static long amount(UUID sourceId, String account) {
    return jdbc.sql(
            "SELECT e.amount_krw FROM ledger_entry e JOIN ledger_journal j ON j.id = e.journal_id"
                + " WHERE j.source_id = :s AND e.account_code = :a")
        .param("s", sourceId)
        .param("a", account)
        .query(Long.class)
        .single();
  }
}
