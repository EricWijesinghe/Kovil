package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SettlementServiceReleaseTest {

  @Test
  void failingRowDoesNotBlockRowsBehindIt() {
    SettlementRepository repository = mock(SettlementRepository.class);
    SettlementPosting posting = mock(SettlementPosting.class);
    UUID poison = UUID.randomUUID();
    UUID healthy = UUID.randomUUID();
    Instant now = Instant.parse("2026-12-08T00:00:00Z");
    when(repository.dueIds(any(), anyInt())).thenReturn(List.of(poison, healthy));
    when(posting.release(poison)).thenThrow(new IllegalStateException("unbalanced journal"));

    SettlementService service =
        new SettlementService(
            repository,
            mock(FeePolicyRepository.class),
            mock(LedgerPoster.class),
            posting,
            Clock.fixed(now, ZoneOffset.UTC));

    int swept = service.releaseDue(now);

    verify(posting).release(healthy);
    assertThat(swept).isEqualTo(2);
  }
}
