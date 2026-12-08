package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeeCalculatorTest {

  private static final FeePolicy DEFAULT_POLICY = new FeePolicy(UUID.randomUUID(), 400, 150);

  @Test
  void splitsGrossIntoCommissionPgFeeAndPayable() {
    FeeSplit split = FeeCalculator.split(10_000L, DEFAULT_POLICY);

    assertThat(split).isEqualTo(new FeeSplit(10_000L, 400L, 150L, 9_450L));
    assertThat(split.feeKrw()).isEqualTo(550L);
  }

  @Test
  void roundsDownInKrw() {
    FeeSplit split = FeeCalculator.split(99L, DEFAULT_POLICY);

    assertThat(split).isEqualTo(new FeeSplit(99L, 3L, 1L, 95L));
  }

  @Test
  void roundingNeverOverchargesSellerAndPostsBalancedLedgerJournal() {
    long[] grossValues = {1L, 7L, 33L, 99L, 9_999L, 123_457L, 2_000_003L};
    for (long gross : grossValues) {
      FeeSplit split = FeeCalculator.split(gross, DEFAULT_POLICY);

      // Each fee component is floored in KRW; the seller absorbs the remainder.
      assertThat(split.commissionKrw()).isEqualTo(gross * 400L / 10_000L);
      assertThat(split.pgFeeKrw()).isEqualTo(gross * 150L / 10_000L);
      assertThat(split.payableKrw() + split.feeKrw()).isEqualTo(gross);

      List<JournalLine> journal =
          LedgerJournals.orderReleased(1L, split.grossKrw(), split.payableKrw(), split.feeKrw());
      assertThat(journal.stream().mapToLong(JournalLine::amountKrw).sum()).isZero();
    }
  }

  @Test
  void zeroGrossYieldsZeroSplit() {
    assertThat(FeeCalculator.split(0L, DEFAULT_POLICY)).isEqualTo(new FeeSplit(0L, 0L, 0L, 0L));
  }

  @Test
  void negativeGrossIsRejected() {
    assertThatThrownBy(() -> FeeCalculator.split(-1L, DEFAULT_POLICY))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
