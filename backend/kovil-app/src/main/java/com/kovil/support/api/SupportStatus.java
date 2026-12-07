package com.kovil.support.api;

/**
 * OPEN is set only on creation. Staff move a ticket to IN_PROGRESS, WAITING_CUSTOMER, RESOLVED or
 * CLOSED.
 */
public enum SupportStatus {
  OPEN,
  IN_PROGRESS,
  WAITING_CUSTOMER,
  RESOLVED,
  CLOSED
}
