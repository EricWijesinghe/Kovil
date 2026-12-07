package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentFailed;
import com.kovil.payment.api.PaymentEvents.VirtualAccountIssued;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.payment.internal.PaymentRepository.Intent;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Virtual-account state machine: issue, deposit, expiry, and every replay of each. */
class DepositStateMachineTest {

  private static final long AMOUNT = 50_000L;
  private static final Instant DUE = Instant.parse("2026-12-10T00:00:00Z");
  private static final VirtualAccount VA = new VirtualAccount("088", "110123456789", DUE);

  private final UUID intentId = UUID.randomUUID();
  private final UUID orderId = UUID.randomUUID();
  private PaymentRepository repository;
  private ApplicationEventPublisher events;
  private PaymentTransitions transitions;

  @BeforeEach
  void setUp() {
    repository = mock(PaymentRepository.class);
    events = mock(ApplicationEventPublisher.class);
    transitions =
        new PaymentTransitions(
            repository, mock(AuditWriter.class), events, mock(PaymentGateway.class));
  }

  @Test
  void issuedAccountParksConfirmingIntentAndPublishesOnce() {
    when(repository.markIntentWaitingForDeposit(intentId, "pk_1", VA)).thenReturn(true);

    var outcome = transitions.apply(intent("CONFIRMING"), pg("WAITING_FOR_DEPOSIT", AMOUNT, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.WAITING_FOR_DEPOSIT);
    verify(events, times(1)).publishEvent(new VirtualAccountIssued(orderId, DUE));
  }

  @Test
  void replayedIssueWhileWaitingChangesNothing() {
    when(repository.markIntentWaitingForDeposit(intentId, "pk_1", VA)).thenReturn(false);
    when(repository.stateOf(intentId)).thenReturn(Optional.of("WAITING_FOR_DEPOSIT"));

    var outcome =
        transitions.apply(intent("WAITING_FOR_DEPOSIT"), pg("WAITING_FOR_DEPOSIT", AMOUNT, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.WAITING_FOR_DEPOSIT);
    verify(events, never()).publishEvent(any(VirtualAccountIssued.class));
  }

  @Test
  void depositDoneConfirmsWaitingIntentAsVbankPayment() {
    when(repository.markIntentConfirmed(intentId, "pk_1")).thenReturn(true);
    when(repository.insertPayment(any())).thenReturn(true);

    var outcome = transitions.apply(intent("WAITING_FOR_DEPOSIT"), pg("DONE", AMOUNT, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.CONFIRMED);
    verify(repository).insertPayment(any());
    verify(events, times(1)).publishEvent(any(PaymentConfirmed.class));
  }

  @Test
  void replayedDepositDoneAfterConfirmChangesNothing() {
    when(repository.markIntentConfirmed(intentId, "pk_1")).thenReturn(false);
    when(repository.stateOf(intentId)).thenReturn(Optional.of("CONFIRMED"));

    var outcome = transitions.apply(intent("CONFIRMED"), pg("DONE", AMOUNT, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.CONFIRMED);
    verify(repository, never()).insertPayment(any());
    verify(events, never()).publishEvent(any(PaymentConfirmed.class));
  }

  @Test
  void depositAfterLocalExpiryNeedsReview() {
    when(repository.markIntentConfirmed(intentId, "pk_1")).thenReturn(false);
    when(repository.stateOf(intentId)).thenReturn(Optional.of("FAILED"));

    var outcome = transitions.apply(intent("FAILED"), pg("DONE", AMOUNT, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.NEEDS_REVIEW);
    verify(repository, never()).insertPayment(any());
  }

  @Test
  void depositWithWrongAmountIsRejectedBeforeAnyWrite() {
    var outcome = transitions.apply(intent("WAITING_FOR_DEPOSIT"), pg("DONE", AMOUNT - 1, VA));

    assertThat(outcome).isEqualTo(PaymentOutcome.AMOUNT_MISMATCH);
    verify(repository, never()).markIntentConfirmed(any(), any());
  }

  @Test
  void pgExpiryFailsWaitingIntentOnlyOnce() {
    when(repository.markIntentFailed(intentId, "TOSS_EXPIRED")).thenReturn(true, false);

    transitions.apply(intent("WAITING_FOR_DEPOSIT"), pg("EXPIRED", AMOUNT, VA));
    transitions.apply(intent("FAILED"), pg("EXPIRED", AMOUNT, VA));

    verify(events, times(1)).publishEvent(new PaymentFailed(orderId, "TOSS_EXPIRED"));
  }

  @Test
  void localDeadlineExpiryFailsWaitingIntentAndReleasesOrder() {
    when(repository.markIntentFailed(intentId, "VBANK_EXPIRED")).thenReturn(true, false);

    transitions.expireVirtualAccount(intent("WAITING_FOR_DEPOSIT"));
    transitions.expireVirtualAccount(intent("FAILED"));

    verify(events, times(1)).publishEvent(new PaymentFailed(orderId, "VBANK_EXPIRED"));
  }

  private Intent intent(String state) {
    return new Intent(intentId, orderId, 7L, AMOUNT, state, Instant.now().plusSeconds(900));
  }

  private GatewayPayment pg(String status, long amount, VirtualAccount va) {
    return new GatewayPayment("pk_1", orderId, status, amount, "VBANK", Instant.now(), null, va);
  }
}
