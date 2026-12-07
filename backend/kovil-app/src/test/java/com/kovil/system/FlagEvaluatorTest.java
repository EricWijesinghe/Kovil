package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.system.api.FlagSubject;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FlagEvaluatorTest {

  private static final String KEY = "ai.claude.enabled";

  @Test
  void killSwitchForcesOffEvenWhenEnabledAtFullRollout() {
    FeatureFlag flag = flag(true, 100, List.of(), List.of(), true);

    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of("CUSTOMER"), "ko-KR"))).isFalse();
  }

  @Test
  void disabledFlagIsOff() {
    FeatureFlag flag = flag(false, 100, List.of(), List.of(), false);

    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of(), "en"))).isFalse();
  }

  @Test
  void roleTargetingMatchesAnyCallerRole() {
    FeatureFlag flag = flag(true, 100, List.of("ADMIN"), List.of(), false);

    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of("CUSTOMER"), "en"))).isFalse();
    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of("SELLER", "ADMIN"), "en")))
        .isTrue();
  }

  @Test
  void localeTargetingIsExact() {
    FeatureFlag flag = flag(true, 100, List.of(), List.of("ko-KR"), false);

    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of(), "en"))).isFalse();
    assertThat(FlagEvaluator.evaluate(flag, subject("1", Set.of(), "ko-KR"))).isTrue();
  }

  @Test
  void rolloutZeroIsOffAndHundredIsOnForEveryone() {
    assertThat(
            FlagEvaluator.evaluate(
                flag(true, 0, List.of(), List.of(), false), subject("7", Set.of(), "en")))
        .isFalse();
    assertThat(
            FlagEvaluator.evaluate(
                flag(true, 100, List.of(), List.of(), false), subject("7", Set.of(), "en")))
        .isTrue();
  }

  @Test
  void bucketIsStablePerSubjectAndInRange() {
    int first = FlagEvaluator.bucket(KEY, "42");

    assertThat(FlagEvaluator.bucket(KEY, "42")).isEqualTo(first);
    assertThat(first).isBetween(0, 99);
  }

  @Test
  void partialRolloutSplitsSubjectsRoughlyByPercentage() {
    FeatureFlag flag = flag(true, 50, List.of(), List.of(), false);
    long on = 0;
    for (int id = 0; id < 1000; id++) {
      if (FlagEvaluator.evaluate(flag, subject(String.valueOf(id), Set.of(), "en"))) {
        on++;
      }
    }

    assertThat(on).isBetween(400L, 600L);
  }

  private static FeatureFlag flag(
      boolean enabled, int pct, List<String> roles, List<String> locales, boolean kill) {
    return new FeatureFlag(KEY, enabled, pct, roles, locales, kill, Instant.EPOCH, null);
  }

  private static FlagSubject subject(String id, Set<String> roles, String locale) {
    return new FlagSubject(id, roles, locale);
  }
}
