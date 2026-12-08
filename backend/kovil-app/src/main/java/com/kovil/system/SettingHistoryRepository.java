package com.kovil.system;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;

@Repository
class SettingHistoryRepository {

  private static final String SELECT =
      "SELECT key, version, old_value::text AS old_json, new_value::text AS new_json, actor_id,"
          + " actor_role, reason, change_request_id, created_at FROM setting_history";

  private final JdbcClient jdbc;

  SettingHistoryRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Appends the next version for a key and returns it. Callers hold the system_settings row lock,
   * so the MAX+1 is race-free.
   */
  int append(
      String key,
      JsonNode oldValue,
      JsonNode newValue,
      long actorId,
      String actorRole,
      String reason,
      UUID changeRequestId) {
    return jdbc.sql(
            """
            INSERT INTO setting_history (key, version, old_value, new_value, actor_id, actor_role,
                                         reason, change_request_id)
            VALUES (:k,
                    (SELECT COALESCE(MAX(version), 0) + 1 FROM setting_history WHERE key = :k),
                    CAST(:old AS jsonb), CAST(:new AS jsonb), :by, :role, :reason, :cr)
            RETURNING version
            """)
        .param("k", key)
        .param("old", oldValue == null ? null : oldValue.toString())
        .param("new", newValue.toString())
        .param("by", actorId)
        .param("role", actorRole)
        .param("reason", reason)
        .param("cr", changeRequestId)
        .query((rs, n) -> rs.getInt("version"))
        .single();
  }

  Optional<SettingHistory> find(String key, int version) {
    return jdbc.sql(SELECT + " WHERE key = :k AND version = :v")
        .param("k", key)
        .param("v", version)
        .query((rs, n) -> map(rs))
        .optional();
  }

  /** Newest first. */
  List<SettingHistory> list(String key, int limit) {
    return jdbc.sql(SELECT + " WHERE key = :k ORDER BY version DESC LIMIT :l")
        .param("k", key)
        .param("l", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  Map<String, Integer> latestVersions() {
    Map<String, Integer> out = new HashMap<>();
    jdbc.sql("SELECT key, MAX(version) AS v FROM setting_history GROUP BY key")
        .query((rs, n) -> out.put(rs.getString("key"), rs.getInt("v")))
        .list();
    return out;
  }

  private static SettingHistory map(ResultSet rs) throws SQLException {
    String oldJson = rs.getString("old_json");
    Long actor = rs.getObject("actor_id") == null ? null : rs.getLong("actor_id");
    Timestamp created = rs.getTimestamp("created_at");
    return new SettingHistory(
        rs.getString("key"),
        rs.getInt("version"),
        oldJson == null ? null : SettingsRepository.parse(oldJson),
        SettingsRepository.parse(rs.getString("new_json")),
        actor,
        rs.getString("actor_role"),
        rs.getString("reason"),
        rs.getObject("change_request_id", UUID.class),
        created.toInstant());
  }
}
