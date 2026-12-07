package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Price-protection journals balance, and reversing a credit restores the ledger exactly. */
class PriceProtectionLedgerTest {

  @Test
  void creditBooksMarketingExpenseAgainstPointsLiability() {
    List<JournalLine> lines = LedgerJournals.marketingExpense(3_000L);

    assertThat(lines)
        .containsExactly(
            new JournalLine(LedgerAccounts.MARKETING_EXPENSE, 3_000L),
            new JournalLine(LedgerAccounts.POINTS_LIABILITY, -3_000L));
  }

  @Test
  void reversalMirrorsTheCreditExactly() {
    List<JournalLine> credit = LedgerJournals.marketingExpense(3_000L);
    List<JournalLine> reversal = LedgerJournals.marketingExpenseReversed(3_000L);

    for (int i = 0; i < credit.size(); i++) {
      assertThat(reversal.get(i).account()).isEqualTo(credit.get(i).account());
      assertThat(reversal.get(i).amountKrw()).isEqualTo(-credit.get(i).amountKrw());
    }
  }
}
