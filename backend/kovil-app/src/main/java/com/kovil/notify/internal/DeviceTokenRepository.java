package com.kovil.notify.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * {@code user_device_token} and {@code push_ticket}. Every user-facing write is scoped by user id.
 */
@Repository
class DeviceTokenRepository {

  record DeviceToken(long id, String expoToken) {}

  record PendingTicket(String ticketId, long deviceTokenId) {}

  private final JdbcClient jdbc;

  DeviceTokenRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Insert or re-own: an install's token moves to whichever account logged in on it last. */
  long upsert(long userId, String platform, String expoToken, String locale) {
    return jdbc.sql(
            """
            INSERT INTO user_device_token (user_id, platform, expo_token, locale, last_seen_at)
            VALUES (:userId, :platform, :token, COALESCE(CAST(:locale AS TEXT), 'ko'), now())
            ON CONFLICT (expo_token) DO UPDATE SET
              user_id = EXCLUDED.user_id, platform = EXCLUDED.platform,
              locale = EXCLUDED.locale, last_seen_at = now(), revoked_at = NULL
            RETURNING id
            """)
        .param("userId", userId)
        .param("platform", platform)
        .param("token", expoToken)
        .param("locale", locale)
        .query(Long.class)
        .single();
  }

  /** Idempotent: a missing or foreign id is a no-op, so the caller learns nothing about others. */
  void revoke(long userId, long id) {
    jdbc.sql(
            """
            UPDATE user_device_token SET revoked_at = now()
            WHERE id = :id AND user_id = :userId AND revoked_at IS NULL
            """)
        .param("id", id)
        .param("userId", userId)
        .update();
  }

  void revokeById(long id) {
    jdbc.sql("UPDATE user_device_token SET revoked_at = now() WHERE id = :id")
        .param("id", id)
        .update();
  }

  List<DeviceToken> activeFor(long userId) {
    return jdbc.sql(
            """
            SELECT id, expo_token FROM user_device_token
            WHERE user_id = :userId AND revoked_at IS NULL
            ORDER BY last_seen_at DESC
            """)
        .param("userId", userId)
        .query((rs, row) -> new DeviceToken(rs.getLong("id"), rs.getString("expo_token")))
        .list();
  }

  void recordTicket(long deviceTokenId, String ticketId) {
    jdbc.sql(
            """
            INSERT INTO push_ticket (ticket_id, device_token_id) VALUES (:ticketId, :tokenId)
            ON CONFLICT (ticket_id) DO NOTHING
            """)
        .param("ticketId", ticketId)
        .param("tokenId", deviceTokenId)
        .update();
  }

  List<PendingTicket> pendingTickets(Instant createdBefore, int limit) {
    return jdbc.sql(
            """
            SELECT ticket_id, device_token_id FROM push_ticket
            WHERE created_at <= :before ORDER BY created_at LIMIT :limit
            """)
        .param("before", Timestamp.from(createdBefore))
        .param("limit", limit)
        .query(
            (rs, row) ->
                new PendingTicket(rs.getString("ticket_id"), rs.getLong("device_token_id")))
        .list();
  }

  void deleteTickets(List<String> ticketIds) {
    jdbc.sql("DELETE FROM push_ticket WHERE ticket_id IN (:ids)").param("ids", ticketIds).update();
  }

  void deleteTicketsOlderThan(Instant cutoff) {
    jdbc.sql("DELETE FROM push_ticket WHERE created_at < :cutoff")
        .param("cutoff", Timestamp.from(cutoff))
        .update();
  }
}
