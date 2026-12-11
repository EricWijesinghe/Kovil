package com.kovil.benefits.internal;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Monthly sums over the coupon, points and ledger tables. Read-only. */
@Repository
class BenefitsRepository {

  private final JdbcClient jdbc;

  BenefitsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Platform-funded coupon discounts committed in the window. */
  long couponCostKrw(Instant from, Instant to) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(r.discount_krw), 0)::bigint FROM promo_redemption r
              JOIN promo_coupon c ON c.id = r.coupon_id
             WHERE c.funding = 'PLATFORM' AND r.state = 'COMMITTED'
               AND r.created_at >= :from AND r.created_at < :to""")
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(Long.class)
        .single();
  }

  /** Points earned from reviews and OOTD posts in the window. */
  long pointsCost(Instant from, Instant to) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(points), 0)::bigint FROM points_journal
             WHERE kind IN ('EARN_REVIEW', 'EARN_OOTD')
               AND created_at >= :from AND created_at < :to""")
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(Long.class)
        .single();
  }

  /** Signed sum of fee revenue posted when orders were confirmed; negate for revenue. */
  long commissionSignedSumKrw(Instant from, Instant to) {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(e.amount_krw), 0)::bigint FROM ledger_entry e
              JOIN ledger_journal j ON j.id = e.journal_id
             WHERE e.account_code = 'platform_fee_revenue' AND j.event_type = 'order_confirmed'
               AND e.posted_at >= :from AND e.posted_at < :to""")
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(Long.class)
        .single();
  }
}
