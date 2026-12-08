package com.kovil.payment.internal;

/** Stable problem `code` values for the payment endpoints (contract: 03 §10.8, openapi). */
public final class PaymentErrors {

  public static final String ORDER_NOT_PAYABLE = "ORDER_NOT_PAYABLE";
  public static final String PAYMENT_IN_PROGRESS = "PAYMENT_IN_PROGRESS";
  public static final String PAYMENT_AMOUNT_MISMATCH = "PAYMENT_AMOUNT_MISMATCH";
  public static final String TOSS_UNAVAILABLE = "TOSS_UNAVAILABLE";
  public static final String PAYMENTS_NOT_CONFIGURED = "PAYMENTS_NOT_CONFIGURED";
  public static final String TOSS_PAYMENT_DECLINED = "TOSS_PAYMENT_DECLINED";
  public static final String PAYMENT_CANCEL_REJECTED = "PAYMENT_CANCEL_REJECTED";
  public static final String WEBHOOK_SIGNATURE_INVALID = "WEBHOOK_SIGNATURE_INVALID";
  public static final String REFUND_EXCEEDS_CAPTURED = "REFUND_EXCEEDS_CAPTURED";

  private PaymentErrors() {}
}
