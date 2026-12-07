package com.kovil.system;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FeatureFlagRepository {

  private static final String SELECT =
      """
      SELECT f.key, f.enabled, f.rollout_pct, f.target_roles, f.target_locales, f.kill_switch,
             f.updated_at, u.public_id AS editor
        FROM feature_flag f
        LEFT JOIN users u ON u.id = f.updated_by
      """;

  private final JdbcClient jdbc;

  FeatureFlagRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<FeatureFlag> findAll() {
    return jdbc.sql(SELECT + " ORDER BY f.key").query((rs, n) -> map(rs)).list();
  }

  Optional<FeatureFlag> find(String key) {
    return jdbc.sql(SELECT + " WHERE f.key = :k")
        .param("k", key)
        .query((rs, n) -> map(rs))
        .optional();
  }

  /**
   * Create or replace. Target lists are written as Postgres array literals; callers validate them.
   */
  void upsert(FeatureFlag flag, long editorId) {
    jdbc.sql(
            """
            INSERT INTO feature_flag (key, enabled, rollout_pct, target_roles, target_locales,
                                      kill_switch, updated_by, updated_at)
            VALUES (:k, :en, :pct, CAST(:roles AS TEXT[]), CAST(:locales AS TEXT[]), :kill, :by, now())
            ON CONFLICT (key) DO UPDATE SET
                enabled = EXCLUDED.enabled, rollout_pct = EXCLUDED.rollout_pct,
                target_roles = EXCLUDED.target_roles, target_locales = EXCLUDED.target_locales,
                kill_switch = EXCLUDED.kill_switch, updated_by = EXCLUDED.updated_by,
                updated_at = now()
            """)
        .param("k", flag.key())
        .param("en", flag.enabled())
        .param("pct", flag.rolloutPct())
        .param("roles", pgArray(flag.targetRoles()))
        .param("locales", pgArray(flag.targetLocales()))
        .param("kill", flag.killSwitch())
        .param("by", editorId)
        .update();
  }

  static String pgArray(List<String> values) {
    return values.stream().map(v -> "\"" + v + "\"").collect(Collectors.joining(",", "{", "}"));
  }

  private static FeatureFlag map(ResultSet rs) throws SQLException {
    String editor = rs.getString("editor");
    return new FeatureFlag(
        rs.getString("key"),
        rs.getBoolean("enabled"),
        rs.getInt("rollout_pct"),
        textArray(rs, "target_roles"),
        textArray(rs, "target_locales"),
        rs.getBoolean("kill_switch"),
        rs.getTimestamp("updated_at").toInstant(),
        editor == null ? null : UUID.fromString(editor));
  }

  private static List<String> textArray(ResultSet rs, String column) throws SQLException {
    return Arrays.asList((String[]) rs.getArray(column).getArray());
  }
}
