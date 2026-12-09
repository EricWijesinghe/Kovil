package com.kovil.trust.api;

/**
 * Enforcement level. LISTING_REMOVAL targets a product; SELLING_SUSPENSION and ACCOUNT_SUSPENSION
 * target a user. WARN is recorded but blocks nothing.
 */
public enum SanctionKind {
  WARN,
  LISTING_REMOVAL,
  SELLING_SUSPENSION,
  ACCOUNT_SUSPENSION
}
