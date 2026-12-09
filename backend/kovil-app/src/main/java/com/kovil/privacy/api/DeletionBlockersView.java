package com.kovil.privacy.api;

/**
 * What stops a buyer leaving the platform right now. Open orders and open return claims block
 * deletion; points and wallet coupons are shown as the list of what the buyer gives up.
 */
public record DeletionBlockersView(
    int openOrders, int openClaims, long pointsBalance, int couponCount, boolean blocked) {

  public static DeletionBlockersView of(int openOrders, int openClaims, long points, int coupons) {
    return new DeletionBlockersView(
        openOrders, openClaims, points, coupons, openOrders + openClaims > 0);
  }
}
