package com.kovil.privacy.api;

/**
 * What stops a buyer leaving the platform right now. Open orders and open return claims block
 * deletion; points and wallet coupons are shown as the list of what the buyer gives up.
 */
public record DeletionBlockersView(
    int openOrders,
    int openClaims,
    long pointsBalance,
    int couponCount,
    long expiringPoints,
    int expiringCoupons,
    boolean blocked) {

  /** expiringPoints and expiringCoupons count what lapses within the expiry window (30 days). */
  public static DeletionBlockersView of(
      int openOrders,
      int openClaims,
      long points,
      int coupons,
      long expiringPoints,
      int expiringCoupons) {
    return new DeletionBlockersView(
        openOrders,
        openClaims,
        points,
        coupons,
        expiringPoints,
        expiringCoupons,
        openOrders + openClaims > 0);
  }
}
