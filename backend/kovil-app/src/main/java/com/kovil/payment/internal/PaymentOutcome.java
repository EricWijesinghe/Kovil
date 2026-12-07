package com.kovil.payment.internal;

/** Result of applying a PG state to the local intent. */
enum PaymentOutcome {
  CONFIRMED,
  CANCELED,
  FAILED,
  PENDING,
  WAITING_FOR_DEPOSIT,
  AMOUNT_MISMATCH,
  NEEDS_REVIEW
}
