package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Set;
import org.springframework.http.HttpStatus;

/** The four sold-out reasons the seller picks from (prototype s-soldout). */
final class SoldOutReasons {

  static final Set<String> ALLOWED =
      Set.of("OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER");

  private SoldOutReasons() {}

  static String require(String reasonCode) {
    if (reasonCode == null || !ALLOWED.contains(reasonCode)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "reasonCode must be one of " + ALLOWED);
    }
    return reasonCode;
  }
}
