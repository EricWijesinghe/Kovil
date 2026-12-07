package com.kovil.catalog.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Catalog-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class CatalogErrors {

  static final String ILLEGAL_TRANSITION = "ILLEGAL_TRANSITION";
  static final String VERSION_CONFLICT = "VERSION_CONFLICT";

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

  static ApiException forbidden() {
    return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "SELLER grant missing");
  }
}
