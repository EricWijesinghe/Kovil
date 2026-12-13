package com.kovil.system;

import java.sql.Types;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for integration_secret. Envelopes are opaque bytes here. */
@Repository
class IntegrationSecretRepository {

  /** One stored row. {@code envelope} is null when the secret is cleared or never set. */
  record Row(String key, byte[] envelope, String last4, Instant updatedAt, UUID updatedBy) {
    boolean set() {
      return envelope != null;
    }
  }

  private final JdbcClient jdbc;

  IntegrationSecretRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Row> find(String key) {
    return jdbc.sql(
            """
            SELECT s.setting_key, s.envelope, s.last4, s.updated_at, u.public_id
              FROM integration_secret s
              LEFT JOIN users u ON u.id = s.updated_by
             WHERE s.setting_key = :key
            """)
        .param("key", key)
        .query(
            (rs, n) ->
                new Row(
                    rs.getString("setting_key"),
                    rs.getBytes("envelope"),
                    rs.getString("last4"),
                    rs.getTimestamp("updated_at").toInstant(),
                    rs.getObject("public_id", UUID.class)))
        .optional();
  }

  /** Every stored (non-cleared) envelope, for the startup re-seal. */
  java.util.List<Row> listSet() {
    return jdbc.sql(
            """
            SELECT s.setting_key, s.envelope, s.last4, s.updated_at, u.public_id
              FROM integration_secret s
              LEFT JOIN users u ON u.id = s.updated_by
             WHERE s.envelope IS NOT NULL
            """)
        .query(
            (rs, n) ->
                new Row(
                    rs.getString("setting_key"),
                    rs.getBytes("envelope"),
                    rs.getString("last4"),
                    rs.getTimestamp("updated_at").toInstant(),
                    rs.getObject("public_id", UUID.class)))
        .list();
  }

  /**
   * Swaps an envelope for a re-sealed copy of the same value. Compare-and-swap on the old bytes, so
   * a concurrent write or another instance's re-seal wins. Value, last4 and version are unchanged.
   */
  boolean rewrap(String key, byte[] next, byte[] previous) {
    return jdbc.sql(
                """
                UPDATE integration_secret SET envelope = :next
                 WHERE setting_key = :key AND envelope = :previous
                """)
            .param("next", new SqlParameterValue(Types.BINARY, next))
            .param("previous", new SqlParameterValue(Types.BINARY, previous))
            .param("key", key)
            .update()
        == 1;
  }

  void upsert(String key, byte[] envelope, String last4, long actorId) {
    jdbc.sql(
            """
            INSERT INTO integration_secret (setting_key, envelope, last4, version, updated_at, updated_by)
            VALUES (:key, :envelope, :last4, 1, now(), :by)
            ON CONFLICT (setting_key) DO UPDATE SET
              envelope = EXCLUDED.envelope,
              last4 = EXCLUDED.last4,
              version = integration_secret.version + 1,
              updated_at = now(),
              updated_by = EXCLUDED.updated_by
            """)
        .param("key", key)
        .param("envelope", new SqlParameterValue(Types.BINARY, envelope))
        .param("last4", last4)
        .param("by", actorId)
        .update();
  }
}
