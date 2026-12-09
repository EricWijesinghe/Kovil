package com.kovil.seller.api;

/**
 * Published when a seller asks to leave; catalog pauses the seller's live products in the same
 * transaction.
 */
public record SellerWithdrawalRequested(long sellerId) {}
