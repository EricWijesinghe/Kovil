package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.SellerStatus;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Parses the admin seller-list {@code status} query parameter. */
final class SellerStatusParam {
  private SellerStatusParam() {}

  /** Unknown status values are refused; an absent value lists every seller. */
  static SellerStatus parse(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    try {
      return SellerStatus.valueOf(value);
    } catch (IllegalArgumentException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "unknown status");
    }
  }
}
