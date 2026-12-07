package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

class PointsExpiryJobIsolationTest {

  @Test
  void oneFailingUserDoesNotBlockUsersBehindIt() {
    LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    when(repo.usersWithExpiredLots(any(), anyInt())).thenReturn(List.of(1L, 2L));
    doThrow(new IllegalStateException("lock timeout")).when(ledger).expireDue(1L);

    int swept = new PointsExpiryJob(repo, ledger, Clock.systemUTC()).expireDue();

    verify(ledger).expireDue(2L);
    assertThat(swept).isEqualTo(2);
  }
}
