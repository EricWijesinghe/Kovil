package com.kovil.order.api;

import java.util.OptionalLong;
import java.util.UUID;

/**
 * Port for the payment module. Payment verifies the Toss amount against {@link #payableAmount}
 * before calling Toss; the transitions below are the only way payment changes an order.
 */
public interface OrderPaymentApi {

  /** Total owed for a PENDING_PAYMENT order of this buyer; empty when not payable. */
  OptionalLong payableAmount(UUID orderId, long buyerId);

  /**
   * Moves PENDING_PAYMENT to PAID and commits stock. Returns false when the order is no longer
   * payable (hold expired, already cancelled or paid): the caller must refund the capture.
   */
  boolean markPaid(UUID orderId);

  /** Cancels a PENDING_PAYMENT order and releases its holds. No-op in any other state. */
  void markPaymentFailed(UUID orderId);
}
