package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SellerDraftValidatorTest {

  private static ApplicationDraft draft(String salesRegNo, String contactPhone, String solution) {
    return new ApplicationDraft(
        "CORP",
        "Kovil Shop",
        "1248100998",
        salesRegNo,
        "Hong Gil-dong",
        "seller@example.com",
        contactPhone,
        solution,
        new Address("Teheran-ro 1", "2F", "06234"));
  }

  @Nested
  class Accepts {

    @Test
    void completeDraftWithOptionalSolutionOmitted() {
      assertThatCode(
              () -> SellerDraftValidator.validate(draft("2026-SEOUL-00123", "010-1234-5678", null)))
          .doesNotThrowAnyException();
    }

    @Test
    void integrationSolutionUpToOneHundredChars() {
      String solution = "a".repeat(100);
      assertThatCode(
              () ->
                  SellerDraftValidator.validate(
                      draft("2026-SEOUL-00123", "+82 10 1234 5678", solution)))
          .doesNotThrowAnyException();
    }
  }

  @Nested
  class Rejects {

    @Test
    void emptyDraftIsRejectedAsValidationNotNullPointer() {
      ApplicationDraft empty =
          new ApplicationDraft(null, null, null, null, null, null, null, null, null);
      assertThatThrownBy(() -> SellerDraftValidator.validate(empty))
          .isInstanceOf(ApiException.class);
    }

    @Test
    void missingMailOrderReportNumber() {
      assertThatThrownBy(() -> SellerDraftValidator.validate(draft(null, "010-1234-5678", null)))
          .isInstanceOf(ApiException.class);
    }

    @Test
    void blankMailOrderReportNumber() {
      assertThatThrownBy(() -> SellerDraftValidator.validate(draft("   ", "010-1234-5678", null)))
          .isInstanceOf(ApiException.class);
    }

    @Test
    void missingContactPhone() {
      assertThatThrownBy(() -> SellerDraftValidator.validate(draft("2026-SEOUL-00123", null, null)))
          .isInstanceOf(ApiException.class);
    }

    @Test
    void contactPhoneWithLettersRejected() {
      assertThatThrownBy(
              () -> SellerDraftValidator.validate(draft("2026-SEOUL-00123", "call-me-now", null)))
          .isInstanceOf(ApiException.class);
    }

    @Test
    void integrationSolutionOverHundredCharsRejected() {
      assertThatThrownBy(
              () ->
                  SellerDraftValidator.validate(
                      draft("2026-SEOUL-00123", "010-1234-5678", "a".repeat(101))))
          .isInstanceOf(ApiException.class);
    }
  }
}
