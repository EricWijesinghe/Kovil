package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineNear;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerShipDeadlineListenerTest {

  @Test
  void queuesOneDeadlineNoticeKeyedByGroup() {
    NotifyApi notify = mock(NotifyApi.class);
    UUID group = UUID.fromString("0190a000-0000-7000-8000-000000000009");

    new SellerShipDeadlineListener(notify)
        .on(
            new SellerShipDeadlineNear(
                7L, group, "KV-1", "Linen shirt", Instant.parse("2026-12-10T09:00:00Z")));

    verify(notify)
        .enqueue(
            eq(7L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_SHIP_DEADLINE),
            eq(
                Map.of(
                    "orderNo", "KV-1",
                    "product", "Linen shirt",
                    "sellerOrderId", group.toString(),
                    "deadline", "12/10 18:00")));
  }

  @Test
  void deadlineTemplateRendersInBothLanguages() {
    Map<String, String> vars =
        Map.of("orderNo", "KV-1", "product", "Linen shirt", "deadline", "12/10 18:00");

    assertThat(TemplateCatalog.render(TemplateKey.SELLER_SHIP_DEADLINE, "en", vars).body())
        .contains("Linen shirt", "12/10 18:00");
    assertThat(TemplateCatalog.render(TemplateKey.SELLER_SHIP_DEADLINE, "ko", vars).body())
        .contains("Linen shirt", "12/10 18:00");
  }
}
