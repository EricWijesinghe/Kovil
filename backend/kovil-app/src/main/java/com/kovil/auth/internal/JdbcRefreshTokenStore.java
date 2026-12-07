package com.kovil.auth.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcRefreshTokenStore implements RefreshTokenStore {

  private static final RowMapper<StoredToken> ROW =
      (rs, n) ->
          new StoredToken(
              rs.getLong("id"),
              rs.getLong("user_id"),
              rs.getObject("family", UUID.class),
              Audience.valueOf(rs.getString("audience")),
              rs.getBoolean("revoked"),
              rs.getTimestamp("used_at") != null,
              rs.getTimestamp("expires_at").toInstant());

  private final JdbcClient jdbc;

  JdbcRefreshTokenStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void insert(NewToken token, Instant createdAt) {
    jdbc.sql(
            """
            INSERT INTO refresh_tokens (user_id, family, token_hash, audience, expires_at,
                                        device_id, ip, created_at)
            VALUES (:userId, :family, :hash, :audience, :expiresAt, :deviceId, :ip, :createdAt)
            """)
        .param("userId", token.userId())
        .param("family", token.family())
        .param("hash", token.hash())
        .param("audience", token.audience().name())
        .param("expiresAt", Timestamp.from(token.expiresAt()))
        .param("deviceId", token.info().deviceId())
        .param("ip", token.info().ip())
        .param("createdAt", Timestamp.from(createdAt))
        .update();
  }

  @Override
  public Optional<StoredToken> findByHash(String hash) {
    return jdbc.sql(
            """
            SELECT id, user_id, family, audience, revoked, used_at, expires_at
            FROM refresh_tokens WHERE token_hash = :hash
            """)
        .param("hash", hash)
        .query(ROW)
        .optional();
  }

  @Override
  public boolean markUsed(long id, Instant usedAt) {
    int rows =
        jdbc.sql(
                """
                UPDATE refresh_tokens SET revoked = TRUE, used_at = :usedAt
                WHERE id = :id AND revoked = FALSE AND used_at IS NULL
                """)
            .param("id", id)
            .param("usedAt", Timestamp.from(usedAt))
            .update();
    return rows == 1;
  }

  @Override
  public void revokeFamily(UUID family) {
    jdbc.sql("UPDATE refresh_tokens SET revoked = TRUE WHERE family = :family AND revoked = FALSE")
        .param("family", family)
        .update();
  }

  @Override
  public void revokeAllForUser(long userId) {
    jdbc.sql("UPDATE refresh_tokens SET revoked = TRUE WHERE user_id = :id AND revoked = FALSE")
        .param("id", userId)
        .update();
  }
}
