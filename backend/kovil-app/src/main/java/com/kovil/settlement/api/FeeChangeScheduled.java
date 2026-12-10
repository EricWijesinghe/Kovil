package com.kovil.settlement.api;

import java.time.Instant;
import java.util.List;

/**
 * A rate increase was scheduled (cuts apply at once and are not announced). Sellers are notified
 * with a notice and AlimTalk 30 days before effectiveFrom (S-34). kind is SALES or PAYMENT.
 */
public record FeeChangeScheduled(
    String kind, int rateBp, Instant effectiveFrom, List<Long> sellerIds) {}
