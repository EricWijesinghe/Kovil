package com.kovil.catalog.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Catalog-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class CatalogErrors {

  static final String ILLEGAL_TRANSITION = "ILLEGAL_TRANSITION";
  static final String VERSION_CONFLICT = "VERSION_CONFLICT";
  static final String AUTO_CHECK_FAILED = "AUTO_CHECK_FAILED";

  private CatalogErrors() {}

  static ApiException conflict(String code, String detail) {
    return new ApiException(HttpStatus.CONFLICT, code, detail);
  }

  static ApiException illegalTransition(String from, String to) {
    return conflict(ILLEGAL_TRANSITION, "Illegal transition " + from + " -> " + to);
  }

  static ApiException versionConflict() {
    return conflict(VERSION_CONFLICT, "Stale version");
  }

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  /** Automatic registration check failed; the detail carries the violation code (S-13). */
  static ApiException autoCheckFailed(String violation) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, AUTO_CHECK_FAILED, violation);
  }

  static ApiException withdrawalFiled() {
    return new ApiException(
        HttpStatus.CONFLICT,
        ErrorCode.WITHDRAWAL_BLOCKED,
        "Seller has filed to leave the platform; products stay hidden");
  }

  static ApiException forbidden() {
    return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "SELLER grant missing");
  }
}
