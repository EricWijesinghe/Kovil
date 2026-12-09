package com.kovil.order.internal;

import java.time.Duration;
import java.time.Instant;

/**
 * Pure dispatch-deadline rules for a seller group (S-22). Warning one day before, overdue after.
 */
final class ShipDeadline {

  static final Duration WARN_BEFORE = Duration.ofDays(1);

  private ShipDeadline() {}

  enum Kind {
    WARNING,
    OVERDUE
  }

  /** Deadline for a group still waiting on its tracking number; null once shipped or not paid. */
  static Instant dueAt(OrderState status, Instant paidAt) {
    boolean awaitingShipment = status == OrderState.PAID || status == OrderState.PREPARING;
    return awaitingShipment && paidAt != null
        ? paidAt.plus(TrackingAnomaly.DISPATCH_DEADLINE)
        : null;
  }

  /** The alert due at {@code now}, or null while neither threshold has been reached. */
  static Kind kindAt(Instant dueAt, Instant now) {
    if (!now.isBefore(dueAt)) {
      return Kind.OVERDUE;
    }
    if (!now.isBefore(dueAt.minus(WARN_BEFORE))) {
      return Kind.WARNING;
    }
    return null;
  }
}
