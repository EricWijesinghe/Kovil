package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderEvents.ShippingDelayed;
import com.kovil.order.internal.OrderRows.OverdueSplit;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ShippingDelayServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");

  private final OrderRepository repo = mock(OrderRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
  private final ShippingDelayService service = new ShippingDelayService(repo, events, clock);
  private final OverdueSplit split = new OverdueSplit(UUID.randomUUID(), UUID.randomUUID(), 42L);

  @Test
  void firstNoticeRecordsDelayAndPublishesBuyerEvent() {
    when(repo.markDelayNoticed(eq(split.sellerOrderId()), eq(NOW), any())).thenReturn(true);

    assertThat(service.noticeOne(split)).isTrue();

    verify(events).publishEvent(new ShippingDelayed(split.orderId(), split.sellerOrderId(), 42L));
  }

  @Test
  void repeatedNoticeIsSkippedSoBuyerIsToldOnce() {
    when(repo.markDelayNoticed(any(), any(), any())).thenReturn(false);

    assertThat(service.noticeOne(split)).isFalse();

    verify(events, never()).publishEvent(any(ShippingDelayed.class));
  }

  @Test
  void cutoffIsTheDispatchDeadlineBeforeNow() {
    when(repo.dispatchOverdue(any(), eq(ShippingDelayService.BATCH_SIZE))).thenReturn(List.of());

    service.overdue();

    verify(repo)
        .dispatchOverdue(
            NOW.minus(TrackingAnomaly.DISPATCH_DEADLINE), ShippingDelayService.BATCH_SIZE);
  }
}
