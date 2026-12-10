package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderStatusApi;
import com.kovil.order.api.PurchaseAutoConfirmed;
import com.kovil.shared.web.ApiException;
import com.kovil.shipping.api.PurchaseConfirmation;
import com.kovil.shipping.api.PurchaseConfirmed;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class PurchaseConfirmationTest {

  private static final Instant NOW = Instant.parse("2027-03-10T01:00:00Z");
  private static final long BUYER = 7L;
  private static final int DAYS = 7;

  private final ShipmentRepository repo = mock(ShipmentRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
  private final OrderStatusApi orders = mock(OrderStatusApi.class);
  private final PurchaseConfirmer confirmer = new PurchaseConfirmer(repo, events, orders);
  private final ShipmentService service =
      new ShipmentService(repo, events, clock, confirmer, orders);
  private final UUID order = UUID.randomUUID();

  @Test
  void buyerConfirmPublishesOneEventPerSellerOrder() {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    when(repo.orderOwnedBy(order, BUYER)).thenReturn(true);
    when(repo.confirmDelivered(eq(order), isNull(), eq(NOW), eq(ShippingPolicy.BATCH_SIZE)))
        .thenReturn(
            List.of(
                new ShipmentRepository.ConfirmedRef(first, order, 1L),
                new ShipmentRepository.ConfirmedRef(second, order, 1L)));

    PurchaseConfirmation result = service.confirmPurchase(BUYER, order);

    assertThat(result).isEqualTo(new PurchaseConfirmation(order, 2));
    verify(events).publishEvent(new PurchaseConfirmed(order, first, NOW));
    verify(events).publishEvent(new PurchaseConfirmed(order, second, NOW));
    verify(orders, times(2)).syncAggregate(order);
  }

  @Test
  void repeatConfirmAfterFirstIsOkWithoutEvents() {
    when(repo.orderOwnedBy(order, BUYER)).thenReturn(true);
    when(repo.confirmDelivered(any(), any(), any(), anyInt())).thenReturn(List.of());
    when(repo.hasConfirmed(order)).thenReturn(true);

    assertThat(service.confirmPurchase(BUYER, order)).isEqualTo(new PurchaseConfirmation(order, 0));
    verify(events, org.mockito.Mockito.never()).publishEvent(any());
  }

  @Test
  void notDeliveredYetIsConflict() {
    when(repo.orderOwnedBy(order, BUYER)).thenReturn(true);
    when(repo.confirmDelivered(any(), any(), any(), anyInt())).thenReturn(List.of());
    when(repo.hasConfirmed(order)).thenReturn(false);

    assertThatThrownBy(() -> service.confirmPurchase(BUYER, order))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
  }

  @Test
  void foreignOrderIsNotFoundAndNothingConfirmed() {
    when(repo.orderOwnedBy(order, BUYER)).thenReturn(false);

    assertThatThrownBy(() -> service.confirmPurchase(BUYER, order))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(repo, org.mockito.Mockito.never()).confirmDelivered(any(), any(), any(), anyInt());
  }

  @Test
  void autoRunUsesWindowCutoffAndSameEventPath() {
    PurchaseConfirmationJob job = new PurchaseConfirmationJob(confirmer, events, clock, DAYS);
    UUID sellerOrder = UUID.randomUUID();
    Instant cutoff = NOW.minus(Duration.ofDays(DAYS));
    when(repo.confirmDelivered(isNull(), eq(cutoff), eq(NOW), eq(ShippingPolicy.BATCH_SIZE)))
        .thenReturn(List.of(new ShipmentRepository.ConfirmedRef(sellerOrder, order, 1L)));

    assertThat(job.confirmDue()).isEqualTo(1);
    verify(events).publishEvent(new PurchaseConfirmed(order, sellerOrder, NOW));
    verify(events).publishEvent(new PurchaseAutoConfirmed(order, sellerOrder, 1L));
  }
}
