package com.kovil.trust.api;

/**
 * Enforcement level. LISTING_REMOVAL targets a product; the rest target a user. WARN is recorded
 * but blocks nothing. EXPOSURE_BLOCK limits new product exposure for a fixed 14 days.
 */
public enum SanctionKind {
  WARN,
  LISTING_REMOVAL,
  SELLING_SUSPENSION,
  ACCOUNT_SUSPENSION,
  EXPOSURE_BLOCK
}
