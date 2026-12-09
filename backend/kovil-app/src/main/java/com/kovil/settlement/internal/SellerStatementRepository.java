package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.SellerWeeklyStatement;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Writes and reads the per-seller weekly statements. Amounts are KRW. */
@Repository
class SellerStatementRepository {

  private static final String STATEMENT_COLUMNS =
      "w.id, sp.public_id AS seller_public_id, w.week_start, w.week_end, w.payment_krw,"
          + " w.sales_commission_krw, w.payment_commission_krw, w.coupon_point_krw, w.payable_krw,"
          + " w.payout_id FROM weekly_statement w JOIN seller_profiles sp ON sp.user_id = w.seller_id";

  private final JdbcClient jdbc;

  SellerStatementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * One statement per seller with confirmed (RELEASED) lines released in [from, to). Re-running the
   * same week adds nothing for sellers who already have a statement.
   */
  int insertWeek(
      LocalDate weekStart, LocalDate weekEnd, java.time.Instant from, java.time.Instant to) {
    return jdbc.sql(
            """
            INSERT INTO weekly_statement (id, seller_id, week_start, week_end, payment_krw,
                sales_commission_krw, payment_commission_krw, coupon_point_krw, payable_krw)
            SELECT gen_random_uuid(), s.seller_id, :ws, :we, SUM(s.gross_krw), SUM(s.commission_krw),
                SUM(s.pg_fee_krw), SUM(s.coverage_krw),
                SUM(s.gross_krw) - SUM(s.commission_krw) - SUM(s.pg_fee_krw) + SUM(s.coverage_krw)
              FROM seller_settlement s
             WHERE s.status = 'RELEASED' AND s.released_at >= :from AND s.released_at < :to
             GROUP BY s.seller_id
            ON CONFLICT (seller_id, week_start) DO NOTHING""")
        .param("ws", Date.valueOf(weekStart))
        .param("we", Date.valueOf(weekEnd))
        .param("from", java.sql.Timestamp.from(from))
        .param("to", java.sql.Timestamp.from(to))
        .update();
  }

  List<SellerWeeklyStatement> statementsOfWeek(LocalDate weekStart) {
    return jdbc.sql(
            "SELECT " + STATEMENT_COLUMNS + " WHERE w.week_start = :ws ORDER BY w.seller_id")
        .param("ws", Date.valueOf(weekStart))
        .query(SellerStatementRepository::map)
        .list();
  }

  /** Locks the statement row for a payout request. */
  Optional<SellerWeeklyStatement> lock(UUID id) {
    return jdbc.sql("SELECT " + STATEMENT_COLUMNS + " WHERE w.id = :id FOR UPDATE OF w")
        .param("id", id)
        .query(SellerStatementRepository::map)
        .optional();
  }

  void linkPayout(UUID statementId, UUID payoutId) {
    jdbc.sql("UPDATE weekly_statement SET payout_id = :p WHERE id = :id")
        .param("p", payoutId)
        .param("id", statementId)
        .update();
  }

  private static SellerWeeklyStatement map(java.sql.ResultSet rs, int n)
      throws java.sql.SQLException {
    return new SellerWeeklyStatement(
        rs.getObject("id", UUID.class),
        rs.getObject("seller_public_id", UUID.class),
        rs.getDate("week_start").toLocalDate(),
        rs.getDate("week_end").toLocalDate(),
        rs.getLong("payment_krw"),
        rs.getLong("sales_commission_krw"),
        rs.getLong("payment_commission_krw"),
        rs.getLong("coupon_point_krw"),
        rs.getLong("payable_krw"),
        rs.getObject("payout_id", UUID.class));
  }
}
