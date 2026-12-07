package com.kovil.payment.api;

/** Timeout, 5xx or transport failure. The outcome at the PG is unknown; never mark FAILED. */
public class PaymentGatewayUnavailableException extends RuntimeException {

  public PaymentGatewayUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
