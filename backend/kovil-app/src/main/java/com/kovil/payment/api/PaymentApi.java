package com.kovil.payment.api;

import java.util.UUID;

/** Entry point for the order module. Other modules never import payment internals. */
public interface PaymentApi {

  /** Creates the payment intent for a placed order. Idempotent per order. */
  void openIntent(UUID orderId, long buyerId, long amountKrw);

  /** Refunds a confirmed payment in full, or closes an unpaid intent. Retry-safe. */
  void cancelForOrder(UUID orderId, String reason);

  /**
   * Refunds part of a confirmed payment at the PG. refundKey (the return id) is the cancel
   * Idempotency-Key, so a retried event never refunds twice.
   */
  void refundPartial(UUID orderId, long amountKrw, String reason, UUID refundKey);
}
