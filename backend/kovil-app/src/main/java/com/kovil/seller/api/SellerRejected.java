package com.kovil.seller.api;

import java.util.UUID;

/**
 * Published in the same transaction as a rejection; notify tells the applicant to see the reason.
 */
public record SellerRejected(UUID sellerId, long userId) {}
