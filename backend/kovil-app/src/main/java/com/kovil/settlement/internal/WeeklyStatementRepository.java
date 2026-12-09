package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.SellerWeekLine;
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
                    rs.getString("event_type"), rs.getString("account_code"), rs.getLong("amount")))
        .list();
  }

  /** Per-seller weekly sums of seller_settlement lines created in [from, to). */
  List<SellerWeekLine> sellerLinesBetween(Instant fromInclusive, Instant toExclusive) {
    return jdbc.sql(
            """
            SELECT seller_id,
                   COUNT(*) FILTER (WHERE status <> 'REVERSED') AS orders,
                   COALESCE(SUM(gross_krw) FILTER (WHERE status <> 'REVERSED'), 0) AS gross,
                   COALESCE(SUM(commission_krw) FILTER (WHERE status <> 'REVERSED'), 0) AS commission,
                   COALESCE(SUM(pg_fee_krw) FILTER (WHERE status <> 'REVERSED'), 0) AS pg,
                   COALESCE(SUM(payable_krw - refunded_payable_krw) FILTER (WHERE status = 'PENDING'), 0) AS held,
                   COALESCE(SUM(payable_krw - refunded_payable_krw) FILTER (WHERE status = 'RELEASED'), 0) AS payout
              FROM seller_settlement
             WHERE created_at >= :from AND created_at < :to
             GROUP BY seller_id
             ORDER BY seller_id""")
        .param("from", Timestamp.from(fromInclusive))
        .param("to", Timestamp.from(toExclusive))
        .query(
            (rs, n) ->
                new SellerWeekLine(
                    rs.getLong("seller_id"),
                    rs.getInt("orders"),
                    rs.getLong("gross"),
                    rs.getLong("commission"),
                    rs.getLong("pg"),
                    rs.getLong("held"),
                    rs.getLong("payout")))
        .list();
  }
}
