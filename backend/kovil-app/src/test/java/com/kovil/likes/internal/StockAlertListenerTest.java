package com.kovil.likes.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.inventory.api.ProductRestocked;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StockAlertListenerTest {

  private static final UUID PRODUCT = Ids.newUuidV7();
  private static final long SELLER = 2L;

  private final StockAlertRepository alerts = mock(StockAlertRepository.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final StockAlertListener listener = new StockAlertListener(alerts, notify);

  @Test
  void notifiesSubscribersWhenProductHasStock() {
    when(alerts.hasSellable(PRODUCT)).thenReturn(true);
    when(alerts.title(PRODUCT)).thenReturn(Optional.of("Linen shirt"));
    when(alerts.takeSubscribers(PRODUCT)).thenReturn(List.of(10L, 11L));

    listener.onApproved(new ProductApproved(PRODUCT, SELLER));

    Map<String, String> vars = Map.of("productId", PRODUCT.toString(), "body", "Linen shirt");
    verify(notify).enqueue(10L, NotifyCategory.SERVICE, TemplateKey.RESTOCK_ALERT, vars);
    verify(notify).enqueue(11L, NotifyCategory.SERVICE, TemplateKey.RESTOCK_ALERT, vars);
  }

  @Test
  void restockedReturnedStockAlertsSubscribersToo() {
    when(alerts.hasSellable(PRODUCT)).thenReturn(true);
    when(alerts.title(PRODUCT)).thenReturn(Optional.of("Linen shirt"));
    when(alerts.takeSubscribers(PRODUCT)).thenReturn(List.of(12L));

    listener.onRestocked(new ProductRestocked(PRODUCT));

    Map<String, String> vars = Map.of("productId", PRODUCT.toString(), "body", "Linen shirt");
    verify(notify).enqueue(12L, NotifyCategory.SERVICE, TemplateKey.RESTOCK_ALERT, vars);
  }

  @Test
  void keepsSubscriptionsWhenStillSoldOut() {
    when(alerts.hasSellable(PRODUCT)).thenReturn(false);

    listener.onApproved(new ProductApproved(PRODUCT, SELLER));
    listener.onRestocked(new ProductRestocked(PRODUCT));

    verify(alerts, never()).takeSubscribers(any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }
}
