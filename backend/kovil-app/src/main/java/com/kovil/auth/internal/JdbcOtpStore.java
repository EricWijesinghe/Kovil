package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcOtpStore implements OtpStore {

  private static final String PURPOSE = "SIGN_IN";

  private final JdbcClient jdbc;

  JdbcOtpStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void invalidateActive(String targetBidx) {
    jdbc.sql("UPDATE otp_codes SET consumed = TRUE WHERE target_bidx = :bidx AND consumed = FALSE")
        .param("bidx", targetBidx)
        .update();
  }

  @Override
  public void insert(
      OtpChannel channel,
      String targetBidx,
      String codeHash,
      String ip,
      Instant now,
      Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO otp_codes (target_kind, target_bidx, purpose, code_hash, ip, expires_at, created_at)
            VALUES (:kind, :bidx, :purpose, :hash, :ip, :expiresAt, :now)
            """)
        .param("kind", channel.name())
        .param("bidx", targetBidx)
        .param("purpose", PURPOSE)
        .param("hash", codeHash)
        .param("ip", ip)
        .param("expiresAt", Timestamp.from(expiresAt))
        .param("now", Timestamp.from(now))
        .update();
  }

  @Override
  public Optional<Attempt> claimAttempt(String targetBidx, Instant now, int maxAttempts) {
    return jdbc.sql(
            """
            UPDATE otp_codes SET attempts = attempts + 1
            WHERE id = (SELECT id FROM otp_codes
                        WHERE target_bidx = :bidx AND consumed = FALSE AND expires_at > :now
                        ORDER BY created_at DESC, id DESC LIMIT 1)
              AND attempts < :max
            RETURNING id, code_hash
            """)
        .param("bidx", targetBidx)
        .param("now", Timestamp.from(now))
        .param("max", maxAttempts)
        .query((rs, n) -> new Attempt(rs.getLong("id"), rs.getString("code_hash")))
        .optional();
  }

  @Override
  public boolean hasActive(String targetBidx, Instant now) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM otp_codes
                           WHERE target_bidx = :bidx AND consumed = FALSE AND expires_at > :now)
            """)
        .param("bidx", targetBidx)
        .param("now", Timestamp.from(now))
        .query(Boolean.class)
        .single();
  }

  @Override
  public boolean consume(long id) {
    int rows =
        jdbc.sql("UPDATE otp_codes SET consumed = TRUE WHERE id = :id AND consumed = FALSE")
            .param("id", id)
            .update();
    return rows == 1;
  }
}
