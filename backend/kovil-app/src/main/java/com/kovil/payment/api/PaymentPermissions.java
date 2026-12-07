package com.kovil.payment.api;

/** Authority string checked by @PreAuthorize; seeded in V12. */
public final class PaymentPermissions {

  public static final String CONFIRM = "payment:confirm";

  private PaymentPermissions() {}
}
