package com.kovil.trust.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Trust failures. Foreign or unknown ids are NOT_FOUND, never forbidden (no enumeration). */
final class TrustErrors {

  static final String STATE_CONFLICT = "TRUST_STATE_CONFLICT";

  private TrustErrors() {}

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException conflict(String detail) {
    return new ApiException(HttpStatus.CONFLICT, STATE_CONFLICT, detail);
  }
}
