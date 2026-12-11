package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerGroupPaid;
import com.kovil.order.api.OrderEvents.SellerOrdersPaid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerNewOrderListenerTest {

  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000003");

  @Test
  void queuesOneNewOrderNoticePerSeller() {
    NotifyApi notify = mock(NotifyApi.class);

    new SellerNewOrderListener(notify)
        .on(new SellerOrdersPaid(ORDER, "KV-1", List.of(group(7L), group(9L))));

    verify(notify)
        .enqueue(eq(7L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
    verify(notify)
        .enqueue(eq(9L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
  }

  @Test
  void noticeCarriesProductOptionAndDeadlineInSeoulTime() {
    NotifyApi notify = mock(NotifyApi.class);
    Instant deadline = Instant.parse("2026-12-10T09:00:00Z"); // 18:00 KST

    new SellerNewOrderListener(notify)
        .on(
            new SellerOrdersPaid(
                ORDER,
                "KV-1",
                List.of(new SellerGroupPaid(7L, "Linen shirt", "M / Navy", deadline))));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_NEW_ORDER),
            eq(
                Map.of(
                    "orderNo", "KV-1",
                    "product", "Linen shirt",
                    "option", "M / Navy",
                    "deadline", "12/10 18:00")));
  }

  @Test
  void sendsNothingWhenOrderHasNoSellerGroups() {
    NotifyApi notify = mock(NotifyApi.class);

    new SellerNewOrderListener(notify).on(new SellerOrdersPaid(ORDER, "KV-1", List.of()));

    verify(notify, never())
        .enqueue(eq(7L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NEW_ORDER), anyMap());
  }

  private static SellerGroupPaid group(long sellerId) {
    return new SellerGroupPaid(sellerId, "Linen shirt", "M / Navy", Instant.EPOCH);
  }
}
