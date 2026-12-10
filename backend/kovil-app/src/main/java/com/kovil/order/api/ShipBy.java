package com.kovil.order.api;

import com.kovil.order.internal.TrackingAnomaly;
import java.time.Instant;

/**
 * Ship-by deadline shared with seller quality metrics: invoice due 2 business days after payment.
 */
public final class ShipBy {

  private ShipBy() {}

  public static Instant deadline(Instant paidAt) {
    return TrackingAnomaly.dispatchDeadline(paidAt);
  }
}
