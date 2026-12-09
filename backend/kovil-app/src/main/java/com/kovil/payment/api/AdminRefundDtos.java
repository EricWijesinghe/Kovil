package com.kovil.payment.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Finance refund lookup bodies. Money is KRW. approvalNo is null until the PG reports it. */
public final class AdminRefundDtos {

  private AdminRefundDtos() {}

  public record RefundLine(UUID refundId, long amountKrw, Instant createdAt, String approvalNo) {}

  /**
   * Result of the PG cancel-record check for an overseas card help request. pgStatus is the PG's
   * raw status and is null unless the check ran (overseas card, refunded, 10 business days or
   * more).
   */
  public record PgCancelCheck(
      UUID paymentId,
      int businessDaysElapsed,
      boolean eligible,
      String pgStatus,
      long refundedKrw) {}

  public record PaymentRefunds(
      UUID paymentId,
      UUID orderId,
      String status,
      boolean overseasCard,
      long amountKrw,
      long refundedKrw,
      Instant canceledAt,
      List<RefundLine> refunds) {}
}
