package com.kovil.system.live;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Keeps the epoch in a system_settings row (key {@code live.epoch}), so no migration is needed. The
 * row lock taken by the upsert serialises concurrent bumps.
 */
@Repository
class JdbcEpochStore implements EpochStore {

  static final String ROW_KEY = "live.epoch";

  private static final String READ =
      """
      SELECT COALESCE((value->>'version')::bigint, 0) AS v, value->>'key' AS k
        FROM system_settings WHERE key = :row
      """;

  private static final String BUMP =
      """
      INSERT INTO system_settings (key, value, critical)
      VALUES (:row, jsonb_build_object('version', 1, 'key', CAST(:changed AS text)), FALSE)
      ON CONFLICT (key) DO UPDATE SET
        value = jsonb_build_object(
          'version', COALESCE((system_settings.value->>'version')::bigint, 0) + 1,
          'key', CAST(:changed AS text)),
        updated_at = now()
      RETURNING COALESCE((value->>'version')::bigint, 0) AS v, value->>'key' AS k
      """;

  private final JdbcClient jdbc;

  JdbcEpochStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Epoch read() {
    return jdbc.sql(READ)
        .param("row", ROW_KEY)
        .query((rs, n) -> new Epoch(rs.getLong("v"), rs.getString("k")))
        .optional()
        .orElse(Epoch.ZERO);
  }

  @Override
  public Epoch bump(String key) {
    return jdbc.sql(BUMP)
        .param("row", ROW_KEY)
        .param("changed", key)
        .query((rs, n) -> new Epoch(rs.getLong("v"), rs.getString("k")))
        .single();
  }
}
