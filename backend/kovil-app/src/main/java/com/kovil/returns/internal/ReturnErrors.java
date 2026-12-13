package com.kovil.returns.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Returns failures. Foreign or unknown ids are NOT_FOUND, never forbidden (no enumeration). */
final class ReturnErrors {

  static final String WINDOW_CLOSED = "RETURN_WINDOW_CLOSED";
  static final String NOT_ELIGIBLE = "RETURN_NOT_ELIGIBLE";
  static final String ALREADY_OPEN = "RETURN_ALREADY_OPEN";
  static final String ILLEGAL_TRANSITION = "ILLEGAL_TRANSITION";
  static final String WAYBILL_IN_USE = "WAYBILL_IN_USE";

  private ReturnErrors() {}

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException conflict(String code, String detail) {
    return new ApiException(HttpStatus.CONFLICT, code, detail);
  }
}
