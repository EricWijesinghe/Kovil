package com.kovil.order.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderEvents.SellerShipDeadlinePassed;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineWarning;
import com.kovil.order.internal.ShipDeadlineRepository.OpenGroup;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ShipDeadlineServiceTest {

  private static final Instant PAID_AT = Instant.parse("2026-12-07T00:00:00Z");
  private static final Instant D1 = Instant.parse("2026-12-08T00:00:00Z");
  private static final Instant OVERDUE = Instant.parse("2026-12-09T00:00:01Z");
  private static final UUID SELLER_ORDER = UUID.fromString("00000000-0000-7000-8000-0000000000aa");
  private static final UUID ORDER = UUID.fromString("00000000-0000-7000-8000-0000000000bb");

  private final ShipDeadlineRepository repo = mock(ShipDeadlineRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ShipDeadlineService service = new ShipDeadlineService(repo, events);

  private OpenGroup group() {
    return new OpenGroup(SELLER_ORDER, ORDER, 7L, 9L, PAID_AT);
  }

  @Test
  void warnsSellerOnceOneDayBeforeDeadline() {
    when(repo.openGroupsPaidBefore(any(), eq(ShipDeadlineService.SCAN_LIMIT)))
        .thenReturn(List.of(group()));
    when(repo.recordAlert(SELLER_ORDER, ShipDeadline.Kind.WARNING, D1)).thenReturn(true);

    service.scan(D1);

    verify(events)
        .publishEvent(
            new SellerShipDeadlineWarning(SELLER_ORDER, 7L, PAID_AT.plusSeconds(172_800)));
  }

  @Test
  void alreadyRecordedAlertIsNotSentAgain() {
    when(repo.openGroupsPaidBefore(any(), eq(ShipDeadlineService.SCAN_LIMIT)))
        .thenReturn(List.of(group()));
    when(repo.recordAlert(SELLER_ORDER, ShipDeadline.Kind.WARNING, D1)).thenReturn(false);

    service.scan(D1);

    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  void overdueGroupNotifiesBuyerOfDelay() {
    when(repo.openGroupsPaidBefore(any(), eq(ShipDeadlineService.SCAN_LIMIT)))
        .thenReturn(List.of(group()));
    when(repo.recordAlert(SELLER_ORDER, ShipDeadline.Kind.OVERDUE, OVERDUE)).thenReturn(true);

    service.scan(OVERDUE);

    verify(events)
        .publishEvent(
            new SellerShipDeadlinePassed(
                ORDER, SELLER_ORDER, 7L, 9L, PAID_AT.plusSeconds(172_800)));
  }

  @Test
  void groupOutsideWindowIsIgnored() {
    when(repo.openGroupsPaidBefore(any(), eq(ShipDeadlineService.SCAN_LIMIT)))
        .thenReturn(List.of());

    service.scan(PAID_AT.plusSeconds(3600));

    verify(repo, never()).recordAlert(any(), any(), any());
  }
}
