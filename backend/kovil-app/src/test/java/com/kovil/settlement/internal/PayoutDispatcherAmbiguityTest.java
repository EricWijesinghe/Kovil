package com.kovil.settlement.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.PayoutGateway;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** A thrown provider call is ambiguous: the row is flagged and never resubmitted on a guess. */
class PayoutDispatcherAmbiguityTest {

  @Test
  void thrownSubmitFlagsRowAndDoesNotRecordASubmission() {
    PayoutGateway gateway = mock(PayoutGateway.class);
    PayoutAccountService accounts = mock(PayoutAccountService.class);
    PayoutRepository payouts = mock(PayoutRepository.class);
    PayoutAccountService.Target target = mock(PayoutAccountService.Target.class);
    when(target.bankCode()).thenReturn("004");
    when(target.accountNo()).thenReturn("12345678901234");
    when(accounts.target(anyLong())).thenReturn(target);
    PayoutRow row = row();
    when(payouts.find(row.id())).thenReturn(Optional.of(row));
    when(gateway.submit(any())).thenThrow(new IllegalStateException("timeout"));
    PayoutDispatcher dispatcher =
        new PayoutDispatcher(
            gateway,
            accounts,
            payouts,
            mock(LedgerPoster.class),
            mock(PayoutAudit.class),
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    dispatcher.dispatchAll(List.of(row));

    verify(payouts).markUnknown(row.id(), "IllegalStateException");
    verify(payouts, never()).setSubmitResult(any(), any(), any(), any());
  }

  private static PayoutRow row() {
    Instant now = Instant.parse("2026-12-08T03:00:00Z");
    return new PayoutRow(
        UUID.randomUUID(), 9L, UUID.randomUUID(), 50_000L, "APPROVED", 1L, 2L, now, now);
  }
}
