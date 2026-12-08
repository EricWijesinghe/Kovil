package com.kovil.payment.api;

import java.util.UUID;

/**
 * Finance asked to resend a cancellation certificate. The notify module sends it, so payment
 * never depends on notify (notify already depends on order, which depends on payment).
 */
public record RefundCertificateRequested(
    long buyerId, UUID orderId, long refundedKrw, String approvalNo) {}
