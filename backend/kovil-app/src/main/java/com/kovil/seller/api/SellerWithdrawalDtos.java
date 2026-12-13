package com.kovil.seller.api;

import java.time.Instant;

/** Seller withdrawal payloads. */
public final class SellerWithdrawalDtos {

  private SellerWithdrawalDtos() {}

  /**
   * Withdrawal state plus the open counts behind it. {@code status} is ACTIVE until a request is
   * filed, then REQUESTED while open and COMPLETED after admin processing. {@code canRequest} is
   * true only when nothing blocks a new request.
   */
  public record WithdrawalView(
      String status,
      Instant requestedAt,
      long openOrders,
      long openClaims,
      long openSettlementHolds,
      boolean canRequest) {

    public static WithdrawalView active(
        long openOrders, long openClaims, long openSettlementHolds) {
      boolean clear = openOrders == 0 && openClaims == 0 && openSettlementHolds == 0;
      return new WithdrawalView("ACTIVE", null, openOrders, openClaims, openSettlementHolds, clear);
    }

    /** A filed request: REQUESTED while open, COMPLETED once admin processed it. Never blocks. */
    public static WithdrawalView filed(
        String status,
        Instant requestedAt,
        long openOrders,
        long openClaims,
        long openSettlementHolds) {
      return new WithdrawalView(
          status, requestedAt, openOrders, openClaims, openSettlementHolds, false);
    }
  }
}
