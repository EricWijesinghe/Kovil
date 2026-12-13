package com.kovil.settlement.api;

/** Authority strings checked by @PreAuthorize; seeded by V15__payouts.sql. */
public final class SettlementPermissions {

  public static final String BALANCE_READ = "seller:balance:read";
  public static final String PAYOUT_ACCOUNT_MANAGE = "seller:payout:manage";
  public static final String PAYOUT_PROPOSE = "payout:propose";
  public static final String PAYOUT_APPROVE = "payout:approve";
  public static final String RECONCILE = "settlement:reconcile";
  public static final String FINANCE_SETTLEMENT_READ = "finance:settlement:read";
  public static final String FINANCE_SETTLEMENT_WRITE = "finance:settlement:write";
  public static final String FEE_POLICY_MANAGE = "settlement:fee:manage";

  /** Payment fee rates only (결제수수료, SP 2.8): FINANCE holds this, not category commission. */
  public static final String PAYMENT_FEE_MANAGE = "settlement:paymentfee:manage";

  private SettlementPermissions() {}
}
