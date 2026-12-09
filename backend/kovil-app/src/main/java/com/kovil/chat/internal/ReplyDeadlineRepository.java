package com.kovil.chat.internal;

import com.kovil.chat.api.ChatEscalationView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ReplyDeadlineRepository {

  private final JdbcClient jdbc;

  ReplyDeadlineRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Buyer message starts the clock (kept if already running); seller message stops it and clears
   * any escalation. Other participants' rows are not touched.
   */
  void applyMessage(UUID threadId, long senderId, Instant dueAt) {
    jdbc.sql(
            """
            UPDATE chat_thread SET
              reply_due_at = CASE WHEN buyer_id = :senderId
                                  THEN COALESCE(reply_due_at, :dueAt) ELSE NULL END,
              delayed_at   = CASE WHEN seller_id = :senderId THEN NULL ELSE delayed_at END
            WHERE id = :threadId AND (buyer_id = :senderId OR seller_id = :senderId)
            """)
        .param("threadId", threadId)
        .param("senderId", senderId)
        .param("dueAt", Timestamp.from(dueAt))
        .update();
  }

  /** Marks every running clock whose due time has passed. Returns how many threads breached. */
  int markBreached(Instant now) {
    return jdbc.sql(
            """
            UPDATE chat_thread SET delayed_at = :now
            WHERE reply_due_at <= :now AND delayed_at IS NULL
            """)
        .param("now", Timestamp.from(now))
        .update();
  }

  /**
   * Buyer asked Kovil to join a rejected claim: the buyer-seller thread joins the admin queue.
   * Keeps the first mark; a thread that does not exist yet is left alone.
   */
  int markClaimHelp(long buyerId, long sellerId, Instant now) {
    return jdbc.sql(
            """
            UPDATE chat_thread SET delayed_at = :now
            WHERE buyer_id = :buyerId AND seller_id = :sellerId AND delayed_at IS NULL
            """)
        .param("now", Timestamp.from(now))
        .param("buyerId", buyerId)
        .param("sellerId", sellerId)
        .update();
  }

  List<ChatEscalationView> escalations(int limit) {
    return jdbc.sql(
            """
            SELECT c.id, c.buyer_id, c.seller_id, c.reply_due_at, c.delayed_at, c.last_message_at,
                   sp.public_id AS seller_public_id
            FROM chat_thread c
            LEFT JOIN seller_profiles sp ON sp.user_id = c.seller_id
            WHERE c.delayed_at IS NOT NULL
            ORDER BY c.delayed_at, c.id
            LIMIT :limit
            """)
        .param("limit", limit)
        .query(
            (rs, row) ->
                new ChatEscalationView(
                    rs.getObject("id", UUID.class),
                    rs.getLong("buyer_id"),
                    rs.getLong("seller_id"),
                    instantOrNull(rs, "reply_due_at"),
                    instantOrNull(rs, "delayed_at"),
                    instantOrNull(rs, "last_message_at"),
                    rs.getObject("seller_public_id", UUID.class)))
        .list();
  }

  private static Instant instantOrNull(ResultSet rs, String column) throws SQLException {
    Timestamp value = rs.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}
