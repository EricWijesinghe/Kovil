package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.TemplateKey;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Queue for {@code notify_message}. Claims use SKIP LOCKED plus a lease, so workers never
 * double-send.
 */
@Repository
class NotifyMessageRepository {

  private static final TypeReference<Map<String, String>> VARIABLES = new TypeReference<>() {};

  private static final String CLAIM_SQL =
      """
      UPDATE notify_message SET next_attempt_at = :leaseUntil
      WHERE id IN (
        SELECT id FROM notify_message
        WHERE status = 'QUEUED' AND next_attempt_at <= :now
        ORDER BY next_attempt_at
        LIMIT :limit
        FOR UPDATE SKIP LOCKED)
      RETURNING id, user_id, category, template_key, locale, variables::text AS variables, attempts
      """;

  private final JdbcClient jdbc;
  private final ObjectMapper json;

  NotifyMessageRepository(JdbcClient jdbc, ObjectMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  // shortcut: a replayed payment event hits the ORDER_RECEIPT unique index and is dropped here.
  boolean insert(QueuedMessage message) {
    return jdbc.sql(
                """
            INSERT INTO notify_message (id, user_id, category, template_key, locale, variables)
            VALUES (:id, :userId, :category, :templateKey, :locale, CAST(:variables AS jsonb))
            ON CONFLICT DO NOTHING
            """)
            .param("id", message.id())
            .param("userId", message.userId())
            .param("category", message.category().name())
            .param("templateKey", message.templateKey().name())
            .param("locale", message.locale())
            .param("variables", toJson(message.variables()))
            .update()
        == 1;
  }

  List<QueuedMessage> claimDue(Instant now, Instant leaseUntil, int limit) {
    return jdbc.sql(CLAIM_SQL)
        .param("now", Timestamp.from(now))
        .param("leaseUntil", Timestamp.from(leaseUntil))
        .param("limit", limit)
        .query((rs, row) -> toMessage(rs))
        .list();
  }

  void reschedule(UUID id, Instant at) {
    jdbc.sql("UPDATE notify_message SET next_attempt_at = :at WHERE id = :id")
        .param("at", Timestamp.from(at))
        .param("id", id)
        .update();
  }

  /** Records an attempt before the provider call. False means an earlier attempt already exists. */
  boolean claimAttempt(UUID id, NotifyChannel channel) {
    return jdbc.sql(
                "INSERT INTO notify_attempt (message_id, channel) VALUES (:id, :c)"
                    + " ON CONFLICT DO NOTHING")
            .param("id", id)
            .param("c", channel.name())
            .update()
        == 1;
  }

  /**
   * Frees the attempt after a definite provider rejection, so the next channel or retry can send.
   */
  void releaseAttempt(UUID id, NotifyChannel channel) {
    jdbc.sql("DELETE FROM notify_attempt WHERE message_id = :id AND channel = :c")
        .param("id", id)
        .param("c", channel.name())
        .update();
  }

  void markSent(UUID id, NotifyChannel channel, String providerId, Instant at) {
    jdbc.sql(
            """
            UPDATE notify_message
            SET status = 'SENT', channel = :channel, provider_message_id = :providerId, sent_at = :at
            WHERE id = :id
            """)
        .param("channel", channel.name())
        .param("providerId", providerId)
        .param("at", Timestamp.from(at))
        .param("id", id)
        .update();
  }

  void markRetry(UUID id, int attempts, Instant at, String error) {
    jdbc.sql(
            """
            UPDATE notify_message
            SET attempts = :attempts, next_attempt_at = :at, last_error = :error
            WHERE id = :id
            """)
        .param("attempts", attempts)
        .param("at", Timestamp.from(at))
        .param("error", error)
        .param("id", id)
        .update();
  }

  void markFinal(UUID id, String status, int attempts, String error) {
    jdbc.sql(
            """
            UPDATE notify_message SET status = :status, attempts = :attempts, last_error = :error
            WHERE id = :id
            """)
        .param("status", status)
        .param("attempts", attempts)
        .param("error", error)
        .param("id", id)
        .update();
  }

  private QueuedMessage toMessage(ResultSet rs) throws SQLException {
    return new QueuedMessage(
        rs.getObject("id", UUID.class),
        rs.getLong("user_id"),
        NotifyCategory.valueOf(rs.getString("category")),
        TemplateKey.valueOf(rs.getString("template_key")),
        rs.getString("locale"),
        fromJson(rs.getString("variables")),
        rs.getInt("attempts"));
  }

  private String toJson(Map<String, String> variables) {
    return json.writeValueAsString(variables);
  }

  private Map<String, String> fromJson(String text) {
    return json.readValue(text, VARIABLES);
  }
}
