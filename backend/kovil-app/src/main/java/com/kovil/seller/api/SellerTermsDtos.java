package com.kovil.seller.api;

/** Seller terms consent shapes (prototype s-approved, first login after approval). */
public final class SellerTermsDtos {

  private SellerTermsDtos() {}

  /** Current terms version and whether the caller has accepted it. */
  public record TermsConsentView(String termsVersion, boolean accepted) {}

  /**
   * Consent submission. termsVersion and requiredAccepted are checked server-side; marketingOptIn
   * is the optional education/promotion item (absent means false).
   */
  public record TermsConsentDraft(
      String termsVersion, boolean requiredAccepted, boolean marketingOptIn) {}
}
