package com.kovil.fraud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.fraud.api.FraudAction;
import org.junit.jupiter.api.Test;

class RiskRulesTest {

  private static RiskFacts clean() {
    return new RiskFacts(50_000L, 400L, 0L, 1L, 1L, false, 0L);
  }

  @Test
  void cleanOrderIsAllowedWithNoSignals() {
    RiskResult result = RiskRules.score(clean());

    assertThat(result.score()).isZero();
    assertThat(result.action()).isEqualTo(FraudAction.ALLOW);
    assertThat(result.signals()).isEmpty();
  }

  @Test
  void newAccountHighValueAndGeoMismatchReachReview() {
    RiskFacts f = new RiskFacts(350_000L, 2L, 0L, 1L, 1L, true, 0L);

    RiskResult result = RiskRules.score(f);

    assertThat(result.score()).isEqualTo(50);
    assertThat(result.action()).isEqualTo(FraudAction.REVIEW);
    assertThat(result.signals()).containsExactly("NEW_ACCOUNT_HIGH_VALUE", "GEO_MISMATCH");
  }

  @Test
  void stackedSignalsBlockAndScoreIsCapped() {
    RiskFacts f = new RiskFacts(900_000L, 0L, 9L, 5L, 9L, true, 6L);

    RiskResult result = RiskRules.score(f);

    assertThat(result.score()).isEqualTo(100);
    assertThat(result.action()).isEqualTo(FraudAction.BLOCK);
    assertThat(result.signals()).hasSize(6);
  }

  @Test
  void velocityTiersAreExclusive() {
    assertThat(RiskRules.score(new RiskFacts(1L, 400L, 5L, 0L, 0L, false, 0L)).signals())
        .containsExactly("VELOCITY_HIGH");
    assertThat(RiskRules.score(new RiskFacts(1L, 400L, 3L, 0L, 0L, false, 0L)).signals())
        .containsExactly("VELOCITY_ELEVATED");
  }

  @Test
  void thresholdsSplitAllowReviewBlock() {
    assertThat(RiskRules.actionFor(49)).isEqualTo(FraudAction.ALLOW);
    assertThat(RiskRules.actionFor(50)).isEqualTo(FraudAction.REVIEW);
    assertThat(RiskRules.actionFor(79)).isEqualTo(FraudAction.REVIEW);
    assertThat(RiskRules.actionFor(80)).isEqualTo(FraudAction.BLOCK);
  }
}
