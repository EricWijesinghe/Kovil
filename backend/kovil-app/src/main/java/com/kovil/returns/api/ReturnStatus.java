package com.kovil.returns.api;

/** Return lifecycle. REJECTED, COMPLETED and INSPECTION_FAILED are terminal. */
public enum ReturnStatus {
  REQUESTED,
  REJECTED,
  APPROVED,
  PICKUP_SCHEDULED,
  RECEIVED,
  COMPLETED,
  INSPECTION_FAILED;

  /** True while the line is still claimed by this request (matches the DB open-line index). */
  public boolean isOpen() {
    return this == REQUESTED || this == APPROVED || this == PICKUP_SCHEDULED || this == RECEIVED;
  }

  public boolean canMoveTo(ReturnStatus next) {
    return switch (this) {
      case REQUESTED -> next == APPROVED || next == REJECTED;
      case APPROVED -> next == PICKUP_SCHEDULED;
      case PICKUP_SCHEDULED -> next == RECEIVED;
      case RECEIVED -> next == COMPLETED || next == INSPECTION_FAILED;
      case REJECTED, COMPLETED, INSPECTION_FAILED -> false;
    };
  }
}
