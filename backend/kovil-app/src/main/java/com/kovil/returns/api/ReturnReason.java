package com.kovil.returns.api;

/** Buyer-selected reason. CHANGED_MIND is the 청약철회 path; the others are seller-fault claims. */
public enum ReturnReason {
  SIZE_MISMATCH,
  DEFECTIVE,
  WRONG_ITEM,
  NOT_AS_DESCRIBED,
  CHANGED_MIND
}
