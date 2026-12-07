package com.kovil.ai.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiProvider.TokenUsage;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** ai_usage ledger (counts only, never prompt text) and the KRW spend counters per month. */
@Repository
class AiUsageRepository {

  static final String ENV_SCOPE = "ENV";
  static final long UNCAPPED = Long.MAX_VALUE;

  private final JdbcClient jdbc;

  AiUsageRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void record(LocalDate day, AiFeature feature, TokenUsage usage, long costKrw) {
    jdbc.sql(
            "INSERT INTO ai_usage (usage_date, feature, calls, input_tokens, output_tokens, cost_krw)"
                + " VALUES (:day, :feature, 1, :in, :out, :krw)"
                + " ON CONFLICT (usage_date, feature) DO UPDATE SET"
                + " calls = ai_usage.calls + 1,"
                + " input_tokens = ai_usage.input_tokens + EXCLUDED.input_tokens,"
                + " output_tokens = ai_usage.output_tokens + EXCLUDED.output_tokens,"
                + " cost_krw = ai_usage.cost_krw + EXCLUDED.cost_krw")
        .param("day", day)
        .param("feature", feature.name())
        .param("in", usage.inputTokens())
        .param("out", usage.outputTokens())
        .param("krw", costKrw)
        .update();
  }

  /**
   * Holds {@code krw} against both the environment cap and the feature cap. Each scope is one
   * conditional UPDATE, so concurrent calls cannot overrun a cap. A hold that fits the environment
   * but not the feature is released again before returning false.
   */
  boolean tryReserve(LocalDate month, AiFeature feature, long krw, long envCap, long featureCap) {
    String scope = scopeOf(feature);
    ensureRows(month, scope);
    if (!bump(month, ENV_SCOPE, krw, envCap)) {
      return false;
    }
    if (!bump(month, scope, krw, featureCap)) {
      bump(month, ENV_SCOPE, -krw, UNCAPPED);
      return false;
    }
    return true;
  }

  /** Swaps a hold for the actual KRW cost once the call has returned or failed. */
  void settle(LocalDate month, AiFeature feature, long reservedKrw, long actualKrw) {
    long delta = actualKrw - reservedKrw;
    bump(month, ENV_SCOPE, delta, UNCAPPED);
    bump(month, scopeOf(feature), delta, UNCAPPED);
  }

  long spent(LocalDate month, String scope) {
    return Optional.ofNullable(
            jdbc.sql("SELECT spent_krw FROM ai_spend_month WHERE month_start = :m AND scope = :s")
                .param("m", month)
                .param("s", scope)
                .query(Long.class)
                .optional()
                .orElse(null))
        .orElse(0L);
  }

  static String scopeOf(AiFeature feature) {
    return feature.name().toLowerCase(Locale.ROOT);
  }

  private void ensureRows(LocalDate month, String featureScope) {
    jdbc.sql(
            "INSERT INTO ai_spend_month (month_start, scope, spent_krw)"
                + " VALUES (:m, :env, 0), (:m, :feature, 0) ON CONFLICT DO NOTHING")
        .param("m", month)
        .param("env", ENV_SCOPE)
        .param("feature", featureScope)
        .update();
  }

  /** Adds {@code delta} unless the result would exceed {@code cap}. Negative deltas always fit. */
  private boolean bump(LocalDate month, String scope, long delta, long cap) {
    return jdbc.sql(
                "UPDATE ai_spend_month SET spent_krw = spent_krw + :d"
                    + " WHERE month_start = :m AND scope = :s AND spent_krw + :d <= :cap")
            .param("m", month)
            .param("s", scope)
            .param("d", delta)
            .param("cap", cap)
            .update()
        == 1;
  }
}
