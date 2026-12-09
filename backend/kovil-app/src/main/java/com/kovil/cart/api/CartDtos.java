package com.kovil.cart.api;

import com.kovil.seller.api.SellerIdentityView;
import java.util.List;
import java.util.UUID;

/** Wire shapes for /v1/cart. Money is KRW as a whole-number long. */
public final class CartDtos {

  private CartDtos() {}

  public record CartView(
      List<CartSellerView> sellers, int itemCount, long totalKrw, String currency) {}

  /**
   * shippingKrw is the seller's buyer fee for this sub-total; freeShippingMinKrw null means none.
   */
  public record CartSellerView(
      UUID sellerId,
      SellerIdentityView identity,
      long subtotalKrw,
      long shippingKrw,
      Long freeShippingMinKrw,
      List<CartItemView> items) {}

  public record CartItemView(
      UUID skuId,
      UUID productId,
      String productTitle,
      String size,
      String color,
      int qty,
      long unitPriceKrw,
      long lineTotalKrw,
      boolean available,
      int availableStock) {}

  public record CartItemUpdate(int qty) {}

  /** One guest-cart line sent on sign-in. */
  public record MergeItem(UUID skuId, int qty) {}

  public record CartMerge(List<MergeItem> items) {}
}
