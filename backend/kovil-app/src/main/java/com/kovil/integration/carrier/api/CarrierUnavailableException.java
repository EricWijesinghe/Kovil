package com.kovil.integration.carrier.api;

/** The carrier API failed or timed out. Callers back off and retry on the next poll. */
public class CarrierUnavailableException extends RuntimeException {

  public CarrierUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
