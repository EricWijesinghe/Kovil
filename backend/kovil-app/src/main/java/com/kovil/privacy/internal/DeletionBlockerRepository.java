package com.kovil.privacy.internal;

import com.kovil.privacy.api.DeletionBlockersView;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DeletionBlockerRepository {

  private final JdbcClient jdbc;

  DeletionBlockerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * One round trip: open orders, open return claims, points balance and unused wallet coupons, plus
   * the points and coupons that lapse at or before {@code expiresBy}.
   */
  DeletionBlockersView load(long userId, Instant expiresBy) {
    return jdbc.sql(
            """
            SELECT
              (SELECT count(*) FROM orders WHERE buyer_id = :id
                 AND status IN ('PAID','PREPARING','SHIPPED','DELIVERED')) AS open_orders,
              (SELECT count(*) FROM return_request WHERE buyer_id = :id
                 AND status IN ('REQUESTED','APPROVED','PICKUP_SCHEDULED','RECEIVED')) AS open_claims,
              (SELECT coalesce(max(balance), 0) FROM points_account WHERE user_id = :id) AS points,
              (SELECT count(*) FROM promo_wallet w WHERE w.user_id = :id
                 AND NOT EXISTS (SELECT 1 FROM promo_redemption r
                                  WHERE r.coupon_id = w.coupon_id AND r.user_id = w.user_id)) AS coupons,
              (SELECT coalesce(sum(l.remaining), 0) FROM points_lot l WHERE l.user_id = :id
                 AND l.remaining > 0 AND l.expires_at <= :until) AS expiring_points,
              (SELECT count(*) FROM promo_wallet w JOIN promo_coupon c ON c.id = w.coupon_id
                 WHERE w.user_id = :id AND c.ends_at <= :until
                 AND NOT EXISTS (SELECT 1 FROM promo_redemption r
                                  WHERE r.coupon_id = w.coupon_id AND r.user_id = w.user_id)) AS expiring_coupons
            """)
        .param("id", userId)
        .param("until", Timestamp.from(expiresBy))
        .query(
            (rs, row) ->
                DeletionBlockersView.of(
                    rs.getInt("open_orders"),
                    rs.getInt("open_claims"),
                    rs.getLong("points"),
                    rs.getInt("coupons"),
                    rs.getLong("expiring_points"),
                    rs.getInt("expiring_coupons")))
        .single();
  }
}
