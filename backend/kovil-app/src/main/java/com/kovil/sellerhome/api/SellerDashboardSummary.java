package com.kovil.sellerhome.api;

/**
 * Seller to-do counts for the seller center home and sidebar badges. All scoped to the caller.
 * {@code deletedProducts} counts admin takedowns (TAKEN_DOWN), matching the deleted-products list.
 */
public record SellerDashboardSummary(
    long newOrders,
    long shipDue,
    long invoiceMissing,
    long cancelRequests,
    long claims,
    long chatAwaitingReply,
    long deletedProducts) {}
