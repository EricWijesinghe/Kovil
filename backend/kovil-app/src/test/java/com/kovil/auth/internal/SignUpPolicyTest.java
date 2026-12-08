package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SignUpPolicyTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

  @Test
  void exactly14IsAllowed() {
    assertThatCode(() -> SignUpPolicy.requireAge(LocalDate.of(2012, 12, 8), TODAY))
        .doesNotThrowAnyException();
  }

  @Test
  void oneDayShortOf14IsBlocked() {
    assertThatThrownBy(() -> SignUpPolicy.requireAge(LocalDate.of(2012, 12, 9), TODAY))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.AGE_RESTRICTED));
  }

  @Test
  void futureBirthDateIsBlocked() {
    assertThatThrownBy(() -> SignUpPolicy.requireAge(LocalDate.of(2027, 1, 1), TODAY))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void marketingAloneDoesNotSatisfyRequiredConsents() {
    var consents = new AuthDtos.Consents(false, true, true, SignUpPolicy.TERMS_VERSION);
    assertThatThrownBy(() -> SignUpPolicy.requireConsents(consents))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.CONSENT_REQUIRED));
  }

  @Test
  void staleTermsVersionIsRejected() {
    var consents = new AuthDtos.Consents(true, true, false, "v0");
    assertThatThrownBy(() -> SignUpPolicy.requireConsents(consents))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void requiredConsentsWithoutMarketingPass() {
    var consents = new AuthDtos.Consents(true, true, false, SignUpPolicy.TERMS_VERSION);
    assertThatCode(() -> SignUpPolicy.requireConsents(consents)).doesNotThrowAnyException();
  }
}
