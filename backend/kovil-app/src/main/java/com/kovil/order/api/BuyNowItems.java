package com.kovil.order.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Normalises buy-now items from a checkout request. Kept out of the controller (every controller
 * method needs a security annotation).
 */
final class BuyNowItems {

  private BuyNowItems() {}

  /**
   * Absent items means cart checkout. An explicit empty list is refused: a buy-now client that
   * built an empty list by mistake must not fall through to checking out the whole cart.
   */
  static List<OrderDtos.BuyNowLine> from(List<OrderDtos.BuyNowLine> items) {
    if (items == null) {
      return List.of();
    }
    if (items.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "items must not be empty; omit items to check out the cart");
    }
    return items;
  }
}
