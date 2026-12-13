package com.kovil.seller.internal;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentDraft;
import com.kovil.seller.api.SellerTermsDtos.TermsConsentView;
import org.springframework.stereotype.Service;

/**
 * Seller terms consent. CURRENT_VERSION is the single source; bump it to re-prompt every seller.
 */
@Service
public class SellerTermsService {

  static final String CURRENT_VERSION = "2026-12-seller-v1";

  private final SellerTermsRepository terms;

  public SellerTermsService(SellerTermsRepository terms) {
    this.terms = terms;
  }

  public TermsConsentView get(long userId) {
    return terms
        .find(userId, CURRENT_VERSION)
        .map(
            row ->
                new TermsConsentView(
                    CURRENT_VERSION, true, row.marketingOptIn(), row.marketingChangedAt()))
        .orElseGet(() -> new TermsConsentView(CURRENT_VERSION, false, false, null));
  }

  /**
   * Requires the current version and every required item agreed. Repeat calls keep one row; a
   * non-null marketingOptIn that differs from the stored one changes it and stamps the change.
   */
  public void accept(long userId, TermsConsentDraft draft) {
    if (draft == null
        || !CURRENT_VERSION.equals(draft.termsVersion())
        || !draft.requiredAccepted()) {
      throw SellerErrors.invalid("Current terms version and required items must be accepted");
    }
    terms.upsert(userId, CURRENT_VERSION, draft.marketingOptIn());
  }
}
