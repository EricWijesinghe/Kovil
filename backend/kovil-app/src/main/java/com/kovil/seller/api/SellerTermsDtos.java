package com.kovil.seller.api;

import java.time.Instant;

/** Seller terms consent shapes (prototype s-approved, first login after approval). */
public final class SellerTermsDtos {

  private SellerTermsDtos() {}

  /**
   * Current terms version, whether the caller has accepted it, the optional marketing choice (false
   * when not accepted) and when that choice last changed (null when not accepted).
   */
  public record TermsConsentView(
      String termsVersion, boolean accepted, boolean marketingOptIn, Instant marketingChangedAt) {}

  /**
   * Consent submission. termsVersion and requiredAccepted are checked server-side; marketingOptIn
   * is the optional education/promotion item: null (absent) stores false on first consent and
   * leaves an existing choice unchanged; true/false sets it.
   */
  public record TermsConsentDraft(
      String termsVersion, boolean requiredAccepted, Boolean marketingOptIn) {}
}
