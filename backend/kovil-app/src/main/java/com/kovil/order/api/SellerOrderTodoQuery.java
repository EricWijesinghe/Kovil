package com.kovil.order.api;

/** Read port: the caller's open order work, counted from the seller's own order rows. */
public interface SellerOrderTodoQuery {

  Counts counts(long sellerId);

  /**
   * Seller order to-dos. The ship deadline is not stored, so there is no due-soon count.
   *
   * @param newOrders paid orders not yet confirmed or shipped
   * @param shipDue paid or preparing orders without a tracking number
   * @param invoiceMissing preparing orders without a tracking number
   * @param cancelRequests pending buyer cancel requests on the seller's orders
   */
  record Counts(long newOrders, long shipDue, long invoiceMissing, long cancelRequests) {}
}
