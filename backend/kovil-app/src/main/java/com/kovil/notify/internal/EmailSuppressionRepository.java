package com.kovil.notify.internal;

import com.kovil.shared.crypto.BlindIndex;
import java.util.Locale;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Addresses that must not receive email. Stored as blind index only; never the plain address. */
@Repository
class EmailSuppressionRepository {

  private static final String DOMAIN = "email-suppression";

  private final JdbcClient jdbc;
  private final BlindIndex blindIndex;

  EmailSuppressionRepository(JdbcClient jdbc, BlindIndex blindIndex) {
    this.jdbc = jdbc;
    this.blindIndex = blindIndex;
  }

  boolean isSuppressed(String address) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM email_suppression WHERE email_hash = :hash)")
        .param("hash", hash(address))
        .query(Boolean.class)
        .single();
  }

  /** Idempotent: SNS delivers at least once, so a repeat event is a no-op. */
  void suppress(String address, String reason) {
    jdbc.sql(
            """
            INSERT INTO email_suppression (email_hash, reason) VALUES (:hash, :reason)
            ON CONFLICT (email_hash) DO NOTHING
            """)
        .param("hash", hash(address))
        .param("reason", reason)
        .update();
  }

  private String hash(String address) {
    return blindIndex.of(DOMAIN, address.trim().toLowerCase(Locale.ROOT));
  }
}
