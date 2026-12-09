package com.kovil.seller.api;

/** Read port: how many return or refund claims against a seller are still open. */
public interface SellerClaimQuery {

  long openCount(long sellerId);
}
