package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.internal.PaymentRepository.Intent;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** A Toss approval that this system will not honor is cancelled in full, once per payment key. */
class PaymentTransitionsUnhonoredTest {

  private final PaymentRepository repository = mock(PaymentRepository.class);
  private final PaymentGateway gateway = mock(PaymentGateway.class);
  private final PaymentTransitions transitions =
      new PaymentTransitions(
          repository, mock(AuditWriter.class), mock(ApplicationEventPublisher.class), gateway);
  private final Intent intent =
      new Intent(UUID.randomUUID(), UUID.randomUUID(), 7L, 10_000L, "FAILED", Instant.EPOCH);

  private GatewayPayment approved(long amount) {
    return new GatewayPayment(
        "pk_late",
        intent.orderId(),
        "DONE",
        amount,
        "CARD",
        Instant.EPOCH,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  @Test
  void lateApprovalAfterIntentClosedIsCancelledInFull() {
    when(repository.markIntentConfirmed(eq(intent.id()), anyString())).thenReturn(false);
    when(repository.stateOf(intent.id())).thenReturn(Optional.of("FAILED"));

    PaymentOutcome outcome = transitions.apply(intent, approved(10_000L));

    assertThat(outcome).isEqualTo(PaymentOutcome.NEEDS_REVIEW);
    verify(gateway).cancel(eq("pk_late"), eq("LATE_APPROVAL"), eq(10_000L), any(UUID.class));
  }

  @Test
  void amountMismatchIsCancelledInFull() {
    transitions.apply(intent, approved(9_000L));

    verify(gateway).cancel(eq("pk_late"), eq("AMOUNT_MISMATCH"), eq(9_000L), any(UUID.class));
  }

  @Test
  void rejectedCancelIsLeftForStaffWithoutThrowing() {
    when(repository.markIntentConfirmed(eq(intent.id()), anyString())).thenReturn(false);
    when(repository.stateOf(intent.id())).thenReturn(Optional.of("FAILED"));
    doThrow(new PaymentRejectedException("ALREADY_CANCELED", "already canceled"))
        .when(gateway)
        .cancel(anyString(), anyString(), anyLong(), any());

    assertThat(transitions.apply(intent, approved(10_000L))).isEqualTo(PaymentOutcome.NEEDS_REVIEW);
  }
}
