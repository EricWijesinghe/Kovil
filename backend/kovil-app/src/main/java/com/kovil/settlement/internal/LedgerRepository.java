package com.kovil.settlement.internal;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only ledger access. Every query is parameterized. */
@Repository
class LedgerRepository {

  private final JdbcClient jdbc;

  LedgerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean journalExists(String eventType, UUID sourceId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM ledger_journal WHERE event_type = :t AND source_id = :s)")
        .param("t", eventType)
        .param("s", sourceId)
        .query(Boolean.class)
        .single();
  }

  void insertJournal(UUID id, String eventType, UUID sourceId) {
    jdbc.sql("INSERT INTO ledger_journal (id, event_type, source_id) VALUES (:id, :t, :s)")
        .param("id", id)
        .param("t", eventType)
        .param("s", sourceId)
        .update();
  }

  void insertEntry(UUID journalId, UUID id, String account, long amountKrw) {
    jdbc.sql(
            "INSERT INTO ledger_entry (id, journal_id, account_code, amount_krw)"
                + " VALUES (:id, :j, :a, :m)")
        .param("id", id)
        .param("j", journalId)
        .param("a", account)
        .param("m", amountKrw)
        .update();
  }

  /** Seller payable accounts are created on first use; the fixed accounts are seeded in V14. */
  void ensureSellerAccount(String code) {
    jdbc.sql(
            "INSERT INTO ledger_account (code, normal_side) VALUES (:c, 'CR')"
                + " ON CONFLICT (code) DO NOTHING")
        .param("c", code)
        .update();
  }

  /** Signed sum: positive means net debit. Credit-normal accounts read negative. */
  long balance(String account) {
    return jdbc.sql("SELECT COALESCE(SUM(amount_krw), 0) FROM ledger_entry WHERE account_code = :a")
        .param("a", account)
        .query(Long.class)
        .single();
  }

  /** Seller balance as a positive credit amount (seller payable is credit-normal). */
  long payableKrw(long sellerId) {
    return -balance(LedgerAccounts.sellerPayable(sellerId));
  }

  long unbalancedJournalCount() {
    return jdbc.sql(
            "SELECT COUNT(*) FROM (SELECT journal_id FROM ledger_entry GROUP BY journal_id"
                + " HAVING SUM(amount_krw) <> 0) broken")
        .query(Long.class)
        .single();
  }
}
