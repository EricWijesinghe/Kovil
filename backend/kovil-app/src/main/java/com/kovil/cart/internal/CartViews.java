package com.kovil.cart.internal;

import com.kovil.cart.api.CartDtos.CartItemView;
import com.kovil.cart.api.CartDtos.CartSellerView;
import com.kovil.cart.api.CartDtos.CartView;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerShippingFees;
import com.kovil.seller.api.SellerShippingFees.ShippingQuote;
import com.kovil.shared.money.Krw;
import com.kovil.user.api.UserAccounts;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Builds the cart view, grouped by seller, from stored lines plus live catalog and stock. */
@Component
class CartViews {

  private final CatalogSkuApi catalog;
  private final InventoryApi inventory;
  private final SellerApi sellers;
  private final UserAccounts users;
  private final SellerShippingFees shipping;

  CartViews(
      CatalogSkuApi catalog,
      InventoryApi inventory,
      SellerApi sellers,
      UserAccounts users,
      SellerShippingFees shipping) {
    this.catalog = catalog;
    this.inventory = inventory;
    this.sellers = sellers;
    this.users = users;
    this.shipping = shipping;
  }

  CartView build(List<CartLine> lines) {
    Map<Long, SkuSnapshot> skus = snapshots(lines);
    Map<Long, List<CartItemView>> bySeller = new LinkedHashMap<>();
    for (CartLine line : lines) {
      SkuSnapshot sku = skus.get(line.skuId());
      if (sku != null) {
        bySeller
            .computeIfAbsent(sku.sellerUserId(), k -> new ArrayList<>())
            .add(item(sku, line.qty()));
      }
    }
    List<CartSellerView> groups = bySeller.entrySet().stream().map(this::seller).toList();
    Krw total = groups.stream().map(g -> new Krw(g.subtotalKrw())).reduce(Krw.ZERO, Krw::plus);
    int count = bySeller.values().stream().flatMap(List::stream).mapToInt(CartItemView::qty).sum();
    return new CartView(groups, count, total.won(), "KRW");
  }

  private Map<Long, SkuSnapshot> snapshots(List<CartLine> lines) {
    Collection<Long> ids = lines.stream().map(CartLine::skuId).toList();
    return catalog.findByIds(ids).stream()
        .collect(Collectors.toMap(SkuSnapshot::skuId, Function.identity()));
  }

  private CartItemView item(SkuSnapshot sku, int qty) {
    int stock = inventory.available(sku.skuId());
    long lineTotal = new Krw(sku.priceKrw()).times(qty).won();
    return new CartItemView(
        sku.skuPublicId(),
        sku.productPublicId(),
        sku.productTitle(),
        sku.size(),
        sku.color(),
        qty,
        sku.priceKrw(),
        lineTotal,
        sku.purchasable() && stock >= qty,
        stock);
  }

  private CartSellerView seller(Map.Entry<Long, List<CartItemView>> group) {
    long sellerId = group.getKey();
    List<CartItemView> items = group.getValue();
    long subtotal =
        items.stream().map(i -> new Krw(i.lineTotalKrw())).reduce(Krw.ZERO, Krw::plus).won();
    ShippingQuote quote =
        shipping.quote(sellerId, subtotal, items.stream().map(CartItemView::productId).toList());
    return new CartSellerView(
        users.findById(sellerId).map(a -> a.publicId()).orElseThrow(),
        sellers.identityOf(sellerId).orElse(null),
        subtotal,
        quote.feeKrw(),
        quote.freeShippingMinKrw(),
        items);
  }
}
