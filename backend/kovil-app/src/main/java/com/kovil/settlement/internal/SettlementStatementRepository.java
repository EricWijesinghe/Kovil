package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.SettlementLineView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only seller_settlement queries for statements. Writes stay in SettlementRepository. */
@Repository
class SettlementStatementRepository {

  record Totals(
      long expectedKrw, long completedKrw, long grossKrw, long commissionKrw, long pgFeeKrw) {}

  private final JdbcClient jdbc;

  SettlementStatementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Totals totals(long sellerId, Instant from, Instant to) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(CASE WHEN status <> 'REVERSED'
                       THEN payable_krw - refunded_payable_krw END), 0) AS expected,
                   COALESCE(SUM(CASE WHEN status = 'RELEASED'
                       THEN payable_krw - refunded_payable_krw END), 0) AS completed,
                   COALESCE(SUM(CASE WHEN status <> 'REVERSED' THEN gross_krw END), 0) AS gross,
                   COALESCE(SUM(CASE WHEN status <> 'REVERSED' THEN commission_krw END), 0) AS commission,
                   COALESCE(SUM(CASE WHEN status <> 'REVERSED' THEN pg_fee_krw END), 0) AS pg
              FROM seller_settlement
             WHERE seller_id = :s AND created_at >= :from AND created_at < :to\
            """)
        .param("s", sellerId)
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(
            (rs, n) ->
                new Totals(
                    rs.getLong("expected"),
                    rs.getLong("completed"),
                    rs.getLong("gross"),
                    rs.getLong("commission"),
                    rs.getLong("pg")))
        .single();
  }

  List<SettlementLineView> lines(long sellerId, Instant from, Instant to, int limit) {
    return jdbc.sql(
            """
            SELECT seller_order_id, order_id, created_at, status, gross_krw, commission_krw,
                   pg_fee_krw, payable_krw, refunded_payable_krw, commission_rate_bp, pg_fee_rate_bp,
                   (SELECT COALESCE(SUM(r.discount_krw), 0)
                      FROM promo_redemption r
                      JOIN promo_coupon c ON c.id = r.coupon_id
                     WHERE r.order_id = seller_settlement.order_id AND r.state = 'COMMITTED'
                       AND c.funding = 'SELLER' AND c.seller_user_id = seller_settlement.seller_id
                   ) AS seller_coupon_discount_krw
              FROM seller_settlement
             WHERE seller_id = :s AND created_at >= :from AND created_at < :to
             ORDER BY created_at DESC, seller_order_id
             LIMIT :lim\
            """)
        .param("s", sellerId)
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .param("lim", limit)
        .query(SettlementStatementRepository::mapLine)
        .list();
  }

  private static SettlementLineView mapLine(ResultSet rs, int n) throws SQLException {
    return new SettlementLineView(
        rs.getObject("seller_order_id", java.util.UUID.class),
        rs.getObject("order_id", java.util.UUID.class),
        rs.getTimestamp("created_at").toInstant(),
        rs.getString("status"),
        rs.getLong("gross_krw"),
        rs.getLong("commission_krw"),
        rs.getLong("pg_fee_krw"),
        rs.getLong("payable_krw"),
        rs.getLong("refunded_payable_krw"),
        rs.getInt("commission_rate_bp"),
        rs.getInt("pg_fee_rate_bp"),
        rs.getLong("seller_coupon_discount_krw"));
  }
}
