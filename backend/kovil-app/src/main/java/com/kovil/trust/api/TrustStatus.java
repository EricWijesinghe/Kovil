package com.kovil.trust.api;

import java.time.Instant;
import java.util.Optional;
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

  /** True when the product has an active LISTING_REMOVAL (takedown or sanction). */
  boolean listingRemoved(UUID productPublicId);

  /** Expiry of the active EXPOSURE_BLOCK on the seller, empty when none is in force. */
  Optional<Instant> exposureBlockedUntil(long sellerId);
}
