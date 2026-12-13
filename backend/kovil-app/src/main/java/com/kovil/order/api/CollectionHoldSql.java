package com.kovil.order.api;

import java.util.regex.Pattern;

/**
 * BR-22 hold predicate: a DELIVERED seller order whose latest waybill (the one the anomaly monitor
 * reads) was delivered without any carrier pickup or transit event is held from automatic 구매확정 and
 * from settlement release until staff release it (seller_orders.collection_hold_released_at).
 * Shared by shipping and settlement so the rule lives in one place and matches the
 * DELIVERED_NO_COLLECTION anomaly.
 */
public final class CollectionHoldSql {

  private static final Pattern COLUMN =
      Pattern.compile("[a-z_][a-z0-9_]{0,30}(\\.[a-z_][a-z0-9_]{0,30})?");

  private CollectionHoldSql() {}

  /** " AND NOT (held)" for the seller order id in {@code sellerOrderIdColumn}. */
  public static String notHeld(String sellerOrderIdColumn) {
    return " AND NOT " + held(sellerOrderIdColumn);
  }

  /**
   * "(held)" as a boolean SQL expression for the seller order id in {@code sellerOrderIdColumn}.
   */
  public static String held(String sellerOrderIdColumn) {
    if (sellerOrderIdColumn == null || !COLUMN.matcher(sellerOrderIdColumn).matches()) {
      throw new IllegalArgumentException("seller order id must be a plain SQL column reference");
    }
    String id = sellerOrderIdColumn;
    return "(EXISTS (SELECT 1 FROM seller_orders hr WHERE hr.id = "
        + id
        + " AND hr.status = 'DELIVERED' AND hr.collection_hold_released_at IS NULL)"
        + " AND EXISTS (SELECT 1 FROM (SELECT hs.id, hs.status FROM shipment hs"
        + " WHERE hs.seller_order_id = "
        + id
        + " ORDER BY hs.created_at DESC LIMIT 1) ls WHERE ls.status = 'DELIVERED'"
        + " AND NOT EXISTS (SELECT 1 FROM shipment_event he WHERE he.shipment_id = ls.id"
        + " AND he.status IN ('IN_TRANSIT', 'OUT_FOR_DELIVERY'))))";
  }
}
