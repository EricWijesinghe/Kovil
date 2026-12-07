package com.kovil.payment.internal;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Raw webhook store. Rows are committed before processing so a crash can be retried. */
@Repository
class WebhookInboxRepository {

  private static final String PROVIDER_TOSS = "TOSS";

  private final JdbcClient jdbc;

  WebhookInboxRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Stores the delivery. Returns true when it still needs processing: new, or stored earlier but
   * never marked processed. Returns false for a delivery that already finished (replay).
   */
  boolean claim(UUID id, String dedupeKey, String eventType, byte[] rawBody) {
    int inserted =
        jdbc.sql(
                """
                INSERT INTO webhook_inbox (id, provider, dedupe_key, event_type, raw_body, signature_ok)
                VALUES (:id, :p, :d, :t, :raw, TRUE)
                ON CONFLICT (provider, dedupe_key) DO NOTHING
                """)
            .param("id", id)
            .param("p", PROVIDER_TOSS)
            .param("d", dedupeKey)
            .param("t", eventType)
            .param("raw", rawBody)
            .update();
    if (inserted == 1) {
      return true;
    }
    return jdbc.sql(
            "SELECT processed_at IS NULL FROM webhook_inbox WHERE provider = :p AND dedupe_key = :d")
        .param("p", PROVIDER_TOSS)
        .param("d", dedupeKey)
        .query(Boolean.class)
        .single();
  }

  void markProcessed(String dedupeKey) {
    jdbc.sql(
            "UPDATE webhook_inbox SET processed_at = now() WHERE provider = :p AND dedupe_key = :d")
        .param("p", PROVIDER_TOSS)
        .param("d", dedupeKey)
        .update();
  }
}
