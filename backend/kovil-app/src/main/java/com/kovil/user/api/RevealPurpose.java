package com.kovil.user.api;

/**
 * Why an admin opened personal information. Stored in front of the free-text reason in the audit
 * row.
 */
public enum RevealPurpose {
  SHIPPING_INQUIRY,
  PAYMENT_REFUND,
  LAW_ENFORCEMENT,
  OTHER
}
