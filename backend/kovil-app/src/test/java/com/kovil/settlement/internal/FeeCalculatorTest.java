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
  void saleAmountWithShippingAtThreePercentAndDomesticCardFee() {
    // 58,000 items + 3,000 shipping = 61,000 sale amount (plan 2.9: fees on items + shipping)
    FeeSplit split =
        FeeCalculator.split(List.of(new FeeCalculator.CommissionBase(61_000L, 300)), 220);

    assertThat(split).isEqualTo(new FeeSplit(61_000L, 1_830L, 1_342L, 57_828L));
  }

  @Test
  void commissionIsFlooredPerRateBucketAndPgFeeOnTheWholeSaleAmount() {
    // 10,999 at 3 % = 329.97 -> 329; 5,001 at 5 % = 250.05 -> 250; pg 16,000 at 3.4 % = 544
    FeeSplit split =
        FeeCalculator.split(
            List.of(
                new FeeCalculator.CommissionBase(10_999L, 300),
                new FeeCalculator.CommissionBase(5_001L, 500)),
            340);

    assertThat(split).isEqualTo(new FeeSplit(16_000L, 579L, 544L, 14_877L));
  }

  @Test
  void bucketSplitRejectsEmptyOrNegativeBases() {
    assertThatThrownBy(() -> FeeCalculator.split(List.of(), 220))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> FeeCalculator.split(List.of(new FeeCalculator.CommissionBase(-1L, 300)), 220))
        .isInstanceOf(IllegalArgumentException.class);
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
