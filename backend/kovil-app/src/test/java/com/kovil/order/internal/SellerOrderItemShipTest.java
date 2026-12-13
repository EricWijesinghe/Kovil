package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.SHIPPED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.WaybillCheck.TrackingLookup;
import com.kovil.order.internal.OrderRows.LineStatus;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.PackingKey;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Item ship and the item-to-group rollup: the group turns SHIPPED only when its last line ships.
 */
class SellerOrderItemShipTest {

  private static final long SELLER = 7L;
  private static final long BUYER = 3L;
  private static final UUID GROUP = UUID.fromString("00000000-0000-7000-8000-00000000000a");
  private static final UUID ORDER = UUID.fromString("00000000-0000-7000-8000-00000000000b");
  private static final UUID LINE_1 = UUID.fromString("00000000-0000-7000-8000-000000000001");
  private static final UUID LINE_2 = UUID.fromString("00000000-0000-7000-8000-000000000002");
  private static final UUID ADDRESS = UUID.fromString("00000000-0000-7000-8000-0000000000ad");
  private static final ShipmentRequest REQUEST = new ShipmentRequest("cj", "1234-5678");

  private final OrderRepository repo = mock(OrderRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final OrderService orders = mock(OrderService.class);
  private final FakeWaybillCheck waybills = new FakeWaybillCheck();
  private final PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
  private final SellerOrderService service =
      new SellerOrderService(
          repo,
          mock(OrderViews.class),
          events,
          orders,
          mock(CourierAddressPort.class),
          mock(com.kovil.seller.api.SellerSoldOutRecorder.class),
          new ShipmentEntry(waybills),
          new TransactionTemplate(txManager));

  private void givenGroup(OrderState status) {
    when(repo.lockSellerOrder(GROUP, SELLER))
        .thenReturn(
            Optional.of(
                new SellerOrderRow(
                    GROUP, ORDER, SELLER, status, 100L, null, null, null, null, null)));
    when(repo.packingKey(GROUP)).thenReturn(Optional.of(new PackingKey(BUYER, ADDRESS)));
    when(repo.trackingOwners(any(), any(), any())).thenReturn(List.of());
    when(repo.findOrder(ORDER))
        .thenReturn(
            Optional.of(
                new OrderRow(
                    ORDER, "KV-1", BUYER, OrderState.PAID, 100L, 0L, 0L, 100L, null, null, null)));
  }

  /** Item statuses are read before and after the write; the rollup reads them again. */
  private void givenItems(List<OrderState> before, List<OrderState> after) {
    when(repo.groupLineStatuses(GROUP)).thenReturn(lines(before)).thenReturn(lines(after));
  }

  private static List<LineStatus> lines(List<OrderState> states) {
    return List.of(new LineStatus(LINE_1, states.get(0)), new LineStatus(LINE_2, states.get(1)));
  }

  @Test
  void shippingOneOfTwoItemsKeepsGroupPreparing() {
    givenGroup(PREPARING);
    givenItems(List.of(PREPARING, PREPARING), List.of(SHIPPED, PREPARING));

    service.markItemShipped(SELLER, GROUP, LINE_1, REQUEST);

    verify(repo).setItemShipment(LINE_1, "CJ_LOGISTICS", "1234-5678");
    verify(repo, never()).updateSellerOrderStatus(any(), any());
    verify(events).publishEvent(any(OrderShipped.class));
  }

  @Test
  void shippingTheLastOpenItemMovesGroupToShipped() {
    givenGroup(PREPARING);
    givenItems(List.of(SHIPPED, PREPARING), List.of(SHIPPED, SHIPPED));

    service.markItemShipped(SELLER, GROUP, LINE_2, REQUEST);

    verify(repo).setItemShipment(LINE_2, "CJ_LOGISTICS", "1234-5678");
    verify(repo).updateSellerOrderStatus(GROUP, SHIPPED);
  }

  @Test
  void itemAlreadyShippedIsRejectedWithoutWriting() {
    givenGroup(PREPARING);
    givenItems(List.of(SHIPPED, PREPARING), List.of(SHIPPED, PREPARING));

    assertThatThrownBy(() -> service.markItemShipped(SELLER, GROUP, LINE_1, REQUEST))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setItemShipment(any(), any(), any());
  }

  @Test
  void unknownLineIsNotFound() {
    givenGroup(PREPARING);
    givenItems(List.of(PREPARING, PREPARING), List.of(PREPARING, PREPARING));

    assertThatThrownBy(() -> service.markItemShipped(SELLER, GROUP, UUID.randomUUID(), REQUEST))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setItemShipment(any(), any(), any());
  }

  @Test
  void unsupportedCarrierIsRejectedWith422BeforeAnyWrite() {
    givenGroup(PREPARING);
    givenItems(List.of(PREPARING, PREPARING), List.of(SHIPPED, PREPARING));

    assertThatThrownBy(
            () ->
                service.markItemShipped(
                    SELLER, GROUP, LINE_1, new ShipmentRequest("fedex", "1234-5678")))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
              assertThat(e.code()).isEqualTo(ErrorCode.CARRIER_UNSUPPORTED);
            });
    verify(repo, never()).lockSellerOrder(any(), anyLong());
    verify(repo, never()).setItemShipment(any(), any(), any());
  }

  @Test
  void groupShipNormalisesCarrierAliasToItsCode() {
    givenGroup(PREPARING);

    service.markShipped(SELLER, GROUP, new ShipmentRequest("CJ대한통운", "1234-5678"));

    verify(repo).setShipment(GROUP, "CJ_LOGISTICS", "1234-5678");
    verify(events).publishEvent(new OrderShipped(ORDER, GROUP, "CJ_LOGISTICS", "1234-5678", BUYER));
  }

  @Test
  void groupShipRejectsUnsupportedCarrier() {
    assertThatThrownBy(
            () -> service.markShipped(SELLER, GROUP, new ShipmentRequest("cjj", "1234-5678")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.CARRIER_UNSUPPORTED));
    verify(repo, never()).setShipment(any(), any(), any());
  }

  @Test
  void waybillTheCarrierCannotFindIsRejectedBeforeShipping() {
    givenGroup(PREPARING);
    waybills.answer(TrackingLookup.NOT_FOUND);

    assertThatThrownBy(() -> service.markShipped(SELLER, GROUP, REQUEST))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
              assertThat(e.code()).isEqualTo(ErrorCode.TRACKING_NOT_FOUND);
            });
    verify(repo, never()).setShipment(any(), any(), any());
    verify(events, never()).publishEvent(any(Object.class));
    verify(txManager, never()).getTransaction(any());
  }

  @Test
  void itemWaybillTheCarrierCannotFindIsRejected() {
    givenGroup(PREPARING);
    givenItems(List.of(PREPARING, PREPARING), List.of(SHIPPED, PREPARING));
    waybills.answer(TrackingLookup.NOT_FOUND);

    assertThatThrownBy(() -> service.markItemShipped(SELLER, GROUP, LINE_1, REQUEST))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.TRACKING_NOT_FOUND));
    verify(repo, never()).setItemShipment(any(), any(), any());
  }

  @Test
  void carrierLookupOutageIsRetryableAndShipsNothing() {
    givenGroup(PREPARING);
    waybills.answer(TrackingLookup.UNAVAILABLE);

    assertThatThrownBy(() -> service.markShipped(SELLER, GROUP, REQUEST))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
              assertThat(e.code()).isEqualTo(ErrorCode.TRACKING_LOOKUP_UNAVAILABLE);
            });
    verify(repo, never()).setShipment(any(), any(), any());
  }

  @Test
  void undoIsRefusedForItemOnlyGroups() {
    when(repo.lockSellerOrder(GROUP, SELLER))
        .thenReturn(
            Optional.of(
                new SellerOrderRow(
                    GROUP, ORDER, SELLER, SHIPPED, 100L, null, null, Instant.now(), null, null)));

    assertThatThrownBy(() -> service.undoShipment(SELLER, GROUP, Instant.now()))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).clearShipment(eq(GROUP));
    verify(repo, never()).setShipment(any(), any(), any());
    verify(repo, never()).updateSellerOrderStatus(any(), any());
    verify(events, never()).publishEvent(any(Object.class));
  }
}
