package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderStatusApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shipping.api.ShipmentStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ShipmentServiceTest {

  private static final Instant NOW = Instant.parse("2027-03-02T01:00:00Z");
  private static final long BUYER = 7L;
  private final ShipmentRepository repo = mock(ShipmentRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final OrderStatusApi orders = mock(OrderStatusApi.class);
  private final ShipmentService service =
      new ShipmentService(
          repo,
          events,
          Clock.fixed(NOW, ZoneOffset.UTC),
          new PurchaseConfirmer(repo, events, orders),
          orders);

  @Test
  void deliveredSnapshotMovesOrderAndPublishesOnce() {
    UUID sellerOrder = UUID.randomUUID();
    UUID order = UUID.randomUUID();
    ShipmentRow row = row(sellerOrder);
    when(repo.markSellerOrderDelivered(eq(sellerOrder), any()))
        .thenReturn(Optional.of(new ShipmentRepository.DeliveredOrder(order, BUYER)));

    service.applySnapshot(row, new TrackingSnapshot(CarrierStatus.DELIVERED, NOW, "Mapo branch"));

    verify(repo).recordPoll(row.id(), ShipmentStatus.DELIVERED, NOW, 0, NOW.plusSeconds(1800));
    verify(events).publishEvent(new OrderDelivered(order, sellerOrder, NOW, BUYER));
  }

  @Test
  void snapshotRecordsTrackingStepWithScanLocation() {
    ShipmentRow row = row(UUID.randomUUID());

    service.applySnapshot(row, new TrackingSnapshot(CarrierStatus.IN_TRANSIT, NOW, "Seongnam"));

    verify(repo).insertEvent(row.id(), NOW, ShipmentStatus.IN_TRANSIT, "Seongnam");
  }

  @Test
  void inTransitSnapshotLeavesOrderAlone() {
    ShipmentRow row = row(UUID.randomUUID());

    service.applySnapshot(row, new TrackingSnapshot(CarrierStatus.IN_TRANSIT, NOW, null));

    verify(repo).recordPoll(row.id(), ShipmentStatus.IN_TRANSIT, null, 0, NOW.plusSeconds(1800));
    verify(repo, never()).markSellerOrderDelivered(any(), any());
    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  void rejectsMalformedTrackingNumberBeforeTouchingDb() {
    assertThatThrownBy(
            () -> service.register(UUID.randomUUID(), CarrierCode.LOGEN, "bad tracking!"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertIfAbsent(any(), any(), any(), any());
  }

  @Test
  void foreignOrderIsNotFound() {
    UUID order = UUID.randomUUID();
    when(repo.orderOwnedBy(order, 7L)).thenReturn(false);

    assertThatThrownBy(() -> service.listForOrder(7L, order))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.status().value()).isEqualTo(404));
  }

  private static ShipmentRow row(UUID sellerOrder) {
    return new ShipmentRow(UUID.randomUUID(), sellerOrder, CarrierCode.EPOST, "1234567", 0);
  }
}
