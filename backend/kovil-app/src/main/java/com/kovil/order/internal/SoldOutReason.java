package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Arrays;
import org.springframework.http.HttpStatus;

/** Seller sold-out reasons (S-23). Stored per cancel for the sold-out rate and audit. */
enum SoldOutReason {
  OUT_OF_STOCK,
  RESTOCK_DELAYED,
  DEFECT_FOUND,
  OTHER;

  static SoldOutReason parse(String code) {
    return Arrays.stream(values())
        .filter(reason -> reason.name().equals(code))
        .findFirst()
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.VALIDATION_FAILED,
                    "reasonCode must be one of " + Arrays.toString(values())));
  }
}
