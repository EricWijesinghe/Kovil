package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Randomized (seeded) check that every journal builder balances. jqwik is not in the catalog. */
class LedgerJournalsPropertyTest {

  private static final int ITERATIONS = 10_000;
  private static final long SEED = 20_260_101L;
  private static final long MAX_GROSS_KRW = 10_000_000_000L;
  private static final int MAX_REMAINDER_KRW = 50_000;
  private static final int MAX_RATE_BP = 3_000;
  private static final int MAX_PG_BP = 1_000;

  @Test
  void everyJournalBuilderSumsToZeroForRandomInputs() {
    Random random = new Random(SEED);
    for (int i = 0; i < ITERATIONS; i++) {
      long gross = random.nextLong(0L, MAX_GROSS_KRW);
      long amount = gross + random.nextLong(-MAX_REMAINDER_KRW, MAX_REMAINDER_KRW);
      long sellerId = random.nextLong(1L, 1_000_000L);
      long payoutKrw = random.nextLong(1L, MAX_GROSS_KRW);
      FeePolicy policy =
          new FeePolicy(
              UUID.randomUUID(), random.nextInt(MAX_RATE_BP + 1), random.nextInt(MAX_PG_BP + 1));
      FeeSplit split = FeeCalculator.split(gross, policy);

      assertThat(sum(LedgerJournals.paymentConfirmed(amount, gross))).isZero();
      assertThat(
              sum(
                  LedgerJournals.orderReleased(
                      sellerId, split.grossKrw(), split.payableKrw(), split.feeKrw())))
          .isZero();
      assertThat(
              sum(
                  LedgerJournals.releaseReversed(
                      sellerId, split.grossKrw(), split.payableKrw(), split.feeKrw())))
          .isZero();
      assertThat(sum(LedgerJournals.refundIssued(sellerId, gross, 0L, 0L))).isZero();
      assertThat(sum(LedgerJournals.refundIssued(sellerId, gross, gross / 3, gross / 6))).isZero();
      assertThat(sum(LedgerJournals.payoutRequested(sellerId, payoutKrw))).isZero();
      assertThat(sum(LedgerJournals.payoutReversed(sellerId, payoutKrw))).isZero();
    }
  }

  private static long sum(List<JournalLine> lines) {
    return lines.stream().mapToLong(JournalLine::amountKrw).sum();
  }
}
