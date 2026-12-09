package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.order.api.OrderDtos.BulkShipmentResult;
import com.kovil.order.api.OrderDtos.BulkShipmentRow;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.WaybillLookup;
import com.kovil.order.api.WaybillLookup.Verdict;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SellerOrderShipmentTest {

  private static final long SELLER = 7L;
  private static final UUID ORDER = UUID.fromString("00000000-0000-7000-8000-00000000000a");
  private static final UUID SELLER_ORDER = UUID.fromString("00000000-0000-7000-8000-00000000000b");
  private static final String CARRIER = "CJ_LOGISTICS";

  private OrderRepository repo;
  private WaybillLookup waybills;
  private SellerOrderService service;

  @BeforeEach
  void setUp() {
    repo = mock(OrderRepository.class);
    waybills = mock(WaybillLookup.class);
    when(waybills.verify(anyString(), anyString())).thenReturn(Verdict.OK);
    service =
        new SellerOrderService(
            repo,
            mock(OrderViews.class),
            mock(ApplicationEventPublisher.class),
            mock(OrderService.class),
            mock(CourierAddressPort.class),
            waybills,
            new TransactionTemplate(mock(PlatformTransactionManager.class)));
    when(repo.lockSellerOrder(SELLER_ORDER, SELLER)).thenReturn(Optional.of(preparing()));
    when(repo.packingKey(SELLER_ORDER))
        .thenReturn(Optional.of(new OrderRows.PackingKey(1L, UUID.randomUUID())));
    when(repo.trackingOwners(anyString(), anyString(), any())).thenReturn(List.of());
    when(repo.sellerOrders(ORDER)).thenReturn(List.of(shipped()));
    when(repo.findOrder(ORDER))
        .thenReturn(
            Optional.of(new OrderRow(ORDER, "O-1", 1L, null, 0, 0, 0, 0, null, null, null)));
  }

  @Test
  void carrierLookupOutageRefusesSave() {
    when(waybills.verify(anyString(), anyString())).thenReturn(Verdict.LOOKUP_FAILED);

    assertThatThrownBy(() -> service.markShipped(SELLER, SELLER_ORDER, request("1234-5678")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE));
    verify(repo, never()).setShipment(any(), anyString(), anyString());
  }

  @Test
  void unknownCarrierIsRejected() {
    when(waybills.verify(anyString(), anyString())).thenReturn(Verdict.UNKNOWN_CARRIER);
    assertThatThrownBy(
            () ->
                service.markShipped(SELLER, SELLER_ORDER, new ShipmentRequest("NOPE", "1234-5678")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    verify(repo, never()).setShipment(any(), anyString(), anyString());
  }

  @Test
  void bulkReportsPerRowAndKeepsGoodRows() {
    UUID missing = UUID.randomUUID();
    when(repo.lockSellerOrder(missing, SELLER)).thenReturn(Optional.empty());
    List<BulkShipmentRow> rows =
        List.of(
            new BulkShipmentRow(SELLER_ORDER, CARRIER, "1234-5678"),
            new BulkShipmentRow(missing, CARRIER, "1234-9999"));

    List<BulkShipmentResult> results = service.markShippedBulk(SELLER, rows);

    assertThat(results).hasSize(2);
    assertThat(results.get(0).saved()).isTrue();
    assertThat(results.get(1).saved()).isFalse();
    assertThat(results.get(1).errorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    verify(repo).setShipment(SELLER_ORDER, CARRIER, "1234-5678");
  }

  @Test
  void bulkRejectsEmptyBatch() {
    assertThatThrownBy(() -> service.markShippedBulk(SELLER, List.of()))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
  }

  private static ShipmentRequest request(String tracking) {
    return new ShipmentRequest(CARRIER, tracking);
  }

  private static SellerOrderRow preparing() {
    return row(OrderState.PREPARING);
  }

  private static SellerOrderRow shipped() {
    return row(OrderState.SHIPPED);
  }

  private static SellerOrderRow row(OrderState status) {
    return new SellerOrderRow(SELLER_ORDER, ORDER, SELLER, status, 0, null, null, null);
  }
}
