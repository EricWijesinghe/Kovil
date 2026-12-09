package com.kovil.auth.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Single-use email links. Rows hold SHA-256 digests only; raw tokens never reach the database. */
@Repository
class EmailTokenRepository {

  record Live(long id, long userId) {}

  private final JdbcClient jdbc;

  EmailTokenRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void invalidateActive(long userId, String purpose, Instant at) {
    jdbc.sql(
            """
            UPDATE auth_email_tokens SET consumed_at = :at
            WHERE user_id = :userId AND purpose = :purpose AND consumed_at IS NULL
            """)
        .param("at", Timestamp.from(at))
        .param("userId", userId)
        .param("purpose", purpose)
        .update();
  }

  void insert(long userId, String purpose, String digest, Instant expiresAt, Instant now) {
    jdbc.sql(
            """
            INSERT INTO auth_email_tokens (user_id, purpose, token_hash, expires_at, created_at)
            VALUES (:userId, :purpose, :digest, :expiresAt, :now)
            """)
        .param("userId", userId)
        .param("purpose", purpose)
        .param("digest", digest)
        .param("expiresAt", Timestamp.from(expiresAt))
        .param("now", Timestamp.from(now))
        .update();
  }

  Optional<Live> findLive(String purpose, String digest, Instant now) {
    return jdbc.sql(
            """
            SELECT id, user_id FROM auth_email_tokens
            WHERE purpose = :purpose AND token_hash = :digest
              AND consumed_at IS NULL AND expires_at > :now
            """)
        .param("purpose", purpose)
        .param("digest", digest)
        .param("now", Timestamp.from(now))
        .query((rs, row) -> new Live(rs.getLong("id"), rs.getLong("user_id")))
        .optional();
  }

  /** Returns true only for the caller that flips the row, so a link works once. */
  boolean consume(long id, Instant at) {
    return jdbc.sql(
                "UPDATE auth_email_tokens SET consumed_at = :at WHERE id = :id AND consumed_at IS NULL")
            .param("at", Timestamp.from(at))
            .param("id", id)
            .update()
        == 1;
  }

  Optional<Instant> lastIssuedAt(long userId, String purpose) {
    return jdbc.sql(
            "SELECT MAX(created_at) FROM auth_email_tokens WHERE user_id = :userId AND purpose = :purpose")
        .param("userId", userId)
        .param("purpose", purpose)
        .query(Timestamp.class)
        .optional()
        .map(Timestamp::toInstant);
  }
}
