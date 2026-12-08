package com.kovil.loyalty.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Loyalty failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class LoyaltyErrors {

  static final String INSUFFICIENT = "POINTS_INSUFFICIENT";
  static final String CAP_EXCEEDED = "POINTS_CAP_EXCEEDED";
  static final String MIN_USE = "loyalty.points.min_use";
  static final String ALREADY_CHECKED_IN = "CHECKIN_ALREADY_DONE";

  private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);

  private LoyaltyErrors() {}

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException insufficient() {
    return new ApiException(UNPROCESSABLE, INSUFFICIENT, "Not enough points for this spend");
  }

  static ApiException belowMinimumUse(long minPoints) {
    return new ApiException(
        UNPROCESSABLE, MIN_USE, "Points can be used from " + minPoints + " at a time");
  }

  static ApiException capExceeded(long maxPoints) {
    return new ApiException(
        UNPROCESSABLE, CAP_EXCEEDED, "Points may cover at most " + maxPoints + " of this order");
  }

  static ApiException alreadyCheckedIn() {
    return new ApiException(
        HttpStatus.CONFLICT, ALREADY_CHECKED_IN, "Already checked in today (KST)");
  }

  static ApiException memberNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Member not found");
  }
}
