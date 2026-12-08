package com.kovil.auth.internal;

import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class PasskeyRepository {

  record Stored(long id, long userId, byte[] attestedCredential, long signCount) {}

  private static final RowMapper<Stored> ROW =
      (rs, n) ->
          new Stored(
              rs.getLong("id"),
              rs.getLong("user_id"),
              rs.getBytes("attested_credential"),
              rs.getLong("sign_count"));

  private final JdbcClient jdbc;

  PasskeyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Throws DuplicateKeyException when the authenticator is already registered. */
  void insert(long userId, byte[] credentialId, byte[] attestedCredential, long signCount) {
    jdbc.sql(
            """
            INSERT INTO passkey_credential (user_id, credential_id, attested_credential, sign_count)
            VALUES (:userId, :credentialId, :attested, :signCount)
            """)
        .param("userId", userId)
        .param("credentialId", credentialId)
        .param("attested", attestedCredential)
        .param("signCount", signCount)
        .update();
  }

  boolean hasAnyForUser(long userId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM passkey_credential WHERE user_id = :userId)")
        .param("userId", userId)
        .query(Boolean.class)
        .single();
  }

  Optional<Stored> findByCredentialId(byte[] credentialId) {
    return jdbc.sql(
            """
            SELECT id, user_id, attested_credential, sign_count
            FROM passkey_credential WHERE credential_id = :credentialId
            """)
        .param("credentialId", credentialId)
        .query(ROW)
        .optional();
  }

  /**
   * Moves the signature counter forward and stamps last use. A counter that does not advance is
   * refused (clone detection), except the all-zero case for authenticators without a counter.
   */
  boolean advanceCounter(long id, long signCount) {
    int rows =
        jdbc.sql(
                """
                UPDATE passkey_credential SET sign_count = :n, last_used_at = now()
                WHERE id = :id AND (sign_count < :n OR (sign_count = 0 AND :n = 0))
                """)
            .param("n", signCount)
            .param("id", id)
            .update();
    return rows == 1;
  }
}
