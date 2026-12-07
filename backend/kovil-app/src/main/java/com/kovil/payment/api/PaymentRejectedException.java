package com.kovil.payment.api;

/** The PG declined the request (4xx business error). Safe to mark the intent FAILED. */
public class PaymentRejectedException extends RuntimeException {

  private final String code;

  public PaymentRejectedException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() {
    return code;
  }
}
