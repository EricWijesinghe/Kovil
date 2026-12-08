package com.kovil.privacy.internal;

import com.kovil.privacy.api.DeletionBlockersView;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DeletionBlockerRepository {

  private final JdbcClient jdbc;

  DeletionBlockerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** One round trip: open orders, open return claims, points balance and unused wallet coupons. */
  DeletionBlockersView load(long userId) {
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
                                  WHERE r.coupon_id = w.coupon_id AND r.user_id = w.user_id)) AS coupons
            """)
        .param("id", userId)
        .query(
            (rs, row) ->
                DeletionBlockersView.of(
                    rs.getInt("open_orders"),
                    rs.getInt("open_claims"),
                    rs.getLong("points"),
                    rs.getInt("coupons")))
        .single();
  }
}
