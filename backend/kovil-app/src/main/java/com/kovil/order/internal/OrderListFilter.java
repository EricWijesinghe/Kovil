package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Locale;
import org.springframework.http.HttpStatus;

/**
 * Buyer order list chips. Each predicate is a fixed SQL fragment appended to the buyer query, so
 * the raw request value never reaches the SQL text; it is only matched against these names.
 */
enum OrderListFilter {
  ALL(""),
  PAID(
      " AND o.status = 'PAID' AND NOT EXISTS (SELECT 1 FROM seller_orders s"
          + " WHERE s.order_id = o.id AND s.status = 'PREPARING')"),
  PREPARING(
      " AND o.status = 'PAID' AND EXISTS (SELECT 1 FROM seller_orders s"
          + " WHERE s.order_id = o.id AND s.status = 'PREPARING')"),
  SHIPPED(" AND o.status IN ('PARTIAL', 'SHIPPED')"),
  DELIVERED(" AND o.status IN ('DELIVERED', 'PURCHASE_CONFIRMED')"),
  CANCELLED(" AND o.status IN ('CANCELLED', 'REFUNDED')");

  private final String predicate;

  OrderListFilter(String predicate) {
    this.predicate = predicate;
  }

  String predicate() {
    return predicate;
  }

  /** Blank means ALL. Unknown values are rejected rather than silently listing everything. */
  static OrderListFilter parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return ALL;
    }
    try {
      return valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Unknown order status filter");
    }
  }
}
