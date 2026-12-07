package com.kovil.ai.internal;

import com.kovil.ai.api.AiFeature;
import com.kovil.ai.api.AiProvider.TokenUsage;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** ai_usage ledger: one row per Seoul day and feature. Counts only, never prompt text. */
@Repository
class AiUsageRepository {

  private final JdbcClient jdbc;

  AiUsageRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void record(LocalDate day, AiFeature feature, TokenUsage usage) {
    jdbc.sql(
            "INSERT INTO ai_usage (usage_date, feature, calls, input_tokens, output_tokens)"
                + " VALUES (:day, :feature, 1, :in, :out)"
                + " ON CONFLICT (usage_date, feature) DO UPDATE SET"
                + " calls = ai_usage.calls + 1,"
                + " input_tokens = ai_usage.input_tokens + EXCLUDED.input_tokens,"
                + " output_tokens = ai_usage.output_tokens + EXCLUDED.output_tokens")
        .param("day", day)
        .param("feature", feature.name())
        .param("in", usage.inputTokens())
        .param("out", usage.outputTokens())
        .update();
  }

  /** Input plus output tokens for all features since {@code from} (inclusive). */
  long tokensSince(LocalDate from) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(input_tokens + output_tokens), 0) FROM ai_usage"
                + " WHERE usage_date >= :from")
        .param("from", from)
        .query(Long.class)
        .single();
  }
}
