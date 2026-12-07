package com.kovil.telecom.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Telecom failures as ApiException (RFC 9457 via the shared handler). */
final class TelecomErrors {

  private TelecomErrors() {}

  static ApiException listingNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Listing not found");
  }

  static ApiException partnerNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Partner not found");
  }

  static ApiException orderNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Order not found");
  }

  static ApiException notEligible(List<String> reasons) {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT,
        ErrorCode.VALIDATION_FAILED,
        "Not eligible: " + String.join(", ", reasons));
  }

  static ApiException invalidVisa() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid visa type");
  }

  static ApiException partnerNotConfigured() {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT,
        ErrorCode.FEATURE_DISABLED,
        "Partner needs a handoff URL and webhook secret before it is enabled");
  }

  static ApiException commissionAboveCap() {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT,
        ErrorCode.VALIDATION_FAILED,
        "Commission exceeds the CPA cap");
  }

  static ApiException badSignature() {
    return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.AUTH_REQUIRED, "Invalid signature");
  }

  static ApiException invalidCallback() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid callback");
  }

  static ApiException stateConflict() {
    return new ApiException(
        HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Order state conflict");
  }
}
