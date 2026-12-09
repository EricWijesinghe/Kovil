package com.kovil.payment.internal;

import com.kovil.payment.api.AdminRefundDtos.PgCancelCheck;
import com.kovil.payment.internal.PaymentRefundAdminRepository.PaymentRow;
import com.kovil.payment.internal.PaymentRefundAdminRepository.RefundRow;
import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Rules of the overseas-card help request: due after 10 business days, then the PG record is read.
 */
final class PaymentRefundHelp {

  static final long HELP_AFTER_BUSINESS_DAYS = 10;
  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private PaymentRefundHelp() {}

  /** Cancellation time: the payment's cancel time, else the first refund's time. */
  static Instant canceledAt(PaymentRow payment, List<RefundRow> refunds) {
    if (!payment.overseasCard()) {
      throw ProblemException.conflict(
          "refund.not_overseas", "help check applies to overseas card payments only");
    }
    if (payment.canceledAt() != null) {
      return payment.canceledAt();
    }
    if (refunds.isEmpty()) {
      throw ProblemException.conflict("refund.none", "payment has no refund to check");
    }
    return refunds.get(0).createdAt();
  }

  /** Throws unless the help window is open at {@code now}; returns the business days elapsed. */
  static long requireDue(Instant canceledAt, Instant now) {
    long days = BusinessDays.elapsed(canceledAt, now, KST);
    if (days < HELP_AFTER_BUSINESS_DAYS) {
      throw ProblemException.conflict(
          "refund.help_not_due", "help is available after 10 business days");
    }
    return days;
  }

  static PgCancelCheck result(UUID paymentId, long days, String pgStatus) {
    return new PgCancelCheck(paymentId, days, pgStatus, pgStatus.contains("CANCEL"));
  }
}
