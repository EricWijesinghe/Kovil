package com.kovil.seller.api;

/**
 * Port for other modules. A seller who filed a leave request (open or completed) must not have any
 * product go live.
 */
public interface SellerWithdrawalApi {

  boolean hasFiledWithdrawal(long sellerId);
}
