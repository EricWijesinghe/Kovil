package com.kovil.fraud.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.fraud.api.FraudAction;
import java.util.Map;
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

  @Test
  void weightScalesTheSignalPoints() {
    // velocity_elevated base 15 points; weight 2.0 doubles it to 30.
    var t =
        new RiskRules.Thresholds(5, 2, 3, 2, 5, Set.of(), Map.of("velocity_elevated", 2.0), 50, 80);

    assertThat(RiskRules.score(TWO_ORDERS, t).score()).isEqualTo(30);
  }

  @Test
  void zeroWeightKeepsTheSignalButAddsNoPoints() {
    var t =
        new RiskRules.Thresholds(5, 2, 3, 2, 5, Set.of(), Map.of("velocity_elevated", 0.0), 50, 80);

    RiskResult result = RiskRules.score(TWO_ORDERS, t);

    assertThat(result.signals()).contains("VELOCITY_ELEVATED");
    assertThat(result.score()).isZero();
  }

  @Test
  void reviewAndBlockScoresAreRegistryDriven() {
    var t = new RiskRules.Thresholds(5, 2, 3, 2, 5, Set.of(), Map.of(), 10, 20);

    assertThat(RiskRules.score(TWO_ORDERS, t).action()).isEqualTo(FraudAction.REVIEW);
    assertThat(RiskRules.actionFor(15, t)).isEqualTo(FraudAction.REVIEW);
    assertThat(RiskRules.actionFor(20, t)).isEqualTo(FraudAction.BLOCK);
    assertThat(RiskRules.actionFor(9, t)).isEqualTo(FraudAction.ALLOW);
  }
}
