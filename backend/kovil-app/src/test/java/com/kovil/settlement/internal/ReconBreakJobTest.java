package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import com.kovil.settlement.api.SettlementSource;
import com.kovil.settlement.api.SettlementSource.SoldLine;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReconBreakJobTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 6);
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:30:00Z"), ZoneOffset.UTC);

  @Test
  void noProviderMeansSkipAndNoRow() {
    SettlementSource source = mock(SettlementSource.class);
    ReconBreakRepository breaks = mock(ReconBreakRepository.class);
    when(source.soldOn(DAY)).thenReturn(Optional.empty());

    boolean recorded = job(source, breaks, 0).run(DAY);

    assertThat(recorded).isFalse();
    verify(breaks, never()).upsertOpen(any(), any(), anyLong(), anyLong());
  }

  @Test
  void matchingTotalsRecordNothing() {
    SettlementSource source = sold(10_000L, 5_000L);
    ReconBreakRepository breaks = mock(ReconBreakRepository.class);

    assertThat(job(source, breaks, 15_000L).run(DAY)).isFalse();
    verify(breaks, never()).upsertOpen(any(), any(), anyLong(), anyLong());
  }

  @Test
  void mismatchRecordsOpenBreakWithBothSides() {
    SettlementSource source = sold(10_000L, 4_000L);
    ReconBreakRepository breaks = mock(ReconBreakRepository.class);

    assertThat(job(source, breaks, 15_000L).run(DAY)).isTrue();
    verify(breaks).upsertOpen(eq(DAY), eq(ReconBreakJob.KIND_PG_TOTAL), eq(15_000L), eq(14_000L));
  }

  private static ReconBreakJob job(
      SettlementSource source, ReconBreakRepository breaks, long ledger) {
    ReconciliationService reconciliation = mock(ReconciliationService.class);
    when(reconciliation.report(DAY))
        .thenReturn(new ReconciliationReport(DAY, List.of(), 0, 0, ledger, 0));
    return new ReconBreakJob(source, reconciliation, breaks, CLOCK);
  }

  private static SettlementSource sold(long a, long b) {
    SettlementSource source = mock(SettlementSource.class);
    when(source.soldOn(DAY))
        .thenReturn(Optional.of(List.of(new SoldLine("pk1", a), new SoldLine("pk2", b))));
    return source;
  }
}
