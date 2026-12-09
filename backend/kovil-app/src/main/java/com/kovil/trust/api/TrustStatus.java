package com.kovil.trust.api;

import java.util.UUID;

/**
 * Enforcement lookups for catalog, seller and auth. Each call reflects the current state (expiry
 * included). Fails closed: a lookup error must be treated as restricted.
 */
public interface TrustStatus {

  /** True when the account has an active ACCOUNT_SUSPENSION. Auth refuses sign-in. */
  boolean accountSuspended(long userId);

  /** True when the seller has an active SELLING_SUSPENSION or ACCOUNT_SUSPENSION. */
  boolean sellingSuspended(long sellerId);

  /**
   * True when the account has an active POSTING_RESTRICTION or ACCOUNT_SUSPENSION. Community blocks
   * posts.
   */
  boolean postingRestricted(long userId);

  /** True when the product has an active LISTING_REMOVAL (takedown or sanction). */
  boolean listingRemoved(UUID productPublicId);
}
