package com.kovil.payment.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Proof of the latest completed refund of an order: the amount returned, when the PG settled it,
 * and the cancel approval number (null until the PG reports one).
 */
public record CancellationCertificate(
    UUID orderId, long refundedKrw, Instant refundedAt, String approvalNo) {}
