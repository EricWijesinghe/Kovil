package com.kovil.fraud.api;

/** Outcome of a risk score. BLOCK and REVIEW both open a staff review item. */
public enum FraudAction {
  ALLOW,
  REVIEW,
  BLOCK
}
