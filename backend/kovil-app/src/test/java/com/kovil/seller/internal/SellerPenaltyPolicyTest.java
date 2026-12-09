package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SellerPenaltyPolicyTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void rateAtExactlyFivePercentDoesNotWarn() {
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(5, 100)).isFalse();
  }

  @Test
  void rateAboveFivePercentWarns() {
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(6, 100)).isTrue();
  }

  @Test
  void soldOutRateRoundsToOneDecimal() {
    assertThat(SellerPenaltyPolicy.soldOutRatePercent(1, 3)).isEqualTo(33.3);
    assertThat(SellerPenaltyPolicy.soldOutRatePercent(0, 10)).isEqualTo(0.0);
  }

  @Test
  void soldOutRateIsZeroWithoutOrders() {
    assertThat(SellerPenaltyPolicy.soldOutRatePercent(0, 0)).isEqualTo(0.0);
  }

  @Test
  void noOrdersOrNoCancelsNeverWarn() {
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(3, 0)).isFalse();
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(0, 10)).isFalse();
  }

  @Test
  void thirdWarningTriggersExposureBlock() {
    assertThat(SellerPenaltyPolicy.exposureBlockDue(2)).isFalse();
    assertThat(SellerPenaltyPolicy.exposureBlockDue(3)).isTrue();
  }

  @Test
  void exposureBlockLastsFourteenDays() {
    assertThat(SellerPenaltyPolicy.exposureBlockedUntil(NOW))
        .isEqualTo(Instant.parse("2026-12-22T00:00:00Z"));
  }
}
