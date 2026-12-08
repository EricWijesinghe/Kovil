package com.kovil.returns.api;

import com.kovil.payment.api.RefundAccount;
import java.time.Instant;
import java.util.UUID;

/**
 * An inspected RETURN passed. grossKrw is the returned lines' paid-list value (unit price times
 * qty); refundKrw is the cash the payment module refunds; recoveryKrw = gross - refund is the
 * coupon discount the buyer keeps, of which sellerRecoveryKrw is seller-funded (ADR-MRP-1 rev.1).
 */
public record ReturnRefundRequested(
    UUID returnId,
    UUID orderId,
    UUID sellerOrderId,
    long buyerId,
    long grossKrw,
    long refundKrw,
    long recoveryKrw,
    long sellerRecoveryKrw,
    ReturnReason reason,
    Instant requestedAt,
    /** Null unless the order was paid by virtual account. */
    RefundAccount refundAccount) {}
