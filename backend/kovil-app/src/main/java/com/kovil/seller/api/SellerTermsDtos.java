package com.kovil.seller.api;

/** Seller terms consent shapes (prototype s-approved, first login after approval). */
public final class SellerTermsDtos {

  private SellerTermsDtos() {}

  /** Current terms version and whether the caller has accepted it. */
  public record TermsConsentView(String termsVersion, boolean accepted) {}

  /** Consent submission. Both fields are checked server-side. */
  public record TermsConsentDraft(String termsVersion, boolean requiredAccepted) {}
}
