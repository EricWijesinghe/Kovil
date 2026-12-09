package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.TermsAgreement;

/**
 * Current seller terms versions and the required-clause check (S-03). Bump a version to re-ask
 * sellers.
 */
final class SellerTerms {

  static final String TERMS_VERSION = "2026-12-09";
  static final String FEE_NOTICE_VERSION = "2026-12-09";

  private SellerTerms() {}

  /** Rejects a missing required clause (400) or an agreement to a stale version (400). */
  static void requireAccepted(TermsAgreement body) {
    if (body == null
        || !body.termsAccepted()
        || !body.feeNoticeAccepted()
        || !body.privacyEntrustmentAccepted()) {
      throw SellerErrors.invalid("requiredTerms");
    }
    if (!TERMS_VERSION.equals(body.termsVersion())
        || !FEE_NOTICE_VERSION.equals(body.feeNoticeVersion())) {
      throw SellerErrors.invalid("termsVersion");
    }
  }
}
