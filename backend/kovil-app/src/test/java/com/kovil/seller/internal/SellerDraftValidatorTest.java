package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SellerDraftValidatorTest {

  @Test
  void completeApplicationFormIsAccepted() {
    assertThatCode(
            () ->
                SellerDraftValidator.validate(
                    draft("2024-SEOUL-01234", "010-2345-6789", "SABANGNET")))
        .doesNotThrowAnyException();
  }

  @Test
  void integrationSolutionIsOptional() {
    assertThatCode(
            () -> SellerDraftValidator.validate(draft("2024-SEOUL-01234", "010-2345-6789", null)))
        .doesNotThrowAnyException();
  }

  @Test
  void mailOrderReportNumberIsRequired() {
    assertRejected(draft(null, "010-2345-6789", null));
    assertRejected(draft("   ", "010-2345-6789", null));
  }

  @Test
  void contactPhoneMustBeAPhoneNumber() {
    assertRejected(draft("2024-SEOUL-01234", "call me", null));
    assertRejected(draft("2024-SEOUL-01234", null, null));
  }

  @Test
  void unknownIntegrationSolutionIsRejected() {
    assertRejected(draft("2024-SEOUL-01234", "010-2345-6789", "UNKNOWN"));
  }

  private static void assertRejected(ApplicationDraft draft) {
    assertThatThrownBy(() -> SellerDraftValidator.validate(draft)).isInstanceOf(ApiException.class);
  }

  private static ApplicationDraft draft(
      String salesRegNo, String contactPhone, String integration) {
    return new ApplicationDraft(
        "CORP",
        "Kovil Shop",
        "1248100998",
        salesRegNo,
        "Hong Gil-dong",
        "cs@kovil.example",
        new Address("Teheran-ro 1", "2F", "06234"),
        contactPhone,
        integration);
  }
}
