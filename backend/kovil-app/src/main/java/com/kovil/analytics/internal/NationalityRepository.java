package com.kovil.analytics.internal;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Declared-nationality sign-ups per Seoul day. Rows with no declared nationality are never counted.
 */
@Repository
class NationalityRepository {

  private static final String REBUILD_DAY =
      """
      INSERT INTO daily_signup_nationality (day, nationality_code, signups)
      SELECT :day, u.nationality_code, COUNT(*)
        FROM users u
       WHERE u.nationality_code IS NOT NULL
         AND (u.created_at AT TIME ZONE 'Asia/Seoul')::date = :day
       GROUP BY u.nationality_code
      ON CONFLICT (day, nationality_code) DO UPDATE SET signups = EXCLUDED.signups
      """;

  private static final String RANGE_TOTALS =
      """
      SELECT nationality_code, SUM(signups) AS signups
        FROM daily_signup_nationality
       WHERE day BETWEEN :from AND :to
       GROUP BY nationality_code
      """;

  private final JdbcClient jdbc;

  NationalityRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Idempotent: re-running a day overwrites its counts, so late sign-ups are picked up. */
  void rebuildDay(LocalDate day) {
    jdbc.sql(REBUILD_DAY).param("day", day).update();
  }

  Map<String, Long> totalsBetween(LocalDate from, LocalDate to) {
    Map<String, Long> totals = new HashMap<>();
    jdbc.sql(RANGE_TOTALS)
        .param("from", from)
        .param("to", to)
        .query((rs, n) -> totals.put(rs.getString("nationality_code"), rs.getLong("signups")))
        .list();
    return totals;
  }
}
