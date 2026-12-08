package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/** Published after the database write commits in the same transaction (outbox via Modulith). */
public final class PaymentEvents {

  private PaymentEvents() {}

  public record PaymentConfirmed(
      UUID orderId, UUID paymentId, long amountKrw, String method, long buyerId) {}

  public record PaymentFailed(UUID orderId, String code) {}

  /** Refund reached the PG and was marked done. Buyer-facing refund-complete notice. */
  public record RefundCompleted(UUID refundId, UUID paymentId, long buyerId, long amountKrw) {}

  /** Order module extends its stock hold to dueAt; a deposit window outlives the 15-min hold. */
  public record VirtualAccountIssued(UUID orderId, Instant dueAt) {}

  /** Account open three hours without a deposit; notify sends the buyer a reminder. */
  public record VirtualAccountReminderDue(UUID orderId, long buyerId, long amountKrw) {}
}
