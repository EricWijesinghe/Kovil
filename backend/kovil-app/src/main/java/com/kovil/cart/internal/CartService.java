package com.kovil.cart.internal;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartDtos.CartView;
import com.kovil.cart.api.CartDtos.MergeItem;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cart commands. Quantities are checked against live stock; the checkout re-checks under lock. */
@Service
public class CartService implements CartApi {

  static final int MIN_QTY = 1;
  static final int MAX_QTY = 99;
  static final int MAX_MERGE_ITEMS = 100;

  private final CartRepository carts;
  private final CatalogSkuApi catalog;
  private final InventoryApi inventory;
  private final CartViews views;

  CartService(
      CartRepository carts, CatalogSkuApi catalog, InventoryApi inventory, CartViews views) {
    this.carts = carts;
    this.catalog = catalog;
    this.inventory = inventory;
    this.views = views;
  }

  @Transactional(readOnly = true)
  public CartView get(long userId) {
    return views.build(carts.lines(userId));
  }

  /**
   * Merges guest lines into the account cart. Lines that are unknown, unpurchasable or out of stock
   * are skipped; quantities are clamped to live stock and MAX_QTY.
   */
  @Transactional
  public CartView merge(long userId, List<MergeItem> items) {
    if (items == null || items.size() > MAX_MERGE_ITEMS) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "merge accepts at most " + MAX_MERGE_ITEMS + " items");
    }
    long cartId = carts.ensureCart(userId);
    for (MergeItem item : items) {
      if (item == null || item.skuId() == null || item.qty() < MIN_QTY) {
        continue;
      }
      catalog
          .findByPublicId(item.skuId())
          .filter(SkuSnapshot::purchasable)
          .ifPresent(sku -> mergeSku(cartId, sku.skuId(), item.qty()));
    }
    return get(userId);
  }

  private void mergeSku(long cartId, long skuId, int qty) {
    int capped = Math.min(qty, Math.min(MAX_QTY, inventory.available(skuId)));
    if (capped >= MIN_QTY) {
      carts.mergeItem(cartId, skuId, capped);
    }
  }

  @Transactional
  public CartView setQty(long userId, UUID skuPublicId, int qty) {
    if (qty < MIN_QTY || qty > MAX_QTY) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "qty must be between 1 and 99");
    }
    SkuSnapshot sku =
        catalog
            .findByPublicId(skuPublicId)
            .filter(SkuSnapshot::purchasable)
            .orElseThrow(CartService::notFound);
    if (inventory.available(sku.skuId()) < qty) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          InventoryApi.OUT_OF_STOCK,
          "Requested quantity exceeds available stock");
    }
    long cartId = carts.ensureCart(userId);
    carts.upsertItem(cartId, sku.skuId(), qty);
    return get(userId);
  }

  @Transactional
  public CartView remove(long userId, UUID skuPublicId) {
    SkuSnapshot sku = catalog.findByPublicId(skuPublicId).orElseThrow(CartService::notFound);
    long cartId = carts.findCartId(userId).orElseThrow(CartService::notFound);
    if (carts.deleteItem(cartId, sku.skuId()) == 0) {
      throw notFound();
    }
    return get(userId);
  }

  @Override
  @Transactional(readOnly = true)
  public List<CartLine> checkoutLines(long userId) {
    return carts.lines(userId);
  }

  @Override
  @Transactional
  public void clear(long userId) {
    carts.deleteAll(userId);
  }

  @Override
  @Transactional
  public void restore(long userId, List<CartLine> lines) {
    long cartId = carts.ensureCart(userId);
    lines.forEach(line -> mergeSku(cartId, line.skuId(), line.qty()));
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }
}
