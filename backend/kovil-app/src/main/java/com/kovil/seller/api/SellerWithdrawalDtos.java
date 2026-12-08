package com.kovil.seller.api;

import java.time.Instant;

/** Seller withdrawal payloads. */
public final class SellerWithdrawalDtos {

  private SellerWithdrawalDtos() {}

  /**
   * Withdrawal state plus the open counts behind it. {@code status} is ACTIVE until a request is
   * open, then REQUESTED. {@code canRequest} is true only when nothing blocks a new request.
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
      return new WithdrawalView(
          "ACTIVE", null, openOrders, openClaims, openSettlementHolds, clear);
    }

    public static WithdrawalView requested(
        Instant requestedAt, long openOrders, long openClaims, long openSettlementHolds) {
      return new WithdrawalView(
          "REQUESTED", requestedAt, openOrders, openClaims, openSettlementHolds, false);
    }
  }
}
