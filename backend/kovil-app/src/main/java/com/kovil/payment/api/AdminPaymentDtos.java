package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/** Finance virtual-account and payment-exception bodies. Money is KRW. */
public final class AdminPaymentDtos {

  private AdminPaymentDtos() {}

  /** One issued virtual account; state is the intent state (deposit status). */
  public record VirtualAccountRow(
      UUID intentId,
      UUID orderId,
      long amountKrw,
      String state,
      String bankCode,
      String accountNumber,
      Instant dueAt,
      Instant createdAt) {}

  /**
   * A payment exception awaiting finance action. kind is OVERPAYMENT, AMOUNT_MISMATCH or
   * REFUND_ACCOUNT_ERROR.
   */
  public record PaymentExceptionRow(
      UUID id,
      String kind,
      UUID orderId,
      UUID paymentId,
      long amountKrw,
      String status,
      String detail,
      Instant createdAt) {}

  /** Refund of an exception. refundAccount is required for a virtual-account payment. */
  public record ExceptionRefundBody(String reason, RefundAccount refundAccount) {}
}
