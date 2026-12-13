package com.kovil.seller.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Seller-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class SellerErrors {

  static final String ILLEGAL_TRANSITION = "ILLEGAL_TRANSITION";
  static final String APPLICATION_OPEN = "APPLICATION_OPEN";
  static final String ALREADY_SELLER = "ALREADY_SELLER";
  static final String SELLER_EXISTS = "SELLER_EXISTS";
  static final String NO_OPEN_APPLICATION = "NO_OPEN_APPLICATION";
  static final String DELISTING_OPEN = "DELISTING_OPEN";
  static final String DOCUMENT_REJECTED = "DOCUMENT_REJECTED";

  private SellerErrors() {}

  static ApiException conflict(String code, String detail) {
    return new ApiException(HttpStatus.CONFLICT, code, detail);
  }

  static ApiException illegalTransition(String from, String to) {
    return conflict(ILLEGAL_TRANSITION, "Illegal transition " + from + " -> " + to);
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
