package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CheckoutPricingTest {

  private static SkuSnapshot sku(long id, long seller, long price, boolean live) {
    return new SkuSnapshot(
        id, UUID.randomUUID(), UUID.randomUUID(), seller, "T" + id, "M", "BLK", price, live);
  }

  private static Map<Long, SkuSnapshot> index(SkuSnapshot... skus) {
    return List.of(skus).stream()
        .collect(Collectors.toMap(SkuSnapshot::skuId, Function.identity()));
  }

  @Test
  void groupsLinesBySellerAndSumsKrw() {
    Map<Long, SkuSnapshot> skus =
        index(sku(1, 10, 25_000, true), sku(2, 10, 9_000, true), sku(3, 20, 100_000, true));
    CheckoutPricing.PricedCart priced =
        CheckoutPricing.price(
            List.of(new CartLine(1, 2), new CartLine(2, 1), new CartLine(3, 1)), skus);

    assertThat(priced.bySeller()).containsOnlyKeys(10L, 20L);
    assertThat(CheckoutPricing.subtotal(priced.bySeller().get(10L))).isEqualTo(59_000L);
    assertThat(CheckoutPricing.subtotal(priced.bySeller().get(20L))).isEqualTo(100_000L);
    assertThat(priced.itemsKrw()).isEqualTo(159_000L);
  }

  @Test
  void rejectsMissingOrUnlistedSku() {
    Map<Long, SkuSnapshot> skus = index(sku(1, 10, 1_000, false));
    assertThatThrownBy(() -> CheckoutPricing.price(List.of(new CartLine(1, 1)), skus))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.SKU_UNAVAILABLE));
    assertThatThrownBy(() -> CheckoutPricing.price(List.of(new CartLine(2, 1)), skus))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void shippingChargesTheFlatFeePerSellerBelowTheFreeThreshold() {
    Map<Long, SkuSnapshot> skus =
        index(sku(1, 10, 25_000, true), sku(2, 20, 60_000, true), sku(3, 30, 49_999, true));
    CheckoutPricing.PricedCart priced =
        CheckoutPricing.price(
            List.of(new CartLine(1, 1), new CartLine(2, 1), new CartLine(3, 1)), skus);

    // Seller 10 and 30 are under 50,000 (fee each); seller 20 reaches the threshold (free).
    assertThat(CheckoutPricing.shippingKrw(priced.bySeller(), 50_000L, 3_000L)).isEqualTo(6_000L);
  }

  @Test
  void shippingIsZeroForAnEmptyCartOrAFreeGroup() {
    assertThat(CheckoutPricing.shippingKrw(Map.of(), 50_000L, 3_000L)).isZero();
    Map<Long, SkuSnapshot> skus = index(sku(1, 10, 50_000, true));
    CheckoutPricing.PricedCart priced = CheckoutPricing.price(List.of(new CartLine(1, 1)), skus);
    assertThat(CheckoutPricing.shippingKrw(priced.bySeller(), 50_000L, 3_000L)).isZero();
  }
}
