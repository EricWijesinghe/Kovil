package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class WeeklyStatementRepository {

  record LedgerSum(String eventType, String account, long amountKrw) {}

  /** Released seller lines of one seller in the window (seller_settlement, read-only). */
  record SellerLines(
      long sellerId, long lineCount, long grossKrw, long commissionKrw, long pgFeeKrw) {}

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

  /** PG pass-through fee of the seller lines released in the window (fee is booked at release). */
  long pgFeeReleasedBetween(Instant fromInclusive, Instant toExclusive) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(pg_fee_krw), 0) FROM seller_settlement
             WHERE released_at >= :from AND released_at < :to""")
        .param("from", Timestamp.from(fromInclusive))
        .param("to", Timestamp.from(toExclusive))
        .query(Long.class)
        .single();
  }

  /** Released seller lines per seller in the window, oldest seller id first. */
  List<SellerLines> sellerLinesReleasedBetween(Instant fromInclusive, Instant toExclusive) {
    return jdbc.sql(
            """
            SELECT seller_id, COUNT(*) AS line_count, SUM(gross_krw) AS gross,
                   SUM(commission_krw) AS commission, SUM(pg_fee_krw) AS pg_fee
              FROM seller_settlement
             WHERE released_at >= :from AND released_at < :to
             GROUP BY seller_id ORDER BY seller_id
            """)
        .param("from", Timestamp.from(fromInclusive))
        .param("to", Timestamp.from(toExclusive))
        .query(
            (rs, n) ->
                new SellerLines(
                    rs.getLong("seller_id"),
                    rs.getLong("line_count"),
                    rs.getLong("gross"),
                    rs.getLong("commission"),
                    rs.getLong("pg_fee")))
        .list();
  }

  /** Net postings to seller payable accounts for the given release events in the window. */
  List<LedgerSum> sellerPayablePostedBetween(
      Instant fromInclusive, Instant toExclusive, Collection<String> events) {
    return jdbc.sql(
            """
            SELECT j.event_type, e.account_code, SUM(e.amount_krw) AS amount
              FROM ledger_journal j JOIN ledger_entry e ON e.journal_id = j.id
             WHERE j.posted_at >= :from AND j.posted_at < :to
               AND j.event_type IN (:events)
               AND e.account_code LIKE 'seller_payable:%'
             GROUP BY j.event_type, e.account_code
            """)
        .param("from", Timestamp.from(fromInclusive))
        .param("to", Timestamp.from(toExclusive))
        .param("events", events)
        .query(
            (rs, n) ->
                new LedgerSum(
                    rs.getString("event_type"), rs.getString("account_code"), rs.getLong("amount")))
        .list();
  }

  Optional<WeeklyStatement> find(LocalDate weekStart) {
    return jdbc.sql(
            """
            SELECT week_start, week_end, payment_krw, refund_krw, commission_krw,
                   sales_commission_krw, payment_commission_krw, coupon_point_krw, statement_krw,
                   seller_payable_krw, payout_krw, net_payable_krw, payout_batch_id
              FROM weekly_statement WHERE week_start = :w""")
        .param("w", weekStart)
        .query(
            (rs, n) ->
                new WeeklyStatement(
                    rs.getObject("week_start", LocalDate.class),
                    rs.getObject("week_end", LocalDate.class),
                    rs.getLong("payment_krw"),
                    rs.getLong("refund_krw"),
                    rs.getLong("commission_krw"),
                    rs.getLong("sales_commission_krw"),
                    rs.getLong("payment_commission_krw"),
                    rs.getLong("coupon_point_krw"),
                    rs.getLong("statement_krw"),
                    rs.getLong("seller_payable_krw"),
                    rs.getLong("payout_krw"),
                    rs.getLong("net_payable_krw"),
                    rs.getObject("payout_batch_id", UUID.class),
                    true))
        .optional();
  }

  /** True when this call wrote the row. A week already stored is left as it is. */
  boolean insert(WeeklyStatement s, Long createdBy, Instant now) {
    return jdbc.sql(
                """
            INSERT INTO weekly_statement (week_start, week_end, payment_krw, refund_krw, commission_krw,
                sales_commission_krw, payment_commission_krw, coupon_point_krw, statement_krw,
                seller_payable_krw, payout_krw, net_payable_krw, created_by, created_at)
            VALUES (:ws, :we, :pay, :ref, :com, :sales, :pgfee, :cover, :stmt, :payable, :payout,
                :net, :by, :at)
            ON CONFLICT (week_start) DO NOTHING""")
            .param("ws", s.weekStart())
            .param("we", s.weekEnd())
            .param("pay", s.paymentKrw())
            .param("ref", s.refundKrw())
            .param("com", s.commissionKrw())
            .param("sales", s.salesCommissionKrw())
            .param("pgfee", s.paymentCommissionKrw())
            .param("cover", s.couponPointKrw())
            .param("stmt", s.statementKrw())
            .param("payable", s.sellerPayableKrw())
            .param("payout", s.payoutKrw())
            .param("net", s.netPayableKrw())
            .param("by", createdBy)
            .param("at", Timestamp.from(now))
            .update()
        == 1;
  }

  /** True when the batch was linked; a week already linked to a batch is not changed. */
  boolean linkPayoutBatch(LocalDate weekStart, UUID batchId) {
    return jdbc.sql(
                "UPDATE weekly_statement SET payout_batch_id = :b WHERE week_start = :w AND payout_batch_id IS NULL")
            .param("b", batchId)
            .param("w", weekStart)
            .update()
        == 1;
  }
}
