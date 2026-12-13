package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderNumbers;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ExchangeShipmentServiceTest {

  private static final long SELLER = 7L;
  private static final long BUYER = 11L;
  private static final UUID ID = UUID.randomUUID();
  private static final UUID ORDER = UUID.randomUUID();
  private static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");
  private static final String TRACKING = "689312047710";

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final OrderNumbers orderNumbers = mock(OrderNumbers.class);
  private final ExchangeShipmentService service =
      new ExchangeShipmentService(repo, notify, orderNumbers, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void passedExchangeRecordsWaybillAndNotifiesBuyer() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.COMPLETED, null)))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.COMPLETED, NOW)));
    when(repo.waybillInUse(CarrierCode.CJ_LOGISTICS, TRACKING, ID)).thenReturn(false);
    when(repo.markExchangeShipped(ID, CarrierCode.CJ_LOGISTICS, TRACKING, NOW)).thenReturn(true);
    when(orderNumbers.orderNoOf(ORDER)).thenReturn(Optional.of("KV-20261214-0001"));

    ReturnView view = service.ship(SELLER, ID, CarrierCode.CJ_LOGISTICS, " " + TRACKING + " ");

    verify(repo).markExchangeShipped(ID, CarrierCode.CJ_LOGISTICS, TRACKING, NOW);
    verify(notify)
        .enqueue(
            BUYER,
            NotifyCategory.SERVICE,
            TemplateKey.EXCHANGE_SHIPPED,
            Map.of("orderNo", "KV-20261214-0001", "trackingNo", TRACKING));
    assertThat(view.exchangeCarrier()).isEqualTo(CarrierCode.CJ_LOGISTICS);
    assertThat(view.exchangeTrackingNo()).isEqualTo(TRACKING);
    assertThat(view.exchangeShippedAt()).isEqualTo(NOW);
  }

  @Test
  void returnClaimHasNoExchangeShipment() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.RETURN, ReturnStatus.COMPLETED, null)));

    assertConflict(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING));
  }

  @Test
  void exchangeBeforeInspectionPassedIsRefused() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, null)));

    assertConflict(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING));
  }

  @Test
  void failedInspectionIsRefused() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.INSPECTION_FAILED, null)));

    assertConflict(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING));
  }

  @Test
  void secondShipmentIsRefused() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.COMPLETED, NOW)));

    assertConflict(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING));
  }

  @Test
  void waybillAlreadyUsedIsRefused() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.COMPLETED, null)));
    when(repo.waybillInUse(CarrierCode.HANJIN, TRACKING, ID)).thenReturn(true);

    assertThatThrownBy(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ReturnErrors.WAYBILL_IN_USE));
    verify(repo, never()).markExchangeShipped(any(), any(), anyString(), any());
  }

  @Test
  void anotherSellersClaimIsNotFound() {
    when(repo.lockForSeller(ID, SELLER)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.ship(SELLER, ID, CarrierCode.HANJIN, TRACKING))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void orderIdStandsInWhenOrderNumberIsUnknown() {
    when(repo.lockForSeller(ID, SELLER))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.COMPLETED, null)));
    when(repo.markExchangeShipped(ID, CarrierCode.LOTTE, TRACKING, NOW)).thenReturn(true);
    when(orderNumbers.orderNoOf(ORDER)).thenReturn(Optional.empty());

    service.ship(SELLER, ID, CarrierCode.LOTTE, TRACKING);

    verify(notify)
        .enqueue(
            eq(BUYER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.EXCHANGE_SHIPPED),
            eq(Map.of("orderNo", ORDER.toString(), "trackingNo", TRACKING)));
  }

  private void assertConflict(Runnable call) {
    assertThatThrownBy(call::run)
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
    verify(repo, never()).markExchangeShipped(any(), any(), anyString(), any());
    verify(notify, never()).enqueue(any(Long.class), any(), any(), anyMap());
  }

  private static ReturnRow row(ReturnKind kind, ReturnStatus status, Instant shippedAt) {
    boolean shipped = shippedAt != null;
    return new ReturnRow(
        ID,
        ORDER,
        UUID.randomUUID(),
        UUID.randomUUID(),
        BUYER,
        SELLER,
        kind,
        ReturnReason.SIZE_MISMATCH,
        1,
        kind == ReturnKind.EXCHANGE ? 99L : null,
        status,
        CarrierCode.CJ_LOGISTICS,
        "111122223333",
        null,
        status == ReturnStatus.COMPLETED && kind == ReturnKind.EXCHANGE ? UUID.randomUUID() : null,
        Instant.EPOCH,
        null,
        null,
        null,
        null,
        null,
        null,
        shipped ? CarrierCode.CJ_LOGISTICS : null,
        shipped ? TRACKING : null,
        shippedAt);
  }
}
