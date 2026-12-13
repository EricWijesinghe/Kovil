package com.kovil.cart.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.cart.api.CartDtos.CartSellerView;
import com.kovil.cart.api.CartDtos.CartView;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerShippingFees;
import com.kovil.seller.api.SellerShippingFees.ShippingQuote;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The cart shows each seller's server-quoted shipping fee and free-shipping threshold. */
class CartViewsShippingTest {

  private static final long SELLER = 100L;

  @Test
  void eachSellerGroupCarriesItsQuoteAndThreshold() {
    CatalogSkuApi catalog = mock(CatalogSkuApi.class);
    InventoryApi inventory = mock(InventoryApi.class);
    SellerApi sellers = mock(SellerApi.class);
    UserAccounts users = mock(UserAccounts.class);
    SellerShippingFees shipping = mock(SellerShippingFees.class);
    when(catalog.findByIds(anyCollection())).thenReturn(List.of(sku(1L, 25_000L)));
    when(inventory.available(anyLong())).thenReturn(5);
    UserAccount account = mock(UserAccount.class);
    when(account.publicId()).thenReturn(UUID.randomUUID());
    when(users.findById(SELLER)).thenReturn(Optional.of(account));
    when(shipping.quote(eq(SELLER), eq(50_000L), anyCollection()))
        .thenReturn(new ShippingQuote(3_000L, 80_000L));

    CartView view =
        new CartViews(catalog, inventory, sellers, users, shipping)
            .build(List.of(new CartLine(1L, 2)));

    CartSellerView group = view.sellers().get(0);
    assertThat(group.subtotalKrw()).isEqualTo(50_000L);
    assertThat(group.shippingKrw()).isEqualTo(3_000L);
    assertThat(group.freeShippingMinKrw()).isEqualTo(80_000L);
  }

  private static SkuSnapshot sku(long id, long price) {
    return new SkuSnapshot(
        id, UUID.randomUUID(), UUID.randomUUID(), SELLER, "t", "M", "Black", price, true);
  }
}
