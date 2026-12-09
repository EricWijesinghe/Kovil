package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SellerTermsTest {

  @Test
  void acceptsAllRequiredClausesAtCurrentVersions() {
    assertThatCode(() -> SellerTerms.requireAccepted(agreement(true, true, true, "2026-12-09")))
        .doesNotThrowAnyException();
  }

  @Test
  void rejectsWhenAnyRequiredClauseIsMissing() {
    assertInvalid(agreement(false, true, true, "2026-12-09"));
    assertInvalid(agreement(true, false, true, "2026-12-09"));
    assertInvalid(agreement(true, true, false, "2026-12-09"));
  }

  @Test
  void rejectsAgreementToAStaleTermsVersion() {
    assertInvalid(agreement(true, true, true, "2020-01-01"));
  }

  @Test
  void rejectsMissingBody() {
    assertThatThrownBy(() -> SellerTerms.requireAccepted(null)).isInstanceOf(ApiException.class);
  }

  private static void assertInvalid(TermsAgreement body) {
    assertThatThrownBy(() -> SellerTerms.requireAccepted(body)).isInstanceOf(ApiException.class);
  }

  private static TermsAgreement agreement(
      boolean terms, boolean fee, boolean privacy, String version) {
    return new TermsAgreement(version, version, terms, fee, privacy, false);
  }
}
