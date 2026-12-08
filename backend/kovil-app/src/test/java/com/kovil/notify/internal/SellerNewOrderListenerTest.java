package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerOrdersPaid;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerNewOrderListenerTest {

  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000003");

  @Test
  void queuesOneNewOrderNoticePerSeller() {
    NotifyApi notify = mock(NotifyApi.class);

    new SellerNewOrderListener(notify).on(new SellerOrdersPaid(ORDER, List.of(7L, 9L)));

    verify(notify)
        .enqueue(eq(7L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
    verify(notify)
        .enqueue(eq(9L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
  }

  @Test
  void sendsNothingWhenOrderHasNoSellerGroups() {
    NotifyApi notify = mock(NotifyApi.class);

    new SellerNewOrderListener(notify).on(new SellerOrdersPaid(ORDER, List.of()));

    verify(notify, never())
        .enqueue(eq(7L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
  }
}
