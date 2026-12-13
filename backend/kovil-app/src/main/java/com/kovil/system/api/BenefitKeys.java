package com.kovil.system.api;

/** Setting keys for the benefits policy (improvement report 관-01/관-02). */
public final class BenefitKeys {

  public static final String FIRST_PURCHASE_RATE = "benefits.coupon.firstPurchase.ratePercent";
  public static final String FIRST_PURCHASE_MAX = "benefits.coupon.firstPurchase.maxDiscountKrw";
  public static final String FIRST_PURCHASE_MIN = "benefits.coupon.firstPurchase.minOrderKrw";
  // shortcut: stored and shown but not enforced; needs the device fingerprint across accounts
  // (referral module).
  public static final String FIRST_PURCHASE_DEDUPE = "benefits.coupon.firstPurchase.dedupe";
  public static final String TRANSLATION_UNIT_PRICE = "benefits.translation.unitPriceKrwPer1kChars";

  public static final String POINTS_RATE = "benefits.points.ratePercent";
  public static final String POINTS_MAX = "benefits.points.max";
  public static final String POINTS_TEXT_ONLY_BELOW = "benefits.points.textOnlyBelowKrw";
  public static final String POINTS_MIN_CHARS = "benefits.points.minChars";

  private BenefitKeys() {}
}
