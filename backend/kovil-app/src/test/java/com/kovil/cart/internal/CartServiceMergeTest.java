package com.kovil.cart.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.cart.api.CartDtos.MergeItem;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CartServiceMergeTest {

  private static final long USER = 7L;
  private static final long CART = 11L;

  private CartRepository carts;
  private CatalogSkuApi catalog;
  private InventoryApi inventory;
  private CartService service;

  @BeforeEach
  void setUp() {
    carts = mock(CartRepository.class);
    catalog = mock(CatalogSkuApi.class);
    inventory = mock(InventoryApi.class);
    service = new CartService(carts, catalog, inventory, mock(CartViews.class));
    when(carts.ensureCart(USER)).thenReturn(CART);
  }

  @Test
  void mergesPurchasableLineClampedToStock() {
    UUID publicId = UUID.randomUUID();
    stubSku(publicId, 42L, true);
    when(inventory.available(42L)).thenReturn(3);

    service.merge(USER, List.of(new MergeItem(publicId, 5)));

    verify(carts).mergeItem(CART, 42L, 3);
  }

  @Test
  void skipsUnpurchasableUnknownAndEmptyStockLines() {
    UUID soldOut = UUID.randomUUID();
    UUID unknown = UUID.randomUUID();
    stubSku(soldOut, 1L, true);
    when(inventory.available(1L)).thenReturn(0);
    when(catalog.findByPublicId(unknown)).thenReturn(Optional.empty());
    UUID hidden = UUID.randomUUID();
    stubSku(hidden, 2L, false);

    service.merge(
        USER,
        List.of(new MergeItem(soldOut, 1), new MergeItem(unknown, 1), new MergeItem(hidden, 1)));

    verify(carts, never()).mergeItem(anyLong(), anyLong(), anyInt());
  }

  @Test
  void rejectsOversizedMerge() {
    List<MergeItem> items =
        java.util.stream.IntStream.range(0, CartService.MAX_MERGE_ITEMS + 1)
            .mapToObj(i -> new MergeItem(UUID.randomUUID(), 1))
            .toList();

    assertThatThrownBy(() -> service.merge(USER, items))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
  }

  private void stubSku(UUID publicId, long skuId, boolean purchasable) {
    SkuSnapshot sku =
        new SkuSnapshot(
            skuId, publicId, UUID.randomUUID(), 9L, "t", "M", "Black", 1000L, purchasable);
    when(catalog.findByPublicId(publicId)).thenReturn(Optional.of(sku));
  }
}
