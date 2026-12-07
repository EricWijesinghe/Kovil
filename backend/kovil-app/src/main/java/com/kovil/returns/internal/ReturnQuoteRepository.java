package com.kovil.returns.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Order facts a return quote needs: lines, committed coupons, and completed returned qty. */
@Repository
class ReturnQuoteRepository {

  private static final UUID NO_RETURN = new UUID(0L, 0L);

  private final JdbcClient jdbc;

  ReturnQuoteRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  record OrderLine(UUID id, UUID sellerOrderId, long sellerId, long unitPriceKrw, int qty) {}

  record CommittedCoupon(
      String couponId, String funding, long sellerId, long minSpendKrw, long discountKrw) {}

  /** True once payment was captured (orders.paid_at is set on PAID). */
  boolean paid(UUID orderId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM orders WHERE id = :order AND paid_at IS NOT NULL)")
        .param("order", orderId)
        .query(Boolean.class)
        .single();
  }

  /** Loyalty points spent at checkout; they reduce the captured amount like a platform coupon. */
  long pointsKrw(UUID orderId) {
    return jdbc.sql("SELECT points_krw FROM orders WHERE id = :order")
        .param("order", orderId)
        .query(Long.class)
        .single();
  }

  boolean ownsOrder(long buyerId, UUID orderId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM orders WHERE id = :order AND buyer_id = :buyer)")
        .param("order", orderId)
        .param("buyer", buyerId)
        .query(Boolean.class)
        .single();
  }

  List<OrderLine> orderLines(UUID orderId) {
    return jdbc.sql(
            """
            SELECT ol.id, ol.seller_order_id, so.seller_id, ol.unit_price_krw, ol.qty
            FROM order_lines ol JOIN seller_orders so ON so.id = ol.seller_order_id
            WHERE ol.order_id = :order
            ORDER BY ol.id
            """)
        .param("order", orderId)
        .query(
            (rs, n) ->
                new OrderLine(
                    rs.getObject("id", UUID.class),
                    rs.getObject("seller_order_id", UUID.class),
                    rs.getLong("seller_id"),
                    rs.getLong("unit_price_krw"),
                    rs.getInt("qty")))
        .list();
  }

  /** Coupons that took effect on the order (committed at payment). */
  /** Coupons that discounted a paid order. A cancel releases them first, so RELEASED counts too. */
  List<CommittedCoupon> committedCoupons(UUID orderId) {
    return jdbc.sql(
            """
            SELECT pc.id, pc.funding, pc.seller_user_id, pc.min_spend_krw, pr.discount_krw
            FROM promo_redemption pr
            JOIN promo_coupon pc ON pc.id = pr.coupon_id
            JOIN orders o ON o.id = pr.order_id
            WHERE pr.order_id = :order
              AND (pr.state = 'COMMITTED' OR (pr.state = 'RELEASED' AND o.paid_at IS NOT NULL))
            ORDER BY pc.id
            """)
        .param("order", orderId)
        .query(
            (rs, n) ->
                new CommittedCoupon(
                    rs.getObject("id", UUID.class).toString(),
                    rs.getString("funding"),
                    rs.getObject("seller_user_id", Long.class) == null
                        ? 0L
                        : rs.getLong("seller_user_id"),
                    rs.getLong("min_spend_krw"),
                    rs.getLong("discount_krw")))
        .list();
  }

  /** Qty already refunded through completed RETURN requests on each line, excluding one id. */
  List<LineQty> completedReturnQty(UUID orderId, UUID excludeReturnId) {
    return jdbc.sql(
            """
            SELECT order_line_id, SUM(qty) AS qty FROM return_request
            WHERE order_id = :order AND kind = 'RETURN' AND status = 'COMPLETED' AND id <> :exclude
            GROUP BY order_line_id
            """)
        .param("order", orderId)
        .param("exclude", excludeReturnId == null ? NO_RETURN : excludeReturnId)
        .query((rs, n) -> new LineQty(rs.getObject("order_line_id", UUID.class), rs.getInt("qty")))
        .list();
  }

  record LineQty(UUID lineId, int qty) {}
}
