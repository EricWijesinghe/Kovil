package com.kovil.settlement.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.PayoutGateway;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

class PayoutStatusPollJobTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  private final PayoutRepository payouts = mock(PayoutRepository.class);
  private final PayoutGateway gateway = mock(PayoutGateway.class);
  private final LedgerPoster poster = mock(LedgerPoster.class);
  private final PayoutAudit audit = mock(PayoutAudit.class);
  private final TransactionTemplate tx = mock(TransactionTemplate.class);
  private final PayoutRow row = row();

  @Test
  void completedMovesRowToCompletedWithoutLedgerMove() throws Exception {
    when(payouts.claimSentForPoll(any(), any(), anyInt())).thenReturn(List.of(row));
    when(gateway.poll(row.id())).thenReturn(PayoutGateway.Status.COMPLETED);
    runTx();

    job().pollSent();

    verify(payouts).setStatus(row.id(), "COMPLETED");
    verify(poster, never()).postOnce(anyString(), any(), any());
  }

  @Test
  void failedReversesHoldOnce() throws Exception {
    when(payouts.claimSentForPoll(any(), any(), anyInt())).thenReturn(List.of(row));
    when(gateway.poll(row.id())).thenReturn(PayoutGateway.Status.FAILED);
    runTx();
    when(poster.postOnce(eq("payout_reversed"), eq(row.id()), any()))
        .thenReturn(Optional.of(UUID.randomUUID()));

    job().pollSent();

    verify(payouts).setStatus(row.id(), "FAILED");
    verify(poster).postOnce(eq("payout_reversed"), eq(row.id()), any());
  }

  @Test
  void pendingLeavesRowAlone() {
    when(payouts.claimSentForPoll(any(), any(), anyInt())).thenReturn(List.of(row));
    when(gateway.poll(row.id())).thenReturn(PayoutGateway.Status.PENDING);

    job().pollSent();

    verify(payouts, never()).setStatus(any(), anyString());
  }

  private PayoutStatusPollJob job() {
    return new PayoutStatusPollJob(payouts, gateway, poster, audit, tx, CLOCK);
  }

  @SuppressWarnings("unchecked")
  private void runTx() {
    doAnswer(
            inv -> {
              ((Consumer<Object>) inv.getArgument(0)).accept(null);
              return null;
            })
        .when(tx)
        .executeWithoutResult(any());
  }

  private static PayoutRow row() {
    Instant now = Instant.parse("2026-12-07T01:00:00Z");
    return new PayoutRow(
        UUID.randomUUID(), 9L, UUID.randomUUID(), 50_000L, "SENT", 1L, 2L, now, now);
  }
}
