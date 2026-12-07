package com.kovil.notify.api;

/** Provider rejected or was unreachable. The dispatcher treats it as a failed attempt. */
public class DeliveryException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public DeliveryException(String message) {
    super(message);
  }
}
