package com.kovil.settlement.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** seller_settlement rows plus a read of the P3 seller_orders lines. */
@Repository
class SettlementRepository {

  /** One seller group of an order: item subtotal plus the buyer shipping fee it was charged. */
  record SellerOrderLine(UUID sellerOrderId, long sellerId, long subtotalKrw, long shippingKrw) {}

  /** Item total of one seller order in one product category (null when the product is gone). */
  record CategoryAmount(UUID sellerOrderId, Long categoryId, long amountKrw) {}

  /** How a confirmed payment was made, enough to pick its payment fee rate. */
  record PaidWith(String method, String cardBrand, Boolean domesticCard) {}

  /** Original split plus cumulative refunded amounts; remaining* is what is still owed. */
  record SettlementRow(
      UUID sellerOrderId,
      long sellerId,
      String status,
      FeeSplit split,
      long refundedPayableKrw,
      long refundedFeeKrw) {

    long refundedKrw() {
      return refundedPayableKrw + refundedFeeKrw;
    }

    long remainingGrossKrw() {
      return split.grossKrw() - refundedKrw();
    }

    long remainingPayableKrw() {
      return split.payableKrw() - refundedPayableKrw;
    }

    long remainingFeeKrw() {
      return split.feeKrw() - refundedFeeKrw;
    }
  }

  private static final String ROW_COLUMNS =
      "seller_order_id, seller_id, status, gross_krw, commission_krw, pg_fee_krw, payable_krw,"
          + " refunded_payable_krw, refunded_fee_krw";

  private final JdbcClient jdbc;

  SettlementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<SellerOrderLine> sellerOrders(UUID orderId) {
    return jdbc.sql(
            "SELECT id, seller_id, subtotal_krw, shipping_krw FROM seller_orders"
                + " WHERE order_id = :o ORDER BY id")
        .param("o", orderId)
        .query(
            (rs, n) ->
                new SellerOrderLine(
                    rs.getObject("id", UUID.class),
                    rs.getLong("seller_id"),
                    rs.getLong("subtotal_krw"),
                    rs.getLong("shipping_krw")))
        .list();
  }

  /** Buyer shipping charged on one seller order; 0 when the row is missing. */
  long shippingKrw(UUID sellerOrderId) {
    return jdbc.sql("SELECT shipping_krw FROM seller_orders WHERE id = :id")
        .param("id", sellerOrderId)
        .query(Long.class)
        .optional()
        .orElse(0L);
  }

  /** Line totals of the order grouped by seller order and the product's category. */
  List<CategoryAmount> itemsByCategory(UUID orderId) {
    return jdbc.sql(
            """
            SELECT ol.seller_order_id, p.category_id, SUM(ol.line_total_krw) AS amount
              FROM order_lines ol
              LEFT JOIN product_variant v ON v.id = ol.sku_id
              LEFT JOIN products p ON p.id = v.product_id
             WHERE ol.order_id = :o
             GROUP BY ol.seller_order_id, p.category_id
             ORDER BY ol.seller_order_id, p.category_id NULLS LAST""")
        .param("o", orderId)
        .query(
            (rs, n) ->
                new CategoryAmount(
                    rs.getObject("seller_order_id", UUID.class),
                    rs.getObject("category_id", Long.class),
                    rs.getLong("amount")))
        .list();
  }

  Optional<PaidWith> paidWith(UUID paymentId) {
    return jdbc.sql("SELECT method, card_brand, is_domestic_card FROM payment WHERE id = :id")
        .param("id", paymentId)
        .query(
            (rs, n) ->
                new PaidWith(
                    rs.getString("method"),
                    rs.getString("card_brand"),
                    rs.getObject("is_domestic_card", Boolean.class)))
        .optional();
  }

  void insertPending(
      UUID sellerOrderId, UUID orderId, long sellerId, FeePolicy policy, FeeSplit s) {
    jdbc.sql(
            """
            INSERT INTO seller_settlement (seller_order_id, order_id, seller_id, fee_policy_id,
                gross_krw, commission_krw, pg_fee_krw, payable_krw,
                commission_rate_bp, pg_fee_rate_bp)
            VALUES (:so, :o, :s, :p, :g, :c, :f, :pay, :cr, :fr)
            ON CONFLICT (seller_order_id) DO NOTHING""")
        .param("so", sellerOrderId)
        .param("o", orderId)
        .param("s", sellerId)
        .param("p", policy.id())
        .param("g", s.grossKrw())
        .param("c", s.commissionKrw())
        .param("f", s.pgFeeKrw())
        .param("pay", s.payableKrw())
        .param("cr", policy.rateBp())
        .param("fr", policy.pgPassThroughBp())
        .update();
  }

  Optional<SettlementRow> lockRow(UUID sellerOrderId) {
    return jdbc.sql(
            "SELECT "
                + ROW_COLUMNS
                + " FROM seller_settlement WHERE seller_order_id = :id"
                + " FOR UPDATE")
        .param("id", sellerOrderId)
        .query(SettlementRepository::mapRow)
        .optional();
  }

  void markReleased(UUID sellerOrderId, Instant at) {
    jdbc.sql(
            "UPDATE seller_settlement SET status = 'RELEASED', released_at = :at"
                + " WHERE seller_order_id = :id")
        .param("at", Timestamp.from(at))
        .param("id", sellerOrderId)
        .update();
  }

  void applyRefund(UUID sellerOrderId, long payableKrw, long feeKrw, String status) {
    jdbc.sql(
            "UPDATE seller_settlement SET status = :st,"
                + " refunded_payable_krw = refunded_payable_krw + :p,"
                + " refunded_fee_krw = refunded_fee_krw + :f"
                + " WHERE seller_order_id = :id")
        .param("st", status)
        .param("p", payableKrw)
        .param("f", feeKrw)
        .param("id", sellerOrderId)
        .update();
  }

  /** Delivery seen: payable becomes due D+N after delivery (ADR-032). */
  void scheduleRelease(UUID sellerOrderId, Instant releaseAt) {
    jdbc.sql(
            "UPDATE seller_settlement SET release_at = :r"
                + " WHERE seller_order_id = :id AND status = 'PENDING'")
        .param("r", Timestamp.from(releaseAt))
        .param("id", sellerOrderId)
        .update();
  }

  List<UUID> dueIds(Instant now, int limit) {
    return jdbc.sql(
            """
            SELECT seller_order_id FROM seller_settlement
             WHERE status = 'PENDING' AND release_at <= :now
             ORDER BY release_at LIMIT :lim""")
        .param("now", Timestamp.from(now))
        .param("lim", limit)
        .query(UUID.class)
        .list();
  }

  long pendingPayableKrw(long sellerId) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(payable_krw - refunded_payable_krw), 0) FROM seller_settlement"
                + " WHERE seller_id = :s AND status = 'PENDING'")
        .param("s", sellerId)
        .query(Long.class)
        .single();
  }

  private static SettlementRow mapRow(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
    FeeSplit split =
        new FeeSplit(
            rs.getLong("gross_krw"),
            rs.getLong("commission_krw"),
            rs.getLong("pg_fee_krw"),
            rs.getLong("payable_krw"));
    return new SettlementRow(
        rs.getObject("seller_order_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getString("status"),
        split,
        rs.getLong("refunded_payable_krw"),
        rs.getLong("refunded_fee_krw"));
  }
}
