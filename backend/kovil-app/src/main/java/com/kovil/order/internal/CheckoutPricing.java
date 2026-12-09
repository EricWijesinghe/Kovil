package com.kovil.order.internal;

import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.shared.money.Krw;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.HashMap;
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

  /** Copies each SKU that has a deal price, leaving the catalog snapshots themselves untouched. */
  static Map<Long, SkuSnapshot> withDealPrices(
      Map<Long, SkuSnapshot> skus, Map<Long, Long> dealPrices) {
    Map<Long, SkuSnapshot> priced = new HashMap<>(skus);
    dealPrices.forEach(
        (skuId, price) -> {
          SkuSnapshot s = priced.get(skuId);
          if (s != null) {
            priced.put(
                skuId,
                new SkuSnapshot(
                    s.skuId(),
                    s.skuPublicId(),
                    s.productPublicId(),
                    s.sellerUserId(),
                    s.productTitle(),
                    s.size(),
                    s.color(),
                    price,
                    s.purchasable()));
          }
        });
    return priced;
  }

  /**
   * Shipping per seller group: the flat fee for each group whose subtotal is above zero and below
   * the free threshold. Mirrors the customer app's shippingFee so the summary matches the charge.
   */
  static long shippingKrw(Map<Long, List<PricedLine>> bySeller, long freeOverKrw, long feeKrw) {
    long fee = 0L;
    for (List<PricedLine> lines : bySeller.values()) {
      long groupSubtotal = subtotal(lines);
      if (groupSubtotal > 0 && groupSubtotal < freeOverKrw) {
        fee += feeKrw;
      }
    }
    return fee;
  }

  static long subtotal(List<PricedLine> lines) {
    Krw sum = Krw.ZERO;
    for (PricedLine line : lines) {
      sum = sum.plus(new Krw(line.lineTotalKrw()));
    }
    return sum.won();
  }
}
