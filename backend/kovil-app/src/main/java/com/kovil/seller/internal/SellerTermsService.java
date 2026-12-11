package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.seller.api.SellerDtos.TermsStatus;
import com.kovil.seller.internal.SellerTermsRepository.Agreement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller terms gate (S-03). Only an approved seller (profile exists) can read or agree; the agreed
 * versions must be the current ones, so a stale client cannot record consent to older copy.
 */
@Service
public class SellerTermsService {

  private final SellerRepository sellers;
  private final SellerTermsRepository terms;

  public SellerTermsService(SellerRepository sellers, SellerTermsRepository terms) {
    this.sellers = sellers;
    this.terms = terms;
  }

  @Transactional(readOnly = true)
  public TermsStatus status(long userId) {
    requireApproved(userId);
    boolean agreed =
        terms
            .find(userId)
            .filter(
                a ->
                    SellerTerms.TERMS_VERSION.equals(a.termsVersion())
                        && SellerTerms.FEE_NOTICE_VERSION.equals(a.feeNoticeVersion()))
            .isPresent();
    return new TermsStatus(SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION, agreed);
  }

  @Transactional
  public void agree(long userId, TermsAgreement agreement) {
    requireApproved(userId);
    if (agreement == null
        || !SellerTerms.TERMS_VERSION.equals(agreement.termsVersion())
        || !SellerTerms.FEE_NOTICE_VERSION.equals(agreement.feeNoticeVersion())) {
      throw SellerErrors.conflict(SellerErrors.TERMS_STALE, "Seller terms version is not current");
    }
    terms.upsert(userId, new Agreement(agreement.termsVersion(), agreement.feeNoticeVersion()));
  }

  private void requireApproved(long userId) {
    if (!sellers.profileExistsForUser(userId)) {
      throw SellerErrors.forbidden();
    }
  }
}
