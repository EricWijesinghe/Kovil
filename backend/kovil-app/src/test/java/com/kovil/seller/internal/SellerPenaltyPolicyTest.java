package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SellerPenaltyPolicyTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void rateAtExactlyTenPercentDoesNotWarn() {
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(10, 100)).isFalse();
  }

  @Test
  void rateAboveTenPercentWarns() {
    assertThat(SellerPenaltyPolicy.soldOutRateExceeded(11, 100)).isTrue();
  }

  @Test
  void warningIsDueOnceWithinTheWindow() {
    assertThat(SellerPenaltyPolicy.warningDue(11, 100, false)).isTrue();
    assertThat(SellerPenaltyPolicy.warningDue(11, 100, true)).isFalse();
    assertThat(SellerPenaltyPolicy.warningDue(10, 100, false)).isFalse();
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

  @Test
  void commissionNoticeNeedsThirtyDaysLead() {
    assertThat(SellerPenaltyPolicy.commissionNoticeLeadMet(NOW, NOW.plus(Duration.ofDays(29))))
        .isFalse();
    assertThat(SellerPenaltyPolicy.commissionNoticeLeadMet(NOW, NOW.plus(Duration.ofDays(30))))
        .isTrue();
  }
}
