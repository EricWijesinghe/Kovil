package com.kovil.address.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Address-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class AddressErrors {

  static final String LIMIT_REACHED = "ADDRESS_LIMIT_REACHED";
  static final String SEARCH_UNAVAILABLE = "ADDRESS_SEARCH_UNAVAILABLE";

  private AddressErrors() {}

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Address not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException limitReached(int max) {
    return new ApiException(
        HttpStatus.CONFLICT, LIMIT_REACHED, "At most " + max + " addresses per account");
  }

  static ApiException searchUnavailable() {
    return new ApiException(
        HttpStatus.SERVICE_UNAVAILABLE,
        SEARCH_UNAVAILABLE,
        "Address search is unavailable; enter the address manually");
  }
}
