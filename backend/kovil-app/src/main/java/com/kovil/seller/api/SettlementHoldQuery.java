package com.kovil.seller.api;

/** Read port: payouts to a seller that are proposed or approved but not yet sent. */
public interface SettlementHoldQuery {

  long openHoldCount(long sellerId);
}
