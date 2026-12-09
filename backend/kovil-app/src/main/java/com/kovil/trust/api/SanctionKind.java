package com.kovil.trust.api;

/**
 * Enforcement level. LISTING_REMOVAL targets a product; SELLING_SUSPENSION, ACCOUNT_SUSPENSION and
 * POSTING_RESTRICTION target a user. WARN is recorded but blocks nothing. POSTING_RESTRICTION stops
 * community posts and comments only.
 */
public enum SanctionKind {
  WARN,
  LISTING_REMOVAL,
  SELLING_SUSPENSION,
  ACCOUNT_SUSPENSION,
  POSTING_RESTRICTION
}
