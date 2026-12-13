package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Password rule for sign-up and reset (service plan c-email-signup): 8+ characters, letters and
 * numbers.
 */
final class PasswordPolicy {

  static final int MIN_LENGTH = 8;

  private PasswordPolicy() {}

  static void requireStrong(String password) {
    boolean longEnough = password.codePointCount(0, password.length()) >= MIN_LENGTH;
    boolean hasLetter = password.codePoints().anyMatch(Character::isLetter);
    boolean hasDigit = password.codePoints().anyMatch(Character::isDigit);
    if (!longEnough || !hasLetter || !hasDigit) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.PASSWORD_WEAK,
          "Password needs 8 or more characters with letters and numbers");
    }
  }
}
