package com.kovil.translation.internal;

import com.kovil.translation.api.TranslationUsageApi;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Monthly character counter. One upsert per provider call, keyed by Seoul month. */
@Component
class TranslationUsageRecorder implements TranslationUsageApi {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final JdbcClient jdbc;
  private final Clock clock;

  TranslationUsageRecorder(JdbcClient jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  void record(int chars) {
    jdbc.sql(
            """
            INSERT INTO translation_usage (usage_month, chars_sent) VALUES (:month, :chars)
            ON CONFLICT (usage_month)
            DO UPDATE SET chars_sent = translation_usage.chars_sent + EXCLUDED.chars_sent""")
        .param("month", YearMonth.now(clock.withZone(SEOUL)).toString())
        .param("chars", (long) chars)
        .update();
  }

  @Override
  public long charsSent(YearMonth month) {
    return jdbc.sql("SELECT chars_sent FROM translation_usage WHERE usage_month = :month")
        .param("month", month.toString())
        .query(Long.class)
        .optional()
        .orElse(0L);
  }
}
