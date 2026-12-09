package com.kovil.seller.api;

/** Read port: how many of a seller's order groups are still unfinished. */
public interface SellerOrderQuery {

  /** Groups paid but not yet purchase-confirmed (cancelled and refunded groups are closed). */
  long openCount(long sellerId);
}
