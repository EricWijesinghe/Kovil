package com.kovil.settlement.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only ledger aggregation for the weekly statement. Never writes. */
@Repository
class WeeklyStatementRepository {

  /** Net signed amount (positive = debit) of one account under one journal event type. */
  record LedgerSum(String eventType, String account, long amountKrw) {}

  private final JdbcClient jdbc;

  WeeklyStatementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<LedgerSum> sumsPostedBetween(Instant fromInclusive, Instant toExclusive) {
    return jdbc.sql(
            """
            SELECT j.event_type, e.account_code, SUM(e.amount_krw) AS amount
              FROM ledger_journal j JOIN ledger_entry e ON e.journal_id = j.id
             WHERE j.posted_at >= :from AND j.posted_at < :to
             GROUP BY j.event_type, e.account_code""")
        .param("from", Timestamp.from(fromInclusive))
        .param("to", Timestamp.from(toExclusive))
        .query(
            (rs, n) ->
                new LedgerSum(
                    rs.getString("event_type"),
                    rs.getString("account_code"),
                    rs.getLong("amount")))
        .list();
  }
}
