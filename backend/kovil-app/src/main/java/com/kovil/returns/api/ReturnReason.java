package com.kovil.returns.api;

/**
 * Buyer-selected reason. CHANGED_MIND is the 청약철회 path and SIZE_MISMATCH is buyer-paid; the others
 * are seller-fault claims (ARRIVED_LATE is a shipping delay the seller pays for, no photos needed).
 */
public enum ReturnReason {
  SIZE_MISMATCH,
  DEFECTIVE,
  WRONG_ITEM,
  NOT_AS_DESCRIBED,
  CHANGED_MIND,
  ARRIVED_LATE
}
