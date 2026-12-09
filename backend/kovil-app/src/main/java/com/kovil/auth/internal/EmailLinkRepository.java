package com.kovil.auth.internal;

import com.kovil.auth.api.EmailLinkPurpose;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class EmailLinkRepository {

  private final JdbcClient jdbc;

  EmailLinkRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(long userId, EmailLinkPurpose purpose, String tokenHash, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO auth_email_link (user_id, purpose, token_hash, expires_at)
            VALUES (:userId, :purpose, :hash, :expiresAt)
            """)
        .param("userId", userId)
        .param("purpose", purpose.name())
        .param("hash", tokenHash)
        .param("expiresAt", Timestamp.from(expiresAt))
        .update();
  }

  /**
   * Atomically marks the link used. Empty when unknown, already used, expired or another purpose.
   */
  Optional<Long> consume(EmailLinkPurpose purpose, String tokenHash, Instant now) {
    return jdbc.sql(
            """
            UPDATE auth_email_link SET used_at = :now
            WHERE token_hash = :hash AND purpose = :purpose
              AND used_at IS NULL AND expires_at > :now
            RETURNING user_id
            """)
        .param("now", Timestamp.from(now))
        .param("hash", tokenHash)
        .param("purpose", purpose.name())
        .query(Long.class)
        .optional();
  }

  boolean verified(long userId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM auth_email_link
            WHERE user_id = :userId AND purpose = 'VERIFY_EMAIL' AND used_at IS NOT NULL)
            """)
        .param("userId", userId)
        .query(Boolean.class)
        .single();
  }
}
