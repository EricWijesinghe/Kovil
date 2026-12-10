package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class ShipDelayServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");
  private final OrderRepository repo = mock(OrderRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ShipDelayService service = new ShipDelayService(repo, events);

  @Test
  void flagsGroupsPaidBeforeDispatchDeadlineAndPublishesOnePerGroup() {
    UUID order = UUID.randomUUID();
    UUID sellerOrder = UUID.randomUUID();
    when(repo.claimShipDelays(eq(NOW.minus(Duration.ofDays(2))), eq(NOW), eq(100), any()))
        .thenReturn(List.of(new OrderRepository.DelayedGroup(sellerOrder, order, 7L, NOW)));

    int flagged = service.flagDue(NOW);

    assertThat(flagged).isEqualTo(1);
    verify(events).publishEvent(new ShipmentDelayed(order, sellerOrder, 7L));
  }

  @Test
  void emptyScanPublishesNothing() {
    when(repo.claimShipDelays(any(), any(), eq(100), any())).thenReturn(List.of());

    assertThat(service.flagDue(NOW)).isZero();
    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  void dueTestUsesBusinessDayDeadline() {
    when(repo.claimShipDelays(any(), any(), eq(100), any())).thenReturn(List.of());
    service.flagDue(NOW);
    ArgumentCaptor<Predicate<Instant>> due = ArgumentCaptor.captor();
    verify(repo).claimShipDelays(any(), any(), eq(100), due.capture());

    // NOW is Wed 12:00 KST: paid Mon 12:00 is due; paid Sat 13:00 is due only Tue 13:00 (due).
    assertThat(due.getValue().test(NOW.minus(Duration.ofDays(2)))).isTrue();
    assertThat(due.getValue().test(Instant.parse("2026-12-05T04:00:00Z"))).isTrue();
    // paid Mon 12:01 KST is due Wed 12:01, a minute after NOW.
    assertThat(due.getValue().test(NOW.minus(Duration.ofDays(2)).plusSeconds(60))).isFalse();
  }
}
