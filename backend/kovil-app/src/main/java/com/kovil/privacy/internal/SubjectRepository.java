package com.kovil.privacy.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Data-subject writes on the users row. Soft delete and PII clearing only; never a hard delete. */
@Repository
class SubjectRepository {

  record Subject(
      long id, byte[] emailEnc, byte[] phoneEnc, String countryCode, Instant createdAt) {}

  private final JdbcClient jdbc;

  SubjectRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Subject> find(long userId) {
    return jdbc.sql(
            "SELECT id, email_enc, phone_enc, country_code, created_at FROM users WHERE id = :id")
        .param("id", userId)
        .query(
            (rs, n) ->
                new Subject(
                    rs.getLong("id"),
                    rs.getBytes("email_enc"),
                    rs.getBytes("phone_enc"),
                    rs.getString("country_code"),
                    rs.getTimestamp("created_at").toInstant()))
        .optional();
  }

  /** Returns 0 when the account was already deleted, so the caller can answer 409. */
  int markDeleted(long userId, Instant now, Instant purgeAfter, String reason) {
    return jdbc.sql(
            """
            UPDATE users
               SET status = 'DELETED', deleted_at = :now, pii_purge_after = :purgeAfter,
                   withdrawal_reason = :reason, updated_at = :now
             WHERE id = :id AND deleted_at IS NULL
            """)
        .param("id", userId)
        .param("now", Timestamp.from(now))
        .param("purgeAfter", Timestamp.from(purgeAfter))
        .param("reason", reason)
        .update();
  }

  /** Clears PII on up to {@code batch} accounts whose retention window has passed. */
  int anonymizeDue(Instant now, int batch) {
    return jdbc.sql(
            """
            UPDATE users
               SET display_name = NULL, email_enc = NULL, email_bidx = NULL,
                   phone = NULL, phone_enc = NULL, phone_bidx = NULL,
                   anonymized_at = :now, updated_at = :now
             WHERE id IN (
                   SELECT id FROM users
                    WHERE deleted_at IS NOT NULL AND anonymized_at IS NULL
                      AND pii_purge_after <= :now
                    ORDER BY pii_purge_after
                    LIMIT :batch)
            """)
        .param("now", Timestamp.from(now))
        .param("batch", batch)
        .update();
  }
}
