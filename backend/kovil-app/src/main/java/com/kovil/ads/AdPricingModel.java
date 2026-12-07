package com.kovil.ads;

/**
 * How a campaign is charged. FIXED: price per impression on fixed slots. CPC: per click, second
 * price, bid is the cap. CPA: per conversion reported by a partner, capped by cpa_cap_krw.
 */
public enum AdPricingModel {
  CPC,
  FIXED,
  CPA
}
