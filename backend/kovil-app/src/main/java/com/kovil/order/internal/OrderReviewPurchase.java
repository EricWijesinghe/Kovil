package com.kovil.order.internal;

import com.kovil.review.api.ReviewPurchasePort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Order-owned verified-purchase lookup. Read-only SQL over the order tables. */
@Component
class OrderReviewPurchase implements ReviewPurchasePort {

  private static final String DELIVERED_LINE =
      """
      SELECT o.id AS order_id, so.id AS seller_order_id,
             SUM(ol.line_total_krw) AS paid_krw, so.delivered_at
        FROM orders o
        JOIN seller_orders so ON so.order_id = o.id
        JOIN order_lines ol ON ol.seller_order_id = so.id
        JOIN product_variant pv ON pv.id = ol.sku_id
        JOIN products p ON p.id = pv.product_id
       WHERE o.buyer_id = :buyer
         AND p.public_id = :product
         AND so.status IN ('DELIVERED', 'PURCHASE_CONFIRMED')
         AND so.delivered_at IS NOT NULL
       GROUP BY o.id, so.id, so.delivered_at
       ORDER BY so.delivered_at DESC
       LIMIT 1\
      """;

  private static final String DELIVERED_PRODUCTS =
      """
      SELECT p.public_id, p.title, p.price_krw, MAX(so.delivered_at) AS delivered_at
        FROM orders o
        JOIN seller_orders so ON so.order_id = o.id
        JOIN order_lines ol ON ol.seller_order_id = so.id
        JOIN product_variant pv ON pv.id = ol.sku_id
        JOIN products p ON p.id = pv.product_id
       WHERE o.buyer_id = :buyer
         AND so.status IN ('DELIVERED', 'PURCHASE_CONFIRMED')
         AND so.delivered_at IS NOT NULL
       GROUP BY p.id, p.public_id, p.title, p.price_krw
       ORDER BY delivered_at DESC
       LIMIT 50\
      """;

  private final JdbcClient jdbc;

  OrderReviewPurchase(JdbcClient jdbc) {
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
                    rs.getObject("seller_order_id", UUID.class),
                    rs.getLong("paid_krw")))
        .optional();
  }

  @Override
  public List<DeliveredProduct> deliveredProducts(long buyerId) {
    return jdbc.sql(DELIVERED_PRODUCTS)
        .param("buyer", buyerId)
        .query(
            (rs, n) ->
                new DeliveredProduct(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("title"),
                    rs.getLong("price_krw"),
                    rs.getTimestamp("delivered_at").toInstant()))
        .list();
  }
}
