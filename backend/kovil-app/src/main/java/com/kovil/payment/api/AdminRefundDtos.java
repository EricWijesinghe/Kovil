package com.kovil.payment.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Finance refund lookup bodies. Money is KRW. approvalNo is null until the PG reports it. */
public final class AdminRefundDtos {

  private AdminRefundDtos() {}

  public record RefundLine(UUID refundId, long amountKrw, Instant createdAt, String approvalNo) {}

  /**
   * PG check of an overseas card cancel past 10 business days. pgCanceled: the PG shows a cancel.
   */
  public record PgCancelCheck(
      UUID paymentId, long businessDaysElapsed, String pgStatus, boolean pgCanceled) {}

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
