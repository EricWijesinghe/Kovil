package com.kovil.shared.idempotency;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class IdempotencyRepository {

  static final int RETENTION_DAYS = 15;

  private final JdbcClient jdbc;

  IdempotencyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  record Row(String requestHash, String status, Integer responseStatus, String responseBody) {}

  /** Claims the key. False when a live row already exists (in progress or done). */
  boolean tryStart(long principalId, String key, String requestHash) {
    jdbc.sql(
            """
            DELETE FROM idempotency_key
             WHERE principal_id = :p AND key = :k AND expires_at < now()
            """)
        .param("p", principalId)
        .param("k", key)
        .update();
    int inserted =
        jdbc.sql(
                """
                INSERT INTO idempotency_key (principal_id, key, request_hash, status, expires_at)
                VALUES (:p, :k, :h, 'IN_PROGRESS', now() + make_interval(days => :days))
                ON CONFLICT DO NOTHING
                """)
            .param("p", principalId)
            .param("k", key)
            .param("h", requestHash)
            .param("days", RETENTION_DAYS)
            .update();
    return inserted == 1;
  }

  /** Purges rows past their 15-day retention. Returns the number of rows removed. */
  int deleteExpired() {
    return jdbc.sql("DELETE FROM idempotency_key WHERE expires_at < now()").update();
  }

  Optional<Row> find(long principalId, String key) {
    return jdbc.sql(
            """
            SELECT request_hash, status, response_status, response_body::text AS response_body
              FROM idempotency_key WHERE principal_id = :p AND key = :k
            """)
        .param("p", principalId)
        .param("k", key)
        .query(
            (rs, n) ->
                new Row(
                    rs.getString("request_hash"),
                    rs.getString("status"),
                    rs.getObject("response_status") == null ? null : rs.getInt("response_status"),
                    rs.getString("response_body")))
        .optional();
  }

  void complete(long principalId, String key, StoredResponse response) {
    jdbc.sql(
            """
            UPDATE idempotency_key
               SET status = 'DONE', response_status = :s, response_body = CAST(:b AS jsonb)
             WHERE principal_id = :p AND key = :k
            """)
        .param("s", response.status())
        .param("b", response.bodyJson())
        .param("p", principalId)
        .param("k", key)
        .update();
  }

  /** Frees an in-progress claim after the action failed, so the client may retry the key. */
  void release(long principalId, String key) {
    jdbc.sql(
            """
            DELETE FROM idempotency_key
             WHERE principal_id = :p AND key = :k AND status = 'IN_PROGRESS'
            """)
        .param("p", principalId)
        .param("k", key)
        .update();
  }
}
