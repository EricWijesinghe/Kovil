package com.kovil.seller.api;

/**
 * Published when admin completes a leave request; catalog delists the seller's remaining products
 * in the same transaction.
 */
public record SellerWithdrawalCompleted(long sellerId) {}
