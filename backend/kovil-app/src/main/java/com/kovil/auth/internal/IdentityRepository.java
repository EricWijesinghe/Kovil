package com.kovil.auth.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class IdentityRepository {

  record PasswordIdentity(long id, String secretHash, int failedAttempts, Instant lockedUntil) {}

  record TotpIdentity(long id, byte[] secretEnc, Long lastStep) {}

  private static final RowMapper<PasswordIdentity> PASSWORD_ROW =
      (rs, n) ->
          new PasswordIdentity(
              rs.getLong("id"),
              rs.getString("secret_hash"),
              rs.getInt("failed_attempts"),
              instantOrNull(rs.getTimestamp("locked_until")));

  private static final RowMapper<TotpIdentity> TOTP_ROW =
      (rs, n) ->
          new TotpIdentity(
              rs.getLong("id"),
              rs.getBytes("secret_enc"),
              rs.getObject("last_totp_step") == null ? null : rs.getLong("last_totp_step"));

  private final JdbcClient jdbc;

  IdentityRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<PasswordIdentity> findPassword(long userId) {
    return jdbc.sql(
            """
            SELECT id, secret_hash, failed_attempts, locked_until
            FROM identity WHERE user_id = :userId AND provider = 'PASSWORD'
            """)
        .param("userId", userId)
        .query(PASSWORD_ROW)
        .optional();
  }

  void insertPassword(long userId, String hash) {
    jdbc.sql(
            "INSERT INTO identity (user_id, provider, secret_hash) VALUES (:userId, 'PASSWORD',"
                + " :hash)")
        .param("userId", userId)
        .param("hash", hash)
        .update();
  }

  /** One consent row per kind, stamped with the terms version the user saw. */
  void insertConsents(long userId, AuthDtos.Consents consents, Instant at) {
    insertConsent(userId, "TERMS", consents.termsVersion(), at);
    insertConsent(userId, "PRIVACY", consents.termsVersion(), at);
    if (consents.marketing()) {
      insertConsent(userId, "MARKETING", consents.termsVersion(), at);
    }
  }

  private void insertConsent(long userId, String kind, String version, Instant at) {
    jdbc.sql(
            "INSERT INTO consent (user_id, kind, version, granted_at) VALUES (:userId, :kind,"
                + " :version, :at)")
        .param("userId", userId)
        .param("kind", kind)
        .param("version", version)
        .param("at", Timestamp.from(at))
        .update();
  }

  /** Sets a new password hash and clears the failure counter and any lock. */
  void replacePassword(long id, String hash) {
    jdbc.sql(
            "UPDATE identity SET secret_hash = :hash, failed_attempts = 0, locked_until = NULL"
                + " WHERE id = :id AND provider = 'PASSWORD'")
        .param("hash", hash)
        .param("id", id)
        .update();
  }

  /** True when the user signed in before with the given social provider (e.g. KAKAO). */
  boolean hasSocialLink(long userId, String provider) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM user_social_identity WHERE user_id = :userId AND provider"
                + " = :provider)")
        .param("userId", userId)
        .param("provider", provider)
        .query(Boolean.class)
        .single();
  }

  void setFailures(long id, int failedAttempts, Instant lockedUntil) {
    jdbc.sql("UPDATE identity SET failed_attempts = :n, locked_until = :until WHERE id = :id")
        .param("n", failedAttempts)
        .param("until", lockedUntil == null ? null : Timestamp.from(lockedUntil))
        .param("id", id)
        .update();
  }

  Optional<TotpIdentity> findTotp(long userId) {
    return jdbc.sql(
            """
            SELECT id, secret_enc, last_totp_step
            FROM identity WHERE user_id = :userId AND provider = 'TOTP'
            """)
        .param("userId", userId)
        .query(TOTP_ROW)
        .optional();
  }

  boolean hasTotp(long userId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM identity WHERE user_id = :userId AND provider = 'TOTP')")
        .param("userId", userId)
        .query(Boolean.class)
        .single();
  }

  /** Advances the replay guard. False if this step (or a later one) was already used. */
  boolean advanceTotpStep(long id, long step) {
    int rows =
        jdbc.sql(
                """
                UPDATE identity SET last_totp_step = :step
                WHERE id = :id AND (last_totp_step IS NULL OR last_totp_step < :step)
                """)
            .param("step", step)
            .param("id", id)
            .update();
    return rows == 1;
  }

  /** Encrypted secret waiting for its first valid code; not a factor until {@link #insertTotp}. */
  void upsertPendingTotp(long userId, byte[] secretEnc) {
    jdbc.sql(
            """
            INSERT INTO staff_totp_pending (user_id, secret_enc, created_at)
            VALUES (:userId, :secret, now())
            ON CONFLICT (user_id) DO UPDATE SET secret_enc = EXCLUDED.secret_enc, created_at = now()
            """)
        .param("userId", userId)
        .param("secret", secretEnc)
        .update();
  }

  Optional<byte[]> findPendingTotp(long userId) {
    return jdbc.sql("SELECT secret_enc FROM staff_totp_pending WHERE user_id = :userId")
        .param("userId", userId)
        .query((rs, n) -> rs.getBytes("secret_enc"))
        .optional();
  }

  /** Activates TOTP: the verified step seeds the replay guard so the same code cannot be reused. */
  void insertTotp(long userId, byte[] secretEnc, long step) {
    jdbc.sql(
            """
            INSERT INTO identity (user_id, provider, secret_enc, last_totp_step)
            VALUES (:userId, 'TOTP', :secret, :step)
            """)
        .param("userId", userId)
        .param("secret", secretEnc)
        .param("step", step)
        .update();
    jdbc.sql("DELETE FROM staff_totp_pending WHERE user_id = :userId")
        .param("userId", userId)
        .update();
  }

  /** Replaces every recovery code for the user; only SHA-256 hashes are stored. */
  void replaceRecoveryCodes(long userId, List<String> hashes) {
    jdbc.sql("DELETE FROM staff_recovery_code WHERE user_id = :userId")
        .param("userId", userId)
        .update();
    for (String hash : hashes) {
      jdbc.sql("INSERT INTO staff_recovery_code (user_id, code_hash) VALUES (:userId, :hash)")
          .param("userId", userId)
          .param("hash", hash)
          .update();
    }
  }

  /** Single use: true only for the first redemption of an unused code. */
  boolean consumeRecoveryCode(long userId, String hash) {
    int rows =
        jdbc.sql(
                """
                UPDATE staff_recovery_code SET used_at = now()
                WHERE user_id = :userId AND code_hash = :hash AND used_at IS NULL
                """)
            .param("userId", userId)
            .param("hash", hash)
            .update();
    return rows == 1;
  }

  private static Instant instantOrNull(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
