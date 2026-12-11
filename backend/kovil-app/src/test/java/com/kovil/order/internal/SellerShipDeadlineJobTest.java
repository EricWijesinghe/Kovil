package com.kovil.order.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderEvents.SellerShipDeadlineNear;
import com.kovil.order.internal.OrderRows.DispatchDueRow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerShipDeadlineJobTest {

  private static final Instant NOW = Instant.parse("2026-12-09T09:00:00Z");

  @Test
  void windowIsDeadlineWithinTheNext24Hours() {
    OrderRepository repo = mock(OrderRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    when(repo.dispatchDue(any(), any(), anyInt())).thenReturn(List.of());

    new SellerShipDeadlineJob(repo, events, clock).remind();

    // Deadline = paidAt + 2 business days (2 to 4 calendar days): paidAt in (NOW-4d, NOW+24h-2d].
    verify(repo)
        .dispatchDue(
            eq(Instant.parse("2026-12-05T09:00:00Z")),
            eq(Instant.parse("2026-12-08T09:00:00Z")),
            eq(SellerShipDeadlineJob.BATCH_SIZE));
  }

  @Test
  void publishesOneReminderPerDueGroupWithItsDeadline() {
    OrderRepository repo = mock(OrderRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    UUID group = UUID.fromString("0190a000-0000-7000-8000-00000000000a");
    Instant paidAt = Instant.parse("2026-12-07T12:00:00Z");
    when(repo.dispatchDue(any(), any(), anyInt()))
        .thenReturn(List.of(new DispatchDueRow(group, 7L, "KV-1", "Linen shirt", paidAt)));

    new SellerShipDeadlineJob(repo, events, clock).remind();

    verify(events)
        .publishEvent(
            new SellerShipDeadlineNear(
                7L, group, "KV-1", "Linen shirt", Instant.parse("2026-12-09T12:00:00Z")));
  }

  @Test
  void skipsGroupsWhoseBusinessDayDeadlineAlreadyPassed() {
    OrderRepository repo = mock(OrderRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    UUID group = UUID.fromString("0190a000-0000-7000-8000-00000000000b");
    // Paid Friday: due Tuesday 2026-12-08, before NOW.
    Instant paidAt = Instant.parse("2026-12-04T12:00:00Z");
    when(repo.dispatchDue(any(), any(), anyInt()))
        .thenReturn(List.of(new DispatchDueRow(group, 7L, "KV-2", "Linen shirt", paidAt)));

    new SellerShipDeadlineJob(repo, events, clock).remind();

    verify(events, never()).publishEvent(any(Object.class));
  }
}
