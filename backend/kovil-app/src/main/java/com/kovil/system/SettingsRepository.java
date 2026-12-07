package com.kovil.system;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Repository
class SettingsRepository {

  private static final String SELECT =
      """
      SELECT s.key, s.value::text AS value_json, s.critical, s.updated_at, u.public_id AS editor
        FROM system_settings s
        LEFT JOIN users u ON u.id = s.updated_by
      """;

  private final JdbcClient jdbc;

  SettingsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<Setting> findAll() {
    return jdbc.sql(SELECT + " ORDER BY s.key").query((rs, n) -> map(rs)).list();
  }

  Optional<Setting> find(String key) {
    return jdbc.sql(SELECT + " WHERE s.key = :k")
        .param("k", key)
        .query((rs, n) -> map(rs))
        .optional();
  }

  void update(String key, String valueJson, long editorId) {
    jdbc.sql(
            "UPDATE system_settings SET value = CAST(:v AS jsonb), updated_by = :by, updated_at ="
                + " now() WHERE key = :k")
        .param("v", valueJson)
        .param("by", editorId)
        .param("k", key)
        .update();
  }

  private static Setting map(ResultSet rs) throws SQLException {
    String editor = rs.getString("editor");
    return new Setting(
        rs.getString("key"),
        parse(rs.getString("value_json")),
        rs.getBoolean("critical"),
        rs.getTimestamp("updated_at").toInstant(),
        editor == null ? null : UUID.fromString(editor));
  }

  static JsonNode parse(String json) {
    return JsonMapper.shared().readTree(json);
  }
}
