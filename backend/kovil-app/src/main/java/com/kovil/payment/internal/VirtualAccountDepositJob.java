package com.kovil.payment.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Unpaid virtual accounts: a 3-hour reminder notice, and a 10-minute sweep that re-reads the PG so
 * a deposit whose webhook was lost still moves the order on. Amount and holder checks run in the
 * shared transition path, so a wrong amount is recorded and never auto-accepted here.
 */
@Component
class VirtualAccountDepositJob {

  private static final Logger LOG = LoggerFactory.getLogger(VirtualAccountDepositJob.class);

  static final Duration REMINDER_AFTER = Duration.ofHours(3);
  static final int BATCH_SIZE = 100;
  static final long REMINDER_INTERVAL_MS = 300_000L;
  static final long RECONCILE_INTERVAL_MS = 600_000L;

  private final PaymentRepository repository;
  private final PaymentReconciler reconciler;
  private final NotifyApi notify;
  private final Clock clock;

  VirtualAccountDepositJob(
      PaymentRepository repository,
      PaymentReconciler reconciler,
      NotifyApi notify,
      Clock clock) {
    this.repository = repository;
    this.reconciler = reconciler;
    this.notify = notify;
    this.clock = clock;
  }

  @HeartbeatJob("payment-va-reminder")
  @Scheduled(fixedDelay = REMINDER_INTERVAL_MS)
  void remindUnpaid() {
    List<Intent> due =
        repository.findVirtualAccountsDueReminder(clock.instant().minus(REMINDER_AFTER), BATCH_SIZE);
    due.forEach(this::remindIsolated);
  }

  @HeartbeatJob("payment-va-reconcile")
  @Scheduled(fixedDelay = RECONCILE_INTERVAL_MS)
  void reconcileDeposits() {
    repository.findWaitingVirtualAccounts(BATCH_SIZE).forEach(this::reconcileIsolated);
  }

  private void remindIsolated(Intent intent) {
    try {
      notify.enqueue(
          intent.buyerId(),
          NotifyCategory.SERVICE,
          TemplateKey.VIRTUAL_ACCOUNT_REMINDER,
          Map.of(
              "orderNo", intent.orderId().toString(),
              "amount", String.valueOf(intent.amountKrw())));
      repository.markVirtualAccountReminded(intent.id());
    } catch (RuntimeException ex) {
      LOG.error("virtual account reminder failed for intent {}", intent.id(), ex);
    }
  }

  private void reconcileIsolated(Intent intent) {
    try {
      reconciler.syncWaitingDeposit(intent.orderId());
    } catch (RuntimeException ex) {
      LOG.error("virtual account reconcile failed for intent {}", intent.id(), ex);
    }
  }
}
