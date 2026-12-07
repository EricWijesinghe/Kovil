package com.kovil.settlement.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PayoutRedispatchJobTest {

  private static final Instant NOW = Instant.parse("2026-12-07T01:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

  @Test
  void staleApprovedRowsAreDispatchedAgainWithTheSamePayoutId() {
    PayoutRepository payouts = mock(PayoutRepository.class);
    PayoutDispatcher dispatcher = mock(PayoutDispatcher.class);
    PayoutRow row = row();
    when(payouts.claimStale(
            eq(NOW),
            eq(NOW.minus(PayoutRedispatchJob.STALE_AFTER)),
            eq(NOW.plus(PayoutRedispatchJob.LEASE)),
            any(int.class)))
        .thenReturn(List.of(row));

    new PayoutRedispatchJob(payouts, dispatcher, CLOCK).redispatchStale();

    verify(dispatcher).dispatchAll(List.of(row));
  }

  @Test
  void noStaleRowsMeansNoSubmission() {
    PayoutRepository payouts = mock(PayoutRepository.class);
    PayoutDispatcher dispatcher = mock(PayoutDispatcher.class);
    when(payouts.claimStale(any(), any(), any(), any(int.class))).thenReturn(List.of());

    new PayoutRedispatchJob(payouts, dispatcher, CLOCK).redispatchStale();

    verify(dispatcher, never()).dispatchAll(any());
  }

  private static PayoutRow row() {
    return new PayoutRow(
        UUID.randomUUID(),
        9L,
        UUID.randomUUID(),
        50_000L,
        "APPROVED",
        1L,
        2L,
        NOW.minusSeconds(3600),
        NOW.minusSeconds(600));
  }
}
