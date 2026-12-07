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

import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PaymentApiRefundTest {

  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final UUID PAYMENT = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final UUID REFUND = UUID.fromString("0190a000-0000-7000-8000-000000000003");
  private static final long CAPTURED = 50_000L;
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  private PaymentRepository repository;
  private PaymentGateway gateway;
  private PaymentApiImpl api;

  @BeforeEach
  void setUp() {
    repository = mock(PaymentRepository.class);
    gateway = mock(PaymentGateway.class);
    PaymentTransitions transitions = mock(PaymentTransitions.class);
    api = new PaymentApiImpl(repository, transitions, gateway, CLOCK);
    Intent intent =
        new Intent(
            UUID.randomUUID(),
            ORDER,
            11L,
            CAPTURED,
            "CONFIRMED",
            Instant.parse("2027-01-01T00:00:00Z"));
    when(repository.findIntentByOrder(ORDER)).thenReturn(Optional.of(intent));
    when(repository.findPaymentByIntent(intent.id()))
        .thenReturn(
            Optional.of(
                new Payment(PAYMENT, intent.id(), "pk_1", CAPTURED, "APPROVED", "CARD", null)));
  }

  @Test
  void partialRefundWithinCapCallsGatewayOnce() {
    when(repository.insertRefundIfAbsent(REFUND, PAYMENT, 10_000L)).thenReturn(true);
    when(repository.addRefunded(PAYMENT, 10_000L)).thenReturn(true);

    api.refundPartial(ORDER, 10_000L, "RETURN", REFUND);

    verify(gateway).cancel("pk_1", "RETURN", 10_000L, REFUND);
  }

  @Test
  void refundBeyondCapturedRejectedWithoutGatewayCall() {
    when(repository.insertRefundIfAbsent(eq(REFUND), any(), anyLong())).thenReturn(true);
    when(repository.addRefunded(any(), anyLong())).thenReturn(false);

    assertThatThrownBy(() -> api.refundPartial(ORDER, 30_000L, "RETURN", REFUND))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.CONFLICT);
    verify(gateway, never()).cancel(anyString(), anyString(), anyLong(), any());
  }

  @Test
  void replayedRefundKeyIsNoOp() {
    when(repository.insertRefundIfAbsent(REFUND, PAYMENT, 10_000L)).thenReturn(false);

    api.refundPartial(ORDER, 10_000L, "RETURN", REFUND);

    verify(repository, never()).addRefunded(any(), anyLong());
    verify(gateway, never()).cancel(anyString(), anyString(), anyLong(), any());
  }

  @Test
  void fullCancelRefundsOnlyRemainingAmount() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.of(40_000L));
    when(repository.addRefunded(PAYMENT, 40_000L)).thenReturn(true);

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository).addRefunded(PAYMENT, 40_000L);
    verify(gateway).cancel("pk_1", "CANCEL", 40_000L, PAYMENT);
  }

  @Test
  void fullCancelNoOpWhenFullyRefunded() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.of(0L));

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository, never()).addRefunded(any(), anyLong());
    verify(gateway, never()).cancel(anyString(), anyString(), anyLong(), any());
  }

  @Test
  void fullCancelNoOpWhenNotApproved() {
    when(repository.lockRemainingKrw(PAYMENT)).thenReturn(Optional.empty());

    api.cancelForOrder(ORDER, "CANCEL");

    verify(repository, never()).addRefunded(any(), anyLong());
    verify(gateway, never()).cancel(anyString(), anyString(), anyLong(), any());
  }

  @Test
  void nonPositiveAmountRejected() {
    assertThatThrownBy(() -> api.refundPartial(ORDER, 0L, "RETURN", REFUND))
        .isInstanceOf(IllegalArgumentException.class);
    verify(gateway, never()).cancel(anyString(), anyString(), anyLong(), any());
  }
}
