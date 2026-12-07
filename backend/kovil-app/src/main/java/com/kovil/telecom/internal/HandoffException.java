package com.kovil.telecom.internal;

/** Partner handoff did not produce a reference. The order stays PENDING for a retry. */
final class HandoffException extends RuntimeException {

  HandoffException(String message) {
    super(message);
  }
}
