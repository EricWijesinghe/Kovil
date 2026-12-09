package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * The PG's view of a payment, already parsed. {@code status} is the raw PG status string. {@code
 * easyPayProvider} and {@code virtualAccount} are null unless the method carries them. Receipt
 * links are Toss card slip and cash receipt URLs, null when Toss issued none. {@code
 * cancelTransactionKey} is the Toss cancel transaction key, the cancel approval number; null for
 * non-cancel responses.
 */
public record GatewayPayment(
    String paymentKey,
    UUID orderId,
    String status,
    long totalAmountKrw,
    String method,
    Instant approvedAt,
    String easyPayProvider,
    VirtualAccount virtualAccount,
    String cardReceiptUrl,
    String cashReceiptUrl,
    String cancelTransactionKey) {

  /** Payments without receipt links (refunds, legacy callers). */
  public GatewayPayment(
      String paymentKey,
      UUID orderId,
      String status,
      long totalAmountKrw,
      String method,
      Instant approvedAt,
      String easyPayProvider,
      VirtualAccount virtualAccount) {
    this(
        paymentKey,
        orderId,
        status,
        totalAmountKrw,
        method,
        approvedAt,
        easyPayProvider,
        virtualAccount,
        null,
        null,
        null);
  }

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
