package com.kovil.fit.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Fit-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class FitErrors {

  private FitErrors() {}

  static ApiException productNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Product not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }
}
