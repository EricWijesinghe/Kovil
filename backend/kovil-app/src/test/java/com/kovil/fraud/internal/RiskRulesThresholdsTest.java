package com.kovil.fraud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class RiskRulesThresholdsTest {

  // Two orders in the last hour, nothing else.
  private static final RiskFacts TWO_ORDERS = new RiskFacts(1L, 400L, 2L, 0L, 0L, false, 0L);

  @Test
  void customVelocityThresholdMovesTheSignal() {
    RiskRules.Thresholds t = new RiskRules.Thresholds(5, 2, 3, 2, 5, Set.of());
    assertThat(RiskRules.score(TWO_ORDERS, t).signals()).contains("VELOCITY_ELEVATED");
  }

  @Test
  void disabledSignalContributesNothingAndIsNotReported() {
    RiskRules.Thresholds t = new RiskRules.Thresholds(5, 2, 3, 2, 5, Set.of("velocity_elevated"));
    RiskResult result = RiskRules.score(TWO_ORDERS, t);
    assertThat(result.signals()).doesNotContain("VELOCITY_ELEVATED");
    assertThat(result.score()).isZero();
  }
}
