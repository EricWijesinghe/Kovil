package com.kovil.payment.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.internal.PaymentRepository.Intent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VirtualAccountDepositJobTest {

  private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

  private static Intent waiting(long buyerId) {
    return new Intent(
        UUID.randomUUID(), UUID.randomUUID(), buyerId, 50_000L, "WAITING_FOR_DEPOSIT", NOW);
  }

  @Test
  void reminderCutoffIsThreeHoursBeforeFakeClockNow() {
    PaymentRepository repository = mock(PaymentRepository.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(
            repository, mock(PaymentReconciler.class), mock(NotifyApi.class), clock);

    job.remindUnpaid();

    verify(repository)
        .findVirtualAccountsDueReminder(
            NOW.minus(Duration.ofHours(3)), VirtualAccountDepositJob.BATCH_SIZE);
  }

  @Test
  void reminderNotifiesBuyerOnceAndMarksAccountReminded() {
    PaymentRepository repository = mock(PaymentRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    Intent intent = waiting(42L);
    when(repository.findVirtualAccountsDueReminder(any(), eq(100))).thenReturn(List.of(intent));
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(
            repository,
            mock(PaymentReconciler.class),
            notify,
            Clock.fixed(NOW, ZoneOffset.UTC));

    job.remindUnpaid();

    verify(notify)
        .enqueue(
            eq(42L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.VIRTUAL_ACCOUNT_REMINDER),
            anyMap());
    verify(repository).markVirtualAccountReminded(intent.id());
  }

  @Test
  void failedReminderIsNotMarkedSoNextSweepRetriesIt() {
    PaymentRepository repository = mock(PaymentRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    Intent first = waiting(1L);
    Intent second = waiting(2L);
    when(repository.findVirtualAccountsDueReminder(any(), eq(100)))
        .thenReturn(List.of(first, second));
    doThrow(new IllegalStateException("queue down"))
        .when(notify)
        .enqueue(eq(1L), any(), any(), anyMap());
    VirtualAccountDepositJob job =
        new VirtualAccountDepositJob(
            repository,
            mock(PaymentReconciler.class),
            notify,
            Clock.fixed(NOW, ZoneOffset.UTC));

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
            repository, reconciler, mock(NotifyApi.class), Clock.fixed(NOW, ZoneOffset.UTC));

    job.reconcileDeposits();

    verify(reconciler).syncWaitingDeposit(healthy.orderId());
  }
}
