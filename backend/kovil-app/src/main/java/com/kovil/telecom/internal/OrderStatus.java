package com.kovil.telecom.internal;

/** Order lifecycle. Partners may only report ACTIVATED, FAILED or CANCELLED. */
enum OrderStatus {
  PENDING,
  HANDED_OFF,
  ACTIVATED,
  FAILED,
  CANCELLED;

  boolean isPartnerReportable() {
    return this == ACTIVATED || this == FAILED || this == CANCELLED;
  }

  /** HANDED_OFF moves to any reportable state; ACTIVATED can only be reversed by a cancellation. */
  boolean canMoveTo(OrderStatus next) {
    return switch (this) {
      case HANDED_OFF -> next.isPartnerReportable();
      case ACTIVATED -> next == CANCELLED;
      default -> false;
    };
  }
}
