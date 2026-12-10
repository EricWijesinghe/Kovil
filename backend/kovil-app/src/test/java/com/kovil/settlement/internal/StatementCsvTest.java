package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.settlement.api.SettlementDtos.SettlementLineView;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatementCsvTest {

  private static final UUID ORDER = UUID.fromString("00000000-0000-0000-0000-000000000001");
  private static final UUID SELLER_ORDER = UUID.fromString("00000000-0000-0000-0000-000000000002");

  @Test
  void rendersHeaderAndOneRowPerLineWithRateSnapshotAndRemainingPayable() {
    SettlementLineView line =
        new SettlementLineView(
            SELLER_ORDER,
            ORDER,
            Instant.parse("2026-12-01T00:00:00Z"),
            "RELEASED",
            10_000L,
            400L,
            150L,
            9_450L,
            1_000L,
            400,
            150,
            0L,
            null,
            null,
            "DOMESTIC_CARD");
    SettlementStatementView view =
        new SettlementStatementView(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 8),
            8_450L,
            8_450L,
            10_000L,
            400L,
            150L,
            List.of(line));

    String csv = StatementCsv.render(view);

    assertThat(csv.lines().toList())
        .containsExactly(
            StatementCsv.HEADER,
            ORDER
                + ","
                + SELLER_ORDER
                + ",2026-12-01T00:00:00Z,RELEASED,10000,400,400,150,150,9450,1000,8450");
  }

  @Test
  void emptyPeriodRendersHeaderOnly() {
    SettlementStatementView view =
        new SettlementStatementView(
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8), 0L, 0L, 0L, 0L, 0L, List.of());

    assertThat(StatementCsv.render(view)).isEqualTo(StatementCsv.HEADER + "\n");
  }
}
