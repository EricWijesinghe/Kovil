package com.kovil.taxinvoice.internal;

/** VAT split for VAT-inclusive amounts (10 %). Half-up rounding on the VAT part. */
final class TaxMath {

  private static final long VAT_DIVISOR = 11L;

  private TaxMath() {}

  static long vat(long totalKrw) {
    return (totalKrw + VAT_DIVISOR / 2) / VAT_DIVISOR;
  }

  static long supply(long totalKrw) {
    return totalKrw - vat(totalKrw);
  }
}
