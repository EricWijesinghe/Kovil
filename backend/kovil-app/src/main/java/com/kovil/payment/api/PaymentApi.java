package com.kovil.payment.api;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Entry point for the order module. Other modules never import payment internals. */
public interface PaymentApi {

  /**
   * Creates the payment intent for a placed order and returns the Toss SDK params for it.
   * Idempotent per order. Throws 503 PAYMENTS_NOT_CONFIGURED (writes nothing) while Toss is
   * dormant.
   */
  TossCheckoutParams openIntent(UUID orderId, long buyerId, long amountKrw, String orderName);

  /**
   * Toss SDK params for a resumed order. Reuses the intent openIntent wrote, so nothing is
   * inserted. Throws 503 PAYMENTS_NOT_CONFIGURED while Toss is dormant.
   */
  TossCheckoutParams resumeParams(UUID orderId, long buyerId, long amountKrw, String orderName);

  /** True while the order's intent is still CREATED and unexpired, so the buyer can pay it. */
  boolean resumable(UUID orderId);

  /** Moves a resumable intent's expiry to the order's renewed reservation. */
  void extendIntent(UUID orderId, Instant until);

  /** Refunds a confirmed payment in full, or closes an unpaid intent. Retry-safe. */
  void cancelForOrder(UUID orderId, String reason);

  /** Cancels a payment, sending the refund account to the PG when the method needs one. */
  void cancelForOrder(UUID orderId, String reason, RefundAccount refundAccount);

  /** True when a cancel of this order would refund a virtual-account payment (needs an account). */
  boolean refundAccountRequired(UUID orderId);

  /**
   * Refunds part of a confirmed payment at the PG. retainedKrw is the coupon recovery the buyer
   * keeps on that return. refundKey (the return id) is the cancel Idempotency-Key, so a retried
   * event never refunds twice. refundAccount is required when the payment is virtual-account.
   */
  void refundPartial(
      UUID orderId,
      long amountKrw,
      long retainedKrw,
      String reason,
      UUID refundKey,
      RefundAccount refundAccount);

  /**
   * Receipt links (카드전표, 현금영수증) of the buyer's payments on one order.
   *
   * @throws com.kovil.shared.web.ApiException 404 when the order is not the buyer's
   */
  List<PaymentReceipt> receiptsForOrder(long buyerId, UUID orderId);

  /**
   * The latest completed refund of the buyer's order (approval number, amount, time), or empty
   * while nothing has been refunded.
   *
   * @throws com.kovil.shared.web.ApiException 404 when the order is not the buyer's
   */
  Optional<CancellationCertificate> cancellationCertificate(long buyerId, UUID orderId);

  /**
   * Latest completed refund of an order without an ownership check, for callers that already own
   * the order (order detail). Empty while nothing has been refunded.
   */
  Optional<CancellationCertificate> latestCancellation(UUID orderId);

  /**
   * Staff read of an order's receipts (A-17 detail). No buyer check; callers enforce staff access.
   */
  List<PaymentReceipt> receiptsForStaff(UUID orderId);
}
