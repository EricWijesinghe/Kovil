package com.kovil.payment.api;

import java.util.UUID;

/** Entry point for the order module. Other modules never import payment internals. */
public interface PaymentApi {

  /** Creates the payment intent for a placed order. Idempotent per order. */
  void openIntent(UUID orderId, long buyerId, long amountKrw);

  /** Refunds a confirmed payment in full, or closes an unpaid intent. Retry-safe. */
  void cancelForOrder(UUID orderId, String reason);
}
