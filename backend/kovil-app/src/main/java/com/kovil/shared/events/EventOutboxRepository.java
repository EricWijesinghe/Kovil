package com.kovil.shared.events;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** {@code event_outbox}. Claims use SKIP LOCKED plus a lease, so relays never double-send. */
@Repository
class EventOutboxRepository {

  private static final String CLAIM_SQL =
      """
      UPDATE event_outbox SET next_attempt_at = :leaseUntil
      WHERE id IN (
        SELECT id FROM event_outbox
        WHERE status = 'QUEUED' AND next_attempt_at <= :now
        ORDER BY next_attempt_at
        LIMIT :limit
        FOR UPDATE SKIP LOCKED)
      RETURNING id, queue_url, envelope::text AS envelope, attempts
      """;

  private final JdbcClient jdbc;

  EventOutboxRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, String consumer, String queueUrl, String eventType, String envelopeJson) {
    jdbc.sql(
            """
            INSERT INTO event_outbox (id, consumer, queue_url, event_type, envelope)
            VALUES (:id, :consumer, :queueUrl, :eventType, CAST(:envelope AS jsonb))
            """)
        .param("id", id)
        .param("consumer", consumer)
        .param("queueUrl", queueUrl)
        .param("eventType", eventType)
        .param("envelope", envelopeJson)
        .update();
  }

  List<OutboxRow> claimDue(Instant now, Instant leaseUntil, int limit) {
    return jdbc.sql(CLAIM_SQL)
        .param("now", Timestamp.from(now))
        .param("leaseUntil", Timestamp.from(leaseUntil))
        .param("limit", limit)
        .query(
            (rs, row) ->
                new OutboxRow(
                    rs.getObject("id", UUID.class),
                    rs.getString("queue_url"),
                    rs.getString("envelope"),
                    rs.getInt("attempts")))
        .list();
  }

  void markSent(UUID id, Instant at) {
    jdbc.sql("UPDATE event_outbox SET status = 'SENT', sent_at = :at WHERE id = :id")
        .param("at", Timestamp.from(at))
        .param("id", id)
        .update();
  }

  void markRetry(UUID id, int attempts, Instant at, String error) {
    jdbc.sql(
            """
            UPDATE event_outbox SET attempts = :attempts, next_attempt_at = :at, last_error = :error
            WHERE id = :id
            """)
        .param("attempts", attempts)
        .param("at", Timestamp.from(at))
        .param("error", error)
        .param("id", id)
        .update();
  }

  void markDead(UUID id, int attempts, String error) {
    jdbc.sql(
            """
            UPDATE event_outbox SET status = 'DLQ', attempts = :attempts, last_error = :error
            WHERE id = :id
            """)
        .param("attempts", attempts)
        .param("error", error)
        .param("id", id)
        .update();
  }

  record OutboxRow(UUID id, String queueUrl, String envelope, int attempts) {}
}
