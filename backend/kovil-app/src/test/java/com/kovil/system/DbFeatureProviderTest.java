package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.system.api.FlagSubject;
import dev.openfeature.sdk.ErrorCode;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.ProviderEvaluation;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DbFeatureProviderTest {

  private final FeatureFlagService flags = mock(FeatureFlagService.class);
  private final DbFeatureProvider provider = new DbFeatureProvider(flags);

  @Test
  void unknownFlagReturnsDefaultWithFlagNotFound() {
    when(flags.find("nope.flag")).thenReturn(Optional.empty());

    ProviderEvaluation<Boolean> result =
        provider.getBooleanEvaluation("nope.flag", false, new ImmutableContext());

    assertThat(result.getValue()).isFalse();
    assertThat(result.getErrorCode()).isEqualTo(ErrorCode.FLAG_NOT_FOUND);
  }

  @Test
  void enabledFlagEvaluatesTargetingFromContext() {
    when(flags.find("ads.sponsored_labels"))
        .thenReturn(Optional.of(flag(true, 100, List.of("ADMIN"), false)));
    EvaluationContext admin = new FlagSubject("9", Set.of("ADMIN"), "en").toContext();

    ProviderEvaluation<Boolean> result =
        provider.getBooleanEvaluation("ads.sponsored_labels", false, admin);

    assertThat(result.getValue()).isTrue();
    assertThat(result.getErrorCode()).isNull();
  }

  @Test
  void killSwitchReturnsFalseWithDisabledReason() {
    when(flags.find("kill.ads")).thenReturn(Optional.of(flag(true, 100, List.of(), true)));

    ProviderEvaluation<Boolean> result =
        provider.getBooleanEvaluation("kill.ads", true, new ImmutableContext());

    assertThat(result.getValue()).isFalse();
    assertThat(result.getReason()).isEqualTo("DISABLED");
  }

  @Test
  void nonBooleanTypesReturnDefaultWithTypeMismatch() {
    ProviderEvaluation<String> result =
        provider.getStringEvaluation("ai.claude.enabled", "x", new ImmutableContext());

    assertThat(result.getValue()).isEqualTo("x");
    assertThat(result.getErrorCode()).isEqualTo(ErrorCode.TYPE_MISMATCH);
  }

  private static FeatureFlag flag(boolean enabled, int pct, List<String> roles, boolean kill) {
    return new FeatureFlag(
        "ads.sponsored_labels", enabled, pct, roles, List.of(), kill, Instant.EPOCH, null);
  }
}
