package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.JournalSummary;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only queries for the daily reconciliation report. Days are Asia/Seoul. */
@Repository
class ReconciliationRepository {

  // Trailing space: the text block that follows starts directly after this fragment.
  private static final String DAY = "(%s AT TIME ZONE 'Asia/Seoul')::date = :d ";

  private final JdbcClient jdbc;

  ReconciliationRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<JournalSummary> dailySummary(LocalDate day) {
    return jdbc.sql(
            """
            SELECT j.event_type, COUNT(DISTINCT j.id) AS journals,
                   COALESCE(SUM(e.amount_krw) FILTER (WHERE e.account_code = 'pg_clearing'), 0) AS pg
              FROM ledger_journal j JOIN ledger_entry e ON e.journal_id = j.id
             WHERE"""
                + " "
                + String.format(DAY, "j.posted_at")
                + """
             GROUP BY j.event_type ORDER BY j.event_type""")
        .param("d", java.sql.Date.valueOf(day))
        .query(
            (rs, n) ->
                new JournalSummary(
                    rs.getString("event_type"), rs.getLong("journals"), rs.getLong("pg")))
        .list();
  }

  /** P3 payment rows approved on the day, in KRW. */
  long paymentsApprovedOn(LocalDate day) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(amount_krw), 0) FROM payment WHERE "
                + String.format(DAY, "approved_at"))
        .param("d", java.sql.Date.valueOf(day))
        .query(Long.class)
        .single();
  }
}
