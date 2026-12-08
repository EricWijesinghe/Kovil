package com.kovil.order.internal;

import java.time.Duration;
import java.time.Instant;

/**
 * A seller may take back a shipment (tracking entry mistake) only for 30 minutes after it was
 * marked.
 */
final class ShipmentUndoWindow {

  static final Duration WINDOW = Duration.ofMinutes(30);

  private ShipmentUndoWindow() {}

  static boolean isOpen(Instant shippedAt, Instant now) {
    return shippedAt != null && !now.isBefore(shippedAt) && now.isBefore(shippedAt.plus(WINDOW));
  }
}
