package com.kovil.referral.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Referral failures as shared ApiException (RFC 9457 via the shared handler). */
final class ReferralErrors {

  private ReferralErrors() {}

  static ApiException codeNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Referral code not found");
  }

  static ApiException selfReferral() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "A referral code cannot be your own");
  }

  static ApiException userNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Account not found");
  }
}
