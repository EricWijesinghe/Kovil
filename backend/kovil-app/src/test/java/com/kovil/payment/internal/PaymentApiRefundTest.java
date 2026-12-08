package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.RefundAccount;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class PaymentApiRefundTest {

  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final UUID PAYMENT = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final UUID REFUND = UUID.fromString("0190a000-0000-7000-8000-000000000003");
  private static final long CAPTURED = 50_000L;
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  private PaymentRepository repository;
  private ApplicationEventPublisher events;
  private FieldCipher cipher;
  private PaymentApiImpl api;

  @BeforeEach
  void setUp() {
    repository = mock(PaymentRepository.class);
    events = mock(ApplicationEventPublisher.class);
    PaymentTransitions transitions = mock(PaymentTransitions.class);
    cipher = mock(FieldCipher.class);
    api =
        new PaymentApiImpl(
            repository, transitions, events, cipher, CLOCK, mock(TossCheckoutParamsFactory.class));
    Intent intent =
        new Intent(
            UUID.randomUUID(),
            ORDER,
            11L,
            CAPTURED,
            "CONFIRMED",
            Instant.parse("2027-01-01T00:00:00Z"));
    when(repository.findIntentByOrder(ORDER)).thenReturn(Optional.of(intent));
    givenPaymentMethod("CARD");
  }

  private void givenPaymentMethod(String method) {
    Intent intent = repository.findIntentByOrder(ORDER).orElseThrow();
    when(repository.findPaymentByIntent(intent.id()))
        .thenReturn(
            Optional.of(
                new Payment(PAYMENT, intent.id(), "pk_1", CAPTURED, "APPROVED", method, null)));
  }

  /** The PG call is not made in the caller's transaction: only a reservation and an event. */
  @Test
  void partialRefundReservesAndDefersGatewayCallToAfterCommit() {
    when(repository.insertPendingRefund(REFUND, PAYMENT, 10_000L, "RETURN", null)).thenReturn(true);
    when(repository.addRefunded(PAYMENT, 10_000L, 0L)).thenReturn(true);

    api.refundPartial(ORDER, 10_000L, 0L, "RETURN", REFUND, null);

    verify(events).publishEvent(new RefundReserved(REFUND));
  }

  @Test
  void virtualAccountPartialRefundSealsTheAccountForThePg() {
    givenPaymentMethod("VBANK");
    byte[] sealed = {1, 2, 3};
    RefundAccount account = new RefundAccount("088", "1101234567890", "Kim Minsu");
    when(cipher.encrypt(anyString())).thenReturn(sealed);
    when(repository.insertPendingRefund(REFUND, PAYMENT, 10_000L, "RETURN", sealed))
        .thenReturn(true);
    when(repository.addRefunded(PAYMENT, 10_000L, 0L)).thenReturn(true);

    api.refundPartial(ORDER, 10_000L, 0L, "RETURN", REFUND, account);

    verify(repository).insertPendingRefund(REFUND, PAYMENT, 10_000L, "RETURN", sealed);
    verify(events).publishEvent(new RefundReserved(REFUND));
  }

  @Test
  void virtualAccountPartialRefundWithoutAccountRejectedBeforeReservation() {
    givenPaymentMethod("VBANK");

    assertThatThrownBy(() -> api.refundPartial(ORDER, 10_000L, 0L, "RETURN", REFUND, null))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    verify(repository, never()).insertPendingRefund(any(), any(), anyLong(), anyString(), any());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void refundBeyondCapturedRejectedWithoutReservationEvent() {
    when(repository.insertPendingRefund(eq(REFUND), any(), anyLong(), anyString(), any()))
        .thenReturn(true);
    when(repository.addRefunded(any(), anyLong(), anyLong())).thenReturn(false);

    assertThatThrownBy(() -> api.refundPartial(ORDER, 30_000L, 0L, "RETURN", REFUND, null))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.CONFLICT);
    verify(events, never()).publishEvent(any());
  }

  @Test
  void replayedRefundKeyIsNoOp() {
    when(repository.insertPendingRefund(REFUND, PAYMENT, 10_000L, "RETURN", null))
        .thenReturn(false);

    api.refundPartial(ORDER, 10_000L, 0L, "RETURN", REFUND, null);

    verify(repository, never()).addRefunded(any(), anyLong(), anyLong());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void fullCancelReservesOnlyRemainingAmount() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.of(40_000L));
    when(repository.addRefunded(PAYMENT, 40_000L, 0L)).thenReturn(true);

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository).addRefunded(PAYMENT, 40_000L, 0L);
    verify(repository).insertPendingRefund(any(), eq(PAYMENT), eq(40_000L), eq("CANCEL"), any());
    verify(events).publishEvent(any(RefundReserved.class));
  }

  @Test
  void fullCancelNoOpWhenFullyRefunded() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.of(0L));

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository, never()).addRefunded(any(), anyLong(), anyLong());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void fullCancelNoOpWhenNotApproved() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.empty());

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository, never()).addRefunded(any(), anyLong(), anyLong());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void nonPositiveAmountRejected() {
    assertThatThrownBy(() -> api.refundPartial(ORDER, 0L, 0L, "RETURN", REFUND, null))
        .isInstanceOf(IllegalArgumentException.class);
    verify(events, never()).publishEvent(any());
  }
}
