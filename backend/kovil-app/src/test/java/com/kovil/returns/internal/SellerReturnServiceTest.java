package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.web.ApiException;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerReturnServiceTest {

  private static final long SELLER = 7L;
  private static final UUID ID = UUID.fromString("0190a000-0000-7000-8000-000000000010");
  private static final Instant RECEIVED = Instant.parse("2027-03-01T01:00:00Z"); // Mon 10:00 KST
  private static final Clock CLOCK = Clock.fixed(RECEIVED, ZoneOffset.UTC);

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TimeDealApi timeDeals = mock(TimeDealApi.class);
  private final ReturnQuoteService quotes = mock(ReturnQuoteService.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final SellerReturnService service =
      new SellerReturnService(repo, events, timeDeals, quotes, null, null, notify, CLOCK);

  @Test
  void passedExchangeWaitsForShipmentWithoutRefund() {
    stubLocked(row(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, null));

    service.inspect(SELLER, ID, new InspectionRequest(true, "ok"));

    verify(repo).update(eq(ID), any());
    verify(events, never()).publishEvent(any(ReturnRefundRequested.class));
    verify(repo, never()).insertReplacementLine(any(), anyLong(), anyInt());
  }

  @Test
  void shipExchangeSavesTrackingAddsLineAndNotifiesBuyer() {
    CarrierCode carrier = CarrierCode.values()[0];
    stubLocked(row(ReturnKind.EXCHANGE, ReturnStatus.INSPECTION_PASSED, null));
    UUID replacement = UUID.fromString("0190a000-0000-7000-8000-000000000011");
    when(repo.insertReplacementLine(any(), anyLong(), anyInt())).thenReturn(replacement);

    service.shipExchange(SELLER, ID, carrier, "KV-12345");

    verify(repo).setExchangeShipment(ID, carrier, "KV-12345");
    verify(notify)
        .enqueue(
            3L,
            NotifyCategory.SERVICE,
            TemplateKey.EXCHANGE_SHIPPED,
            Map.of("orderNo", ORDER_ID.toString(), "trackingNo", "KV-12345"));
  }

  @Test
  void shipExchangeRejectsReturnsAndUnpassedExchanges() {
    stubLocked(row(ReturnKind.RETURN, ReturnStatus.RECEIVED, null));
    assertThatThrownBy(() -> service.shipExchange(SELLER, ID, CarrierCode.values()[0], "KV-12345"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).setExchangeShipment(any(), any(), any());
  }

  @Test
  void autoRefundLeavesRowsStillInsideTheWindowAlone() {
    Instant now = Instant.parse("2027-03-03T14:00:00Z"); // Wed 23:00 KST, one hour before due
    when(repo.lockById(ID))
        .thenReturn(Optional.of(row(ReturnKind.RETURN, ReturnStatus.RECEIVED, RECEIVED)));

    assertThat(service.autoRefund(ID, now)).isFalse();
    verify(repo, never()).update(any(), any());
  }

  @Test
  void autoRefundCompletesUnconfirmedReturnAfterThreeBusinessDays() {
    Instant now = Instant.parse("2027-03-03T15:00:00Z"); // Thu 00:00 KST
    when(repo.lockById(ID))
        .thenReturn(Optional.of(row(ReturnKind.RETURN, ReturnStatus.RECEIVED, RECEIVED)));
    when(quotes.settle(any(), any(), any(), anyInt(), anyLong()))
        .thenReturn(
            new ReturnQuoteService.Settled(
                new RefundCalculator.Step(10_000L, 10_000L, 0L, 0L, 0L, 0L, List.of()), true));
    when(repo.lineFact(any())).thenReturn(new ReturnRepository.LineFact(55L, 1));

    assertThat(service.autoRefund(ID, now)).isTrue();

    verify(repo).update(eq(ID), any());
    verify(events).publishEvent(any(ReturnRefundRequested.class));
  }

  @Test
  void autoRefundIgnoresExchangesAndRowsSellerAlreadyDecided() {
    Instant now = Instant.parse("2027-03-10T00:00:00Z");
    when(repo.lockById(ID))
        .thenReturn(Optional.of(row(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, RECEIVED)))
        .thenReturn(Optional.of(row(ReturnKind.RETURN, ReturnStatus.COMPLETED, RECEIVED)));

    assertThat(service.autoRefund(ID, now)).isFalse();
    assertThat(service.autoRefund(ID, now)).isFalse();
    verify(repo, never()).update(any(), any());
  }

  private static final UUID ORDER_ID = UUID.fromString("0190a000-0000-7000-8000-000000000012");

  private void stubLocked(ReturnRow row) {
    when(repo.lockForSeller(ID, SELLER)).thenReturn(Optional.of(row));
  }

  private static ReturnRow row(ReturnKind kind, ReturnStatus status, Instant receivedAt) {
    return new ReturnRow(
        ID,
        ORDER_ID,
        UUID.fromString("0190a000-0000-7000-8000-000000000013"),
        UUID.fromString("0190a000-0000-7000-8000-000000000014"),
        3L,
        SELLER,
        kind,
        ReturnReason.CHANGED_MIND,
        1,
        kind == ReturnKind.EXCHANGE ? 9L : null,
        status,
        null,
        null,
        null,
        null,
        RECEIVED,
        null,
        null,
        null,
        receivedAt,
        null,
        null,
        null);
  }
}
