package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class FeeChangeRulesTest {

  private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");

  @Test
  void cutTakesEffectImmediately() {
    Instant effective = FeeChangeRules.effectiveFor(400, 300, null, NOW);

    assertThat(effective).isEqualTo(NOW);
  }

  @Test
  void increaseNeedsNoticeWindow() {
    Instant requested = NOW.plus(FeeChangeRules.INCREASE_NOTICE);

    Instant effective = FeeChangeRules.effectiveFor(300, 400, requested, NOW);

    assertThat(effective).isEqualTo(requested);
  }

  @Test
  void increaseInsideNoticeWindowIsRejected() {
    Instant tooSoon = NOW.plus(FeeChangeRules.INCREASE_NOTICE).minusSeconds(1);

    assertThatThrownBy(() -> FeeChangeRules.effectiveFor(300, 400, tooSoon, NOW))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining(FeeChangeRules.INCREASE_NOTICE_TOO_SHORT);
  }

  @Test
  void increaseWithoutDateIsRejected() {
    assertThatThrownBy(() -> FeeChangeRules.effectiveFor(300, 400, null, NOW))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void unchangedRateIsRejected() {
    assertThatThrownBy(() -> FeeChangeRules.effectiveFor(400, 400, null, NOW))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining(FeeChangeRules.NO_RATE_CHANGE);
  }
}
