package com.kovil.likes.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WishlistPriceDropListenerTest {

  @Test
  void alertsEveryLikerWhenDropLandsBelowCompareAt() {
    UUID product = UUID.randomUUID();
    LikeRepository repo = mock(LikeRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    when(repo.productId(product)).thenReturn(Optional.of(9L));
    when(repo.likerIds(9L)).thenReturn(List.of(7L, 8L));
    when(repo.thumbnail(9L)).thenReturn(Optional.of("https://img.example.com/coat.jpg"));
    WishlistPriceDropListener listener = new WishlistPriceDropListener(repo, notify);

    listener.onPriceChanged(new ProductPriceChanged(product, 50_000L, 40_000L, 50_000L));

    Map<String, String> vars =
        Map.of(
            "productId", product.toString(),
            "percent", "20",
            "imageUrl", "https://img.example.com/coat.jpg");
    verify(notify)
        .enqueue(
            eq(7L), eq(NotifyCategory.MARKETING), eq(TemplateKey.WISHLIST_PRICE_DROP), eq(vars));
    verify(notify).enqueue(eq(8L), any(), any(), any());
  }

  @Test
  void dropWithoutCompareAtIsNotASaleSoNoAlert() {
    UUID product = UUID.randomUUID();
    LikeRepository repo = mock(LikeRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    when(repo.productId(product)).thenReturn(Optional.of(9L));
    WishlistPriceDropListener listener = new WishlistPriceDropListener(repo, notify);

    listener.onPriceChanged(new ProductPriceChanged(product, 50_000L, 40_000L));
    listener.onPriceChanged(new ProductPriceChanged(product, 50_000L, 40_000L, 40_000L));

    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  @Test
  void ignoresPriceIncreaseAndZeroBase() {
    LikeRepository repo = mock(LikeRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    WishlistPriceDropListener listener = new WishlistPriceDropListener(repo, notify);

    listener.onPriceChanged(new ProductPriceChanged(UUID.randomUUID(), 40_000L, 50_000L));
    listener.onPriceChanged(new ProductPriceChanged(UUID.randomUUID(), 0L, -1L));

    verify(repo, never()).productId(any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  @Test
  void discountPercentRoundsDown() {
    assertThat(WishlistPriceDropListener.discountPercent(50_000L, 40_000L)).isEqualTo(20L);
    assertThat(WishlistPriceDropListener.discountPercent(3L, 2L)).isEqualTo(33L);
  }
}
