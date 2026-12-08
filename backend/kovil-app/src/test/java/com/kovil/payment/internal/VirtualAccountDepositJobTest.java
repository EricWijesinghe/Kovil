package com.kovil.payment.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.PaymentEvents.VirtualAccountReminderDue;
import com.kovil.payment.internal.PaymentRepository.Intent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class VirtualAccountDepositJobTest {

  private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

  private static Intent waiting(long buyerId) {
    return new Intent(
        UUID.randomUUID(), UUID.randomUUID(), buyerId, 50_000L, "WAITING_FOR_DEPOSIT", NOW);
  }

  @Test
  void reminderCutoffIsThreeHoursBeforeFakeClockNow() {
    PaymentRepository repository = mock(PaymentRepository.class);
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(
            repository,
            mock(PaymentReconciler.class),
            mock(ApplicationEventPublisher.class),
            CLOCK);

    job.remindUnpaid();

    verify(repository)
        .findVirtualAccountsDueReminder(
            NOW.minus(Duration.ofHours(3)), VirtualAccountDepositJob.BATCH_SIZE);
  }

  @Test
  void reminderPublishesOncePerAccountAndMarksItReminded() {
    PaymentRepository repository = mock(PaymentRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Intent intent = waiting(42L);
    when(repository.findVirtualAccountsDueReminder(any(), eq(100))).thenReturn(List.of(intent));
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(repository, mock(PaymentReconciler.class), events, CLOCK);

    job.remindUnpaid();

    verify(events)
        .publishEvent(
            new VirtualAccountReminderDue(intent.orderId(), 42L, intent.amountKrw()));
    verify(repository).markVirtualAccountReminded(intent.id());
  }

  @Test
  void failedReminderIsNotMarkedSoNextSweepRetriesIt() {
    PaymentRepository repository = mock(PaymentRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Intent first = waiting(1L);
    Intent second = waiting(2L);
    when(repository.findVirtualAccountsDueReminder(any(), eq(100)))
        .thenReturn(List.of(first, second));
    doThrow(new IllegalStateException("queue down"))
        .when(events)
        .publishEvent(
            new VirtualAccountReminderDue(first.orderId(), 1L, first.amountKrw()));
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(repository, mock(PaymentReconciler.class), events, CLOCK);

    job.remindUnpaid();

    verify(repository, never()).markVirtualAccountReminded(first.id());
    verify(repository).markVirtualAccountReminded(second.id());
  }

  @Test
  void reconcileSyncsEveryWaitingAccountAndIsolatesFailures() {
    PaymentRepository repository = mock(PaymentRepository.class);
    PaymentReconciler reconciler = mock(PaymentReconciler.class);
    Intent broken = waiting(1L);
    Intent healthy = waiting(2L);
    when(repository.findWaitingVirtualAccounts(100)).thenReturn(List.of(broken, healthy));
    doThrow(new IllegalStateException("PG timeout"))
        .when(reconciler)
        .syncWaitingDeposit(broken.orderId());
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(
            repository, reconciler, mock(ApplicationEventPublisher.class), CLOCK);

    job.reconcileDeposits();

    verify(reconciler).syncWaitingDeposit(healthy.orderId());
  }
}
