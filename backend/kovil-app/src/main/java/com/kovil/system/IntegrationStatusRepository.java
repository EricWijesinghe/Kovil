package com.kovil.system;

import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Last Test-connection result per vendor (integration_status). */
@Repository
class IntegrationStatusRepository {

  record LastTest(boolean ok, String message, Instant checkedAt) {}

  private final JdbcClient jdbc;

  IntegrationStatusRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<LastTest> find(String vendor) {
    return jdbc.sql(
            "SELECT last_ok, last_message, checked_at FROM integration_status WHERE vendor = :vendor")
        .param("vendor", vendor)
        .query(
            (rs, n) ->
                new LastTest(
                    rs.getBoolean("last_ok"),
                    rs.getString("last_message"),
                    rs.getTimestamp("checked_at").toInstant()))
        .optional();
  }

  void upsert(String vendor, LastTest test, long actorId) {
    jdbc.sql(
            """
            INSERT INTO integration_status (vendor, last_ok, last_message, checked_at, checked_by)
            VALUES (:vendor, :ok, :message, :at, :by)
            ON CONFLICT (vendor) DO UPDATE SET
              last_ok = EXCLUDED.last_ok,
              last_message = EXCLUDED.last_message,
              checked_at = EXCLUDED.checked_at,
              checked_by = EXCLUDED.checked_by
            """)
        .param("vendor", vendor)
        .param("ok", test.ok())
        .param("message", test.message())
        .param("at", java.sql.Timestamp.from(test.checkedAt()))
        .param("by", actorId)
        .update();
  }
}
