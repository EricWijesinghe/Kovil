package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * The PG's view of a payment, already parsed. {@code status} is the raw PG status string. {@code
 * easyPayProvider} and {@code virtualAccount} are null unless the method carries them.
 */
public record GatewayPayment(
    String paymentKey,
    UUID orderId,
    String status,
    long totalAmountKrw,
    String method,
    Instant approvedAt,
    String easyPayProvider,
    VirtualAccount virtualAccount) {

  /** Card payments carry neither easy-pay provider nor virtual account. */
  public GatewayPayment(
      String paymentKey,
      UUID orderId,
      String status,
      long totalAmountKrw,
      String method,
      Instant approvedAt) {
    this(paymentKey, orderId, status, totalAmountKrw, method, approvedAt, null, null);
  }
}
