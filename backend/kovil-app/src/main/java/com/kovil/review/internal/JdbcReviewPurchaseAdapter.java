package com.kovil.review.internal;

import com.kovil.review.api.ReviewPurchasePort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Stand-in for the order-owned ReviewPurchasePort. Read-only SQL over order tables (V11). Delete
 * this adapter when the order module provides its own bean, or the context has two candidates.
 */
@Component
class JdbcReviewPurchaseAdapter implements ReviewPurchasePort {

  private static final String DELIVERED_LINE =
      """
      SELECT o.id AS order_id, so.id AS seller_order_id
        FROM orders o
        JOIN seller_orders so ON so.order_id = o.id
        JOIN order_lines ol ON ol.seller_order_id = so.id
        JOIN product_variant pv ON pv.id = ol.sku_id
        JOIN products p ON p.id = pv.product_id
       WHERE o.buyer_id = :buyer
         AND p.public_id = :product
         AND so.status IN ('DELIVERED', 'PURCHASE_CONFIRMED')
         AND so.delivered_at IS NOT NULL
       ORDER BY so.delivered_at DESC
       LIMIT 1\
      """;

  private final JdbcClient jdbc;

  JdbcReviewPurchaseAdapter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<DeliveredPurchase> findDeliveredPurchase(long buyerId, UUID productPublicId) {
    return jdbc.sql(DELIVERED_LINE)
        .param("buyer", buyerId)
        .param("product", productPublicId)
        .query(
            (rs, n) ->
                new DeliveredPurchase(
                    rs.getObject("order_id", UUID.class),
                    rs.getObject("seller_order_id", UUID.class)))
        .optional();
  }
}
