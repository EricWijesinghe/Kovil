package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnExchangeShipped;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerReturnExchangeTest {

  private static final long SELLER = 20L;
  private static final long BUYER = 10L;
  private static final long SKU = 300L;
  private static final UUID ID = UUID.randomUUID();
  private static final UUID ORDER = UUID.randomUUID();
  private static final UUID LINE = UUID.randomUUID();
  private static final String TRACKING = "EXC-123456";

  private ReturnRepository repo;
  private ApplicationEventPublisher events;
  private ReturnQuoteService quotes;
  private SellerReturnService service;

  @BeforeEach
  void setUp() {
    repo = mock(ReturnRepository.class);
    events = mock(ApplicationEventPublisher.class);
    quotes = mock(ReturnQuoteService.class);
    service =
        new SellerReturnService(
            repo,
            events,
            mock(TimeDealApi.class),
            quotes,
            mock(FieldCipher.class),
            Clock.fixed(Instant.parse("2027-03-09T03:00:00Z"), ZoneOffset.UTC));
  }

  @Test
  void passedExchangeWithoutShipmentIsRejected() {
    givenRow(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, null);

    assertThatThrownBy(
            () -> service.inspect(SELLER, ID, new InspectionRequest(true, null, null, null)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).markExchangeShipment(any(), any(), any());
  }

  @Test
  void passedExchangeRecordsShipmentAndNotifiesBuyer() {
    givenRow(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, null);
    when(repo.insertReplacementLine(LINE, SKU, 1)).thenReturn(UUID.randomUUID());

    service.inspect(SELLER, ID, new InspectionRequest(true, "ok", CarrierCode.HANJIN, TRACKING));

    verify(repo).markExchangeShipment(ID, CarrierCode.HANJIN, TRACKING);
    verify(events).publishEvent(new ReturnExchangeShipped(ID, BUYER, ORDER, TRACKING));
  }

  @Test
  void failedExchangeNeedsNoShipment() {
    givenRow(ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, null);

    service.inspect(SELLER, ID, new InspectionRequest(false, "damaged", null, null));

    verify(repo, never()).markExchangeShipment(any(), any(), any());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void receiveStampsArrivalForTheAutoRefundClock() {
    givenRow(ReturnKind.RETURN, ReturnStatus.PICKUP_SCHEDULED, null);

    service.receive(SELLER, ID);

    verify(repo).markReceived(ID, Instant.parse("2027-03-09T03:00:00Z"));
  }

  @Test
  void returnWithinThreeBusinessDaysIsNotAutoRefunded() {
    // Arrived Fri 2027-03-05 KST; 3 business days end at Wed 2027-03-10 00:00 KST.
    Instant received = Instant.parse("2027-03-05T01:00:00Z");
    when(repo.receivedBefore(any(), eq(200)))
        .thenReturn(List.of(row(ReturnKind.RETURN, ReturnStatus.RECEIVED, received)));

    int refunded = service.autoRefundOverdue(Instant.parse("2027-03-09T14:59:00Z"));

    assertThat(refunded).isZero();
    verify(repo, never()).update(any(), any());
  }

  private void givenRow(ReturnKind kind, ReturnStatus status, Instant receivedAt) {
    ReturnRow row = row(kind, status, receivedAt);
    when(repo.lockForSeller(ID, SELLER)).thenReturn(Optional.of(row));
  }

  private static ReturnRow row(ReturnKind kind, ReturnStatus status, Instant receivedAt) {
    return new ReturnRow(
        ID,
        ORDER,
        UUID.randomUUID(),
        LINE,
        BUYER,
        SELLER,
        kind,
        ReturnReason.SIZE_MISMATCH,
        1,
        kind == ReturnKind.EXCHANGE ? SKU : null,
        status,
        null,
        null,
        null,
        null,
        Instant.parse("2027-03-01T00:00:00Z"),
        null,
        null,
        null,
        null,
        null,
        receivedAt);
  }
}
