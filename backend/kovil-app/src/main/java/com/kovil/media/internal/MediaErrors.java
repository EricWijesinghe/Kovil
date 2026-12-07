package com.kovil.media.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Media failures. Foreign or unknown ids are NOT_FOUND, never forbidden (no enumeration). */
final class MediaErrors {

  static final String STATE_CONFLICT = "MEDIA_STATE_CONFLICT";

  private MediaErrors() {}

  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException conflict(String detail) {
    return new ApiException(HttpStatus.CONFLICT, STATE_CONFLICT, detail);
  }

  static ApiException unavailable() {
    return new ApiException(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCode.SERVICE_UNAVAILABLE,
        "media storage not configured");
  }
}
