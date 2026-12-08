package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.LocalDate;
import java.time.Period;
import org.springframework.http.HttpStatus;

/** Sign-up rules: minimum age (service plan C-08) and required consents (C-07). */
final class SignUpPolicy {

  static final int MIN_AGE = 14;

  /** Terms version the server accepts. Clients must agree to this exact version. */
  static final String TERMS_VERSION = "v1";

  private SignUpPolicy() {}

  static void requireAge(LocalDate birthDate, LocalDate today) {
    if (birthDate.isAfter(today) || Period.between(birthDate, today).getYears() < MIN_AGE) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AGE_RESTRICTED, "Age 14 or older only");
    }
  }

  static void requireConsents(AuthDtos.Consents consents) {
    boolean required = consents.terms() && consents.privacy();
    if (!required || !TERMS_VERSION.equals(consents.termsVersion())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.CONSENT_REQUIRED, "Required consents missing");
    }
  }
}
