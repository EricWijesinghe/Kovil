package com.kovil.payment.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class IntentExpiryJobTest {

  @Test
  void tickExpiresOneBatchOfStaleIntents() {
    PaymentRepository repository = mock(PaymentRepository.class);
    when(repository.expireStaleIntents(IntentExpiryJob.BATCH_SIZE)).thenReturn(3);

    new IntentExpiryJob(repository).expireStaleIntents();

    verify(repository).expireStaleIntents(100);
  }
}
