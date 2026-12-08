package com.kovil.payment.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Finance refund lookup bodies. Money is KRW. approvalNo is null until the PG reports it. */
public final class AdminRefundDtos {

  private AdminRefundDtos() {}

  public record RefundLine(UUID refundId, long amountKrw, Instant createdAt, String approvalNo) {}

  public record PaymentRefunds(
      UUID paymentId,
      UUID orderId,
      String status,
      boolean overseasCard,
      long amountKrw,
      long refundedKrw,
      Instant canceledAt,
      List<RefundLine> refunds) {}

  public record ResendResult(boolean sent) {}
}
