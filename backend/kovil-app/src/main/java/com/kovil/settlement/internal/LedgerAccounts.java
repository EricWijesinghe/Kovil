package com.kovil.settlement.internal;

/** Ledger account codes from ADR-032. Seller payables are keyed by seller user id. */
final class LedgerAccounts {

  static final String BUYER_RECEIVABLE = "buyer_receivable";
  static final String PG_CLEARING = "pg_clearing";
  static final String PLATFORM_FEE_REVENUE = "platform_fee_revenue";
  static final String PAYOUT_CLEARING = "payout_clearing";
  static final String MARKETING_EXPENSE = "marketing_expense";
  static final String POINTS_LIABILITY = "points_liability";
  static final String SELLER_PAYABLE_PREFIX = "seller_payable:";

  private LedgerAccounts() {}

  static String sellerPayable(long sellerId) {
    return SELLER_PAYABLE_PREFIX + sellerId;
  }
}
