package com.kovil.payment.internal;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.internal.PaymentRepository.Intent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IntentExpiryJobTest {

  @Test
  void tickExpiresOneBatchOfStaleIntents() {
    PaymentRepository repository = mock(PaymentRepository.class);
    when(repository.expireStaleIntents(IntentExpiryJob.BATCH_SIZE)).thenReturn(3);

    new IntentExpiryJob(repository, mock(PaymentTransitions.class)).expireStaleIntents();

    verify(repository).expireStaleIntents(100);
  }

  @Test
  void tickFailsEachLapsedVirtualAccountOnce() {
    PaymentRepository repository = mock(PaymentRepository.class);
    PaymentTransitions transitions = mock(PaymentTransitions.class);
    PaymentRepository.Intent lapsed =
        new PaymentRepository.Intent(
            UUID.randomUUID(),
            UUID.randomUUID(),
            7L,
            50_000L,
            "WAITING_FOR_DEPOSIT",
            Instant.now());
    when(repository.findExpiredVirtualAccounts(IntentExpiryJob.BATCH_SIZE))
        .thenReturn(List.of(lapsed));

    new IntentExpiryJob(repository, transitions).expireStaleIntents();

    verify(transitions, times(1)).expireVirtualAccount(lapsed);
  }

  @Test
  void oneFailingVirtualAccountDoesNotBlockTheRest() {
    PaymentRepository repository = mock(PaymentRepository.class);
    PaymentTransitions transitions = mock(PaymentTransitions.class);
    Intent poison =
        new Intent(
            UUID.randomUUID(), UUID.randomUUID(), 1L, 1_000L, "WAITING_FOR_DEPOSIT", Instant.EPOCH);
    Intent healthy =
        new Intent(
            UUID.randomUUID(), UUID.randomUUID(), 1L, 1_000L, "WAITING_FOR_DEPOSIT", Instant.EPOCH);
    when(repository.findExpiredVirtualAccounts(anyInt())).thenReturn(List.of(poison, healthy));
    doThrow(new IllegalStateException("db")).when(transitions).expireVirtualAccount(poison);

    new IntentExpiryJob(repository, transitions).expireStaleIntents();

    verify(transitions).expireVirtualAccount(healthy);
  }
}
