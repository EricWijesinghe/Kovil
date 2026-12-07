package com.kovil.payment.internal;

/** Result of applying a PG state to the local intent. */
enum PaymentOutcome {
  CONFIRMED,
  CANCELED,
  FAILED,
  PENDING,
  AMOUNT_MISMATCH,
  NEEDS_REVIEW
}
