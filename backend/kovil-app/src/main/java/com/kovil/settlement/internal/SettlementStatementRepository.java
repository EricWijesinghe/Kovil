package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import com.kovil.settlement.api.SettlementDtos.SettlementLineView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only seller_settlement queries for statements. Writes stay in SettlementRepository. */
@Repository
class SettlementStatementRepository {

  record Totals(
      long expectedKrw, long completedKrw, long grossKrw, long commissionKrw, long pgFeeKrw) {}

  /** Published rate changes stay listed this long after publication, unless still upcoming. */
  static final Duration NOTICE_WINDOW = Duration.ofDays(90);

  static final int NOTICE_LIMIT = 50;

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
             WHERE seller_id = :s AND created_at >= :from AND created_at < :to""")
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
                   ) AS seller_coupon_discount_krw,
                   release_at, released_at,
                   (SELECT p.method
                      FROM payment_intent i JOIN payment p ON p.intent_id = i.id
                     WHERE i.order_id = seller_settlement.order_id) AS payment_method
              FROM seller_settlement
             WHERE seller_id = :s AND created_at >= :from AND created_at < :to
             ORDER BY created_at DESC, seller_order_id
             LIMIT :lim""")
        .param("s", sellerId)
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .param("lim", limit)
        .query(SettlementStatementRepository::mapLine)
        .list();
  }

  /** Version 1 is the opening rate, not a change, so it is never a notice. */
  List<FeeNoticeView> feeNotices(Instant now) {
    return jdbc.sql(
            """
            SELECT changes.kind, changes.category_id, cat.names->>'en' AS category_name,
                   cat.slug AS category_slug, changes.method, changes.previous_rate_bp,
                   changes.rate_bp, changes.effective_from, changes.published_at
              FROM (
                SELECT 'SALES' AS kind, version, category_id, NULL::TEXT AS method, rate_bp,
                       effective_from, published_at,
                       LAG(rate_bp) OVER (PARTITION BY category_id ORDER BY version) AS previous_rate_bp
                  FROM fee_policy
                UNION ALL
                SELECT 'PAYMENT', version, NULL::BIGINT, method, rate_bp, effective_from, published_at,
                       LAG(rate_bp) OVER (PARTITION BY method ORDER BY version)
                  FROM payment_method_fee_policy
              ) changes
              LEFT JOIN categories cat ON cat.id = changes.category_id
             WHERE changes.version > 1
               AND (changes.published_at >= :since OR changes.effective_from > :now)
             ORDER BY changes.effective_from DESC
             LIMIT :lim""")
        .param("since", Timestamp.from(now.minus(NOTICE_WINDOW)))
        .param("now", Timestamp.from(now))
        .param("lim", NOTICE_LIMIT)
        .query(
            (rs, n) ->
                new FeeNoticeView(
                    rs.getString("kind"),
                    rs.getObject("category_id", Long.class),
                    rs.getString("category_name") != null
                        ? rs.getString("category_name")
                        : rs.getString("category_slug"),
                    rs.getString("method"),
                    rs.getObject("previous_rate_bp", Integer.class),
                    rs.getInt("rate_bp"),
                    rs.getTimestamp("effective_from").toInstant(),
                    rs.getTimestamp("published_at").toInstant()))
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
        rs.getLong("seller_coupon_discount_krw"),
        instantOrNull(rs, "release_at"),
        instantOrNull(rs, "released_at"),
        rs.getString("payment_method"));
  }

  private static Instant instantOrNull(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
