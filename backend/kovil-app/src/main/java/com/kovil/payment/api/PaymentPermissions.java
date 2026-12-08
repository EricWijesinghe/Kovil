package com.kovil.payment.api;

/** Authority string checked by @PreAuthorize; seeded in V12 and V53. */
public final class PaymentPermissions {

  public static final String CONFIRM = "payment:confirm";
  public static final String RECEIPT_READ = "payment:receipt:read";
  public static final String FINANCE_REFUND_READ = "finance:refund:read";
  public static final String FINANCE_PAYMENT_READ = "finance:payment:read";
  public static final String FINANCE_PAYMENT_REFUND = "finance:payment:refund";

  private PaymentPermissions() {}
}
