package com.kovil.settlement.internal;

/**
 * Gross to seller payable split. Invariant: payable = gross - commission - pgFee, all non-negative.
 */
record FeeSplit(long grossKrw, long commissionKrw, long pgFeeKrw, long payableKrw) {

  FeeSplit {
    if (grossKrw < 0 || commissionKrw < 0 || pgFeeKrw < 0 || payableKrw < 0) {
      throw new IllegalArgumentException("negative amount in fee split");
    }
    if (payableKrw != grossKrw - commissionKrw - pgFeeKrw) {
      throw new IllegalArgumentException("fee split does not sum to gross");
    }
  }

  /** Everything the platform keeps: commission plus PG pass-through. */
  long feeKrw() {
    return commissionKrw + pgFeeKrw;
  }
}
