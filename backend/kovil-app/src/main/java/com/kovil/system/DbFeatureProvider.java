package com.kovil.system;

import com.kovil.system.api.FlagSubject;
import dev.openfeature.sdk.ErrorCode;
import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.FeatureProvider;
import dev.openfeature.sdk.Metadata;
import dev.openfeature.sdk.ProviderEvaluation;
import dev.openfeature.sdk.Reason;
import dev.openfeature.sdk.Value;
import java.util.Optional;

/** OpenFeature provider backed by feature_flag. Booleans only; other types return the default. */
class DbFeatureProvider implements FeatureProvider {

  static final String NAME = "kovil-db";

  private final FeatureFlagService flags;

  DbFeatureProvider(FeatureFlagService flags) {
    this.flags = flags;
  }

  @Override
  public Metadata getMetadata() {
    return () -> NAME;
  }

  @Override
  public ProviderEvaluation<Boolean> getBooleanEvaluation(
      String key, Boolean defaultValue, EvaluationContext ctx) {
    Optional<FeatureFlag> found = flags.find(key);
    if (found.isEmpty()) {
      return error(defaultValue, ErrorCode.FLAG_NOT_FOUND);
    }
    FeatureFlag flag = found.get();
    boolean on = FlagEvaluator.evaluate(flag, FlagSubject.from(ctx));
    boolean off = flag.killSwitch() || !flag.enabled();
    Reason reason = off ? Reason.DISABLED : Reason.TARGETING_MATCH;
    return ProviderEvaluation.<Boolean>builder()
        .value(on)
        .variant(String.valueOf(on))
        .reason(reason.name())
        .build();
  }

  @Override
  public ProviderEvaluation<String> getStringEvaluation(
      String key, String defaultValue, EvaluationContext ctx) {
    return error(defaultValue, ErrorCode.TYPE_MISMATCH);
  }

  @Override
  public ProviderEvaluation<Integer> getIntegerEvaluation(
      String key, Integer defaultValue, EvaluationContext ctx) {
    return error(defaultValue, ErrorCode.TYPE_MISMATCH);
  }

  @Override
  public ProviderEvaluation<Double> getDoubleEvaluation(
      String key, Double defaultValue, EvaluationContext ctx) {
    return error(defaultValue, ErrorCode.TYPE_MISMATCH);
  }

  @Override
  public ProviderEvaluation<Value> getObjectEvaluation(
      String key, Value defaultValue, EvaluationContext ctx) {
    return error(defaultValue, ErrorCode.TYPE_MISMATCH);
  }

  private static <T> ProviderEvaluation<T> error(T defaultValue, ErrorCode code) {
    return ProviderEvaluation.<T>builder()
        .value(defaultValue)
        .reason(Reason.ERROR.name())
        .errorCode(code)
        .build();
  }
}
