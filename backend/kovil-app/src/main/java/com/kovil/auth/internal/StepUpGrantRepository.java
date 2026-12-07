package com.kovil.auth.internal;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class StepUpGrantRepository {

  private final JdbcClient jdbc;

  StepUpGrantRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(byte[] tokenHash, long userId, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO step_up_grant (token_hash, user_id, expires_at)
            VALUES (:hash, :userId, :expiresAt)
            """)
        .param("hash", tokenHash)
        .param("userId", userId)
        .param("expiresAt", Timestamp.from(expiresAt))
        .update();
  }

  boolean isValid(byte[] tokenHash, long userId, Instant now) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM step_up_grant
                           WHERE token_hash = :hash AND user_id = :userId AND expires_at > :now)
            """)
        .param("hash", tokenHash)
        .param("userId", userId)
        .param("now", Timestamp.from(now))
        .query(Boolean.class)
        .single();
  }
}
