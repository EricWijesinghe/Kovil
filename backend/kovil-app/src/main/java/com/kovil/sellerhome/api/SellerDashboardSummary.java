package com.kovil.sellerhome.api;

/** Seller to-do counts for the seller center home and sidebar badges. All scoped to the caller. */
public record SellerDashboardSummary(
    long newOrders,
    long shipDue,
    long invoiceMissing,
    long cancelRequests,
    long claims,
    long chatAwaitingReply) {}
