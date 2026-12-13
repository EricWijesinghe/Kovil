package com.kovil.order.internal;

import java.time.Instant;

/**
 * Dispatch deadline shown to the seller (S-22). The same rule TrackingAnomaly uses for the
 * missing-tracking anomaly, so the seller's "기한 D-1" and the staff flag never disagree.
 */
final class ShipDeadline {

  private ShipDeadline() {}

  /** Deadline for a group still waiting on its tracking number; null once shipped or not paid. */
  static Instant dueAt(OrderState status, Instant paidAt) {
    boolean awaitingShipment = status == OrderState.PAID || status == OrderState.PREPARING;
    return awaitingShipment && paidAt != null ? TrackingAnomaly.dispatchDeadline(paidAt) : null;
  }
}
