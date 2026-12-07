package com.kovil.priceprotect.internal;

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
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PriceDropListenerTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void notifiesRecentBuyersOnDrop() {
    UUID product = UUID.randomUUID();
    PriceProtectionRepository repo = mock(PriceProtectionRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    when(repo.dropRecipients(eq(product), eq(40_000L), any())).thenReturn(List.of(7L, 8L));
    PriceDropListener listener = new PriceDropListener(repo, notify, CLOCK);

    listener.onPriceChanged(new ProductPriceChanged(product, 50_000L, 40_000L));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.PRICE_PROTECTION_AVAILABLE),
            eq(Map.of("productId", product.toString())));
    verify(notify).enqueue(eq(8L), any(), any(), any());
  }

  @Test
  void ignoresPriceIncrease() {
    PriceProtectionRepository repo = mock(PriceProtectionRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    PriceDropListener listener = new PriceDropListener(repo, notify, CLOCK);

    listener.onPriceChanged(new ProductPriceChanged(UUID.randomUUID(), 40_000L, 50_000L));

    verify(repo, never()).dropRecipients(any(), anyLong(), any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }
}
