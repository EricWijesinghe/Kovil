package com.kovil.order.internal;

import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.shared.money.Krw;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Pure pricing for checkout: snapshots catalog prices and groups lines per seller. */
final class CheckoutPricing {

  private CheckoutPricing() {}

  record PricedLine(SkuSnapshot sku, int qty, long lineTotalKrw) {}

  record PricedCart(Map<Long, List<PricedLine>> bySeller, long itemsKrw) {}

  /** Fails with 422 SKU_UNAVAILABLE when any line is missing or its product is not LIVE. */
  static PricedCart price(List<CartLine> lines, Map<Long, SkuSnapshot> skus) {
    Map<Long, List<PricedLine>> groups = new LinkedHashMap<>();
    Krw items = Krw.ZERO;
    for (CartLine line : lines) {
      SkuSnapshot sku = skus.get(line.skuId());
      if (sku == null || !sku.purchasable()) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.SKU_UNAVAILABLE,
            "An item in the cart is no longer available");
      }
      long lineTotal = new Krw(sku.priceKrw()).times(line.qty()).won();
      items = items.plus(new Krw(lineTotal));
      groups
          .computeIfAbsent(sku.sellerUserId(), k -> new ArrayList<>())
          .add(new PricedLine(sku, line.qty(), lineTotal));
    }
    return new PricedCart(groups, items.won());
  }

  static long subtotal(List<PricedLine> lines) {
    Krw sum = Krw.ZERO;
    for (PricedLine line : lines) {
      sum = sum.plus(new Krw(line.lineTotalKrw()));
    }
    return sum.won();
  }
}
