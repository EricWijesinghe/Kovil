package com.kovil.payment.api;

import java.util.List;
import java.util.UUID;

/** Entry point for the order module. Other modules never import payment internals. */
public interface PaymentApi {

  /** Creates the payment intent for a placed order. Idempotent per order. */
  void openIntent(UUID orderId, long buyerId, long amountKrw);

  /** Refunds a confirmed payment in full, or closes an unpaid intent. Retry-safe. */
  void cancelForOrder(UUID orderId, String reason);

  /**
   * Refunds part of a confirmed payment at the PG. retainedKrw is the coupon recovery the buyer
   * keeps on that return. refundKey (the return id) is the cancel Idempotency-Key, so a retried
   * event never refunds twice.
   */
  void refundPartial(UUID orderId, long amountKrw, long retainedKrw, String reason, UUID refundKey);

  /**
   * Receipt links (카드전표, 현금영수증) of the buyer's payments on one order.
   *
   * @throws com.kovil.shared.web.ApiException 404 when the order is not the buyer's
   */
  List<PaymentReceipt> receiptsForOrder(long buyerId, UUID orderId);
}
