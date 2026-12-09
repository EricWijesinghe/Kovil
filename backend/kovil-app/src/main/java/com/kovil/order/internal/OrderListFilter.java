package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;

/**
 * Buyer order list status chips (C-67). Each value maps to a fixed SQL predicate on alias {@code
 * o}; the request text is only ever parsed into one of these constants, never spliced into SQL.
 */
enum OrderListFilter {
  ALL(""),
  /** Paid and no seller has started packing yet. */
  PAID(
      "o.status = 'PAID' AND NOT EXISTS (SELECT 1 FROM seller_orders so"
          + " WHERE so.order_id = o.id AND so.status <> 'PAID')"),
  PREPARING(
      "EXISTS (SELECT 1 FROM seller_orders so WHERE so.order_id = o.id AND so.status = 'PREPARING')"),
  SHIPPED(
      "EXISTS (SELECT 1 FROM seller_orders so WHERE so.order_id = o.id AND so.status = 'SHIPPED')"),
  DELIVERED(
      "EXISTS (SELECT 1 FROM seller_orders so WHERE so.order_id = o.id AND so.status = 'DELIVERED')"),
  CANCELLED("o.status IN ('CANCELLED', 'REFUNDED')");

  private final String predicate;

  OrderListFilter(String predicate) {
    this.predicate = predicate;
  }

  /** Parses the {@code status} query value; blank means all orders. Unknown values are a 400. */
  static OrderListFilter parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return ALL;
    }
    try {
      return valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "order.filter.invalid", "Unknown order status filter");
    }
  }

  /** SQL predicate on alias {@code o}, or an empty string when unfiltered. */
  String predicate() {
    return predicate;
  }
}
