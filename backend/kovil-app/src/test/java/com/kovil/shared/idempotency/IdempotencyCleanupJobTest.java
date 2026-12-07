package com.kovil.shared.idempotency;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

class IdempotencyCleanupJobTest {

  @Test
  void purgeDelegatesToRepositoryDeleteOfExpiredRows() {
    IdempotencyRepository repository = mock(IdempotencyRepository.class);
    new IdempotencyCleanupJob(repository).purgeExpired();
    verify(repository).deleteExpired();
  }
}
