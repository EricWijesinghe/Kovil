package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * The PG's view of a payment, already parsed. {@code status} is the raw PG status string. {@code
 * easyPayProvider} and {@code virtualAccount} are null unless the method carries them. Receipt
 * links are Toss card slip and cash receipt URLs, null when Toss issued none. {@code
 * cancelApprovalNo} is the latest cancel's approval number, null before any cancel. {@code
 * cardBrand} and {@code cardLast4} are the card company and last four digits only, null for other
 * methods.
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
    String cancelApprovalNo,
    String cardBrand,
    String cardLast4) {

  /** Payments without receipt links or card details (refunds, legacy callers). */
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
        null,
        null,
        null);
  }

  /** Receipt links without a cancel approval number or card details (never cancelled). */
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
