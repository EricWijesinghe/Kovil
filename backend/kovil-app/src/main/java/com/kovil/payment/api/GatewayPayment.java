package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * The PG's view of a payment, already parsed. {@code status} is the raw PG status string. {@code
 * easyPayProvider} and {@code virtualAccount} are null unless the method carries them. Receipt
 * links are Toss card slip and cash receipt URLs, null when Toss issued none.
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
    String cancelApprovalNo) {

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

  /** Receipt links without a cancel approval number (payments that were never cancelled). */
  public GatewayPayment(
      String paymentKey,
      UUID orderId,
      String status,
      long totalAmountKrw,
      String method,
      Instant approvedAt,
      String easyPayProvider,
      VirtualAccount virtualAccount,
      String cardReceiptUrl,
      String cashReceiptUrl) {
    this(
        paymentKey,
        orderId,
        status,
        totalAmountKrw,
        method,
        approvedAt,
        easyPayProvider,
        virtualAccount,
        cardReceiptUrl,
        cashReceiptUrl,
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
