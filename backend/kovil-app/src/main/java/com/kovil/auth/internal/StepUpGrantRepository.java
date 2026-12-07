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

  /**
   * Single use: records the grant as consumed only while it is live and unconsumed. The conflict on
   * the primary key makes concurrent replays lose, so exactly one caller gets true.
   */
  boolean consume(byte[] tokenHash, long userId, Instant now) {
    return jdbc.sql(
                """
            INSERT INTO step_up_consumed (token_hash, user_id, expires_at)
            SELECT g.token_hash, g.user_id, g.expires_at FROM step_up_grant g
             WHERE g.token_hash = :hash AND g.user_id = :userId AND g.expires_at > :now
            ON CONFLICT (token_hash) DO NOTHING
            """)
            .param("hash", tokenHash)
            .param("userId", userId)
            .param("now", Timestamp.from(now))
            .update()
        == 1;
  }

  /** Drops consumed grants that have passed their expiry; replay is already blocked by expiry. */
  int purgeConsumed(Instant now) {
    return jdbc.sql("DELETE FROM step_up_consumed WHERE expires_at <= :now")
        .param("now", Timestamp.from(now))
        .update();
  }
}
