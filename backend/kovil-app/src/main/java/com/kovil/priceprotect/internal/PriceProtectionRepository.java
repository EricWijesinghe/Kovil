package com.kovil.priceprotect.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL only. Reads order and catalog rows for the price-protection rules. */
@Repository
class PriceProtectionRepository {

  private static final String LINE_SELECT =
      """
      SELECT ol.id AS line_id, ol.unit_price_krw AS paid_unit_price, p.price_krw AS current_unit_price,
             ol.qty,
             EXISTS (SELECT 1 FROM price_protection_claim c WHERE c.order_line_id = ol.id) AS claimed
        FROM order_lines ol
        JOIN orders o ON o.id = ol.order_id
        JOIN product_variant v ON v.id = ol.sku_id
        JOIN products p ON p.id = v.product_id
       WHERE o.paid_at IS NOT NULL AND o.paid_at >= :since
      """;

  private final JdbcClient jdbc;

  PriceProtectionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Serializes claims per buyer so the monthly cap cannot be overrun. */
  void lockBuyer(long buyerId) {
    jdbc.sql(
            "SELECT COUNT(*) FROM (SELECT pg_advisory_xact_lock(hashtext('price_protection:' || :buyer))) x")
        .param("buyer", buyerId)
        .query(Long.class)
        .single();
  }

  Optional<ClaimableLine> findClaimable(long buyerId, UUID lineId, Instant since) {
    return jdbc.sql(LINE_SELECT + " AND ol.id = :lineId AND o.buyer_id = :buyer")
        .param("since", Timestamp.from(since))
        .param("lineId", lineId)
        .param("buyer", buyerId)
        .query(
            (rs, n) ->
                new ClaimableLine(
                    rs.getObject("line_id", UUID.class),
                    rs.getLong("paid_unit_price"),
                    rs.getLong("current_unit_price"),
                    rs.getInt("qty"),
                    rs.getBoolean("claimed")))
        .optional();
  }

  long creditUsedSince(long buyerId, Instant monthStart) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(credit_krw), 0)::bigint FROM price_protection_claim"
                + " WHERE buyer_id = :buyer AND created_at >= :monthStart")
        .param("buyer", buyerId)
        .param("monthStart", Timestamp.from(monthStart))
        .query(Long.class)
        .single();
  }

  /** Returns true when a new claim row was written; false when the line was already claimed. */
  boolean insertClaim(
      UUID id, long buyerId, UUID lineId, long paidUnit, long currentUnit, long credit) {
    int rows =
        jdbc.sql(
                """
                INSERT INTO price_protection_claim (id, buyer_id, order_line_id,
                    paid_unit_price_krw, current_unit_price_krw, credit_krw)
                VALUES (:id, :buyer, :lineId, :paid, :current, :credit)
                ON CONFLICT (order_line_id) DO NOTHING
                """)
            .param("id", id)
            .param("buyer", buyerId)
            .param("lineId", lineId)
            .param("paid", paidUnit)
            .param("current", currentUnit)
            .param("credit", credit)
            .update();
    return rows == 1;
  }

  /** Buyers with an unclaimed paid line in the window whose unit price is above the new price. */
  List<Long> dropRecipients(UUID productId, long newPrice, Instant since) {
    return jdbc.sql(
            """
            SELECT DISTINCT o.buyer_id
              FROM order_lines ol
              JOIN orders o ON o.id = ol.order_id
              JOIN product_variant v ON v.id = ol.sku_id
              JOIN products p ON p.id = v.product_id
             WHERE p.public_id = :productId AND ol.unit_price_krw > :newPrice
               AND o.paid_at IS NOT NULL AND o.paid_at >= :since
               AND NOT EXISTS (SELECT 1 FROM price_protection_claim c WHERE c.order_line_id = ol.id)
            """)
        .param("productId", productId)
        .param("newPrice", newPrice)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .list();
  }

  /**
   * Takes back the unreversed claims on a seller order's lines, or on every line of an order when
   * sellerOrderId is null. Returns the claims taken back so the caller can post the reversals.
   */
  List<Claim> reverseClaims(UUID sellerOrderId, UUID orderId) {
    String scope = sellerOrderId != null ? "ol.seller_order_id = :scope" : "ol.order_id = :scope";
    String sql =
        "UPDATE price_protection_claim c SET reversed_at = now() FROM order_lines ol"
            + " WHERE ol.id = c.order_line_id AND c.reversed_at IS NULL AND "
            + scope
            + " RETURNING c.id, c.buyer_id, c.credit_krw";
    return jdbc.sql(sql)
        .param("scope", sellerOrderId != null ? sellerOrderId : orderId)
        .query(
            (rs, n) ->
                new Claim(
                    rs.getObject("id", UUID.class),
                    rs.getLong("buyer_id"),
                    rs.getLong("credit_krw")))
        .list();
  }

  record Claim(UUID id, long buyerId, long creditKrw) {}
}
