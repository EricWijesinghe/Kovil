package com.kovil.settlement.internal;

/** Business error codes returned as RFC 9457 problem details (ProblemException). */
final class SettlementErrors {

  static final String PAYOUT_ACCOUNT_REQUIRED = "PAYOUT_ACCOUNT_REQUIRED";
  static final String PAYOUT_CAP_EXCEEDED = "PAYOUT_CAP_EXCEEDED";
  static final String INSUFFICIENT_BALANCE = "INSUFFICIENT_BALANCE";
  static final String SELLER_NOT_APPROVED = "SELLER_NOT_APPROVED";

  private SettlementErrors() {}
}
