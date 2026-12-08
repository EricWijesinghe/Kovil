package com.kovil.penalties.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PenaltyPolicyTest {

  private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void twoWarningsDoNotRestrict() {
    PenaltyPolicy.Outcome out =
        PenaltyPolicy.evaluate(List.of(T0, T0.plusSeconds(1)), T0.plusSeconds(2));

    assertThat(out.restricted()).isFalse();
    assertThat(out.restrictedUntil()).isNull();
    assertThat(out.warningsTowardNext()).isEqualTo(2);
  }

  @Test
  void thirdWarningRestrictsForFourteenDays() {
    Instant third = T0.plusSeconds(2);
    PenaltyPolicy.Outcome out =
        PenaltyPolicy.evaluate(List.of(T0, T0.plusSeconds(1), third), third.plusSeconds(1));

    assertThat(out.restricted()).isTrue();
    assertThat(out.restrictedUntil()).isEqualTo(third.plus(Duration.ofDays(14)));
    assertThat(out.warningsTowardNext()).isZero();
  }

  @Test
  void restrictionExpiresAfterFourteenDays() {
    Instant third = T0.plusSeconds(2);
    Instant until = third.plus(Duration.ofDays(14));
    List<Instant> warnings = List.of(T0, T0.plusSeconds(1), third);

    assertThat(PenaltyPolicy.evaluate(warnings, until.minusSeconds(1)).restricted()).isTrue();
    assertThat(PenaltyPolicy.evaluate(warnings, until).restricted()).isFalse();
  }

  @Test
  void countResetsAfterRestrictionSoFourthAndFifthDoNotStack() {
    List<Instant> warnings = List.of(T0, T0.plusSeconds(1), T0.plusSeconds(2), T0.plusSeconds(3));
    PenaltyPolicy.Outcome out = PenaltyPolicy.evaluate(warnings, T0.plusSeconds(4));

    assertThat(out.warningsTowardNext()).isEqualTo(1);
  }

  @Test
  void soldOutRateAboveFivePercentBreaches() {
    assertThat(PenaltyPolicy.soldOutRateBreached(6, 100)).isTrue();
    assertThat(PenaltyPolicy.soldOutRateBreached(5, 100)).isFalse();
    assertThat(PenaltyPolicy.soldOutRateBreached(1, 0)).isFalse();
  }
}
