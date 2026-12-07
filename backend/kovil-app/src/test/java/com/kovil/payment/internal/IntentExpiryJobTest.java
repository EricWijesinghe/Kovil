package com.kovil.payment.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
}
