package com.kovil.chat.internal;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.ThreadView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ChatRepository {

  private static final String THREADS_SQL =
      """
      SELECT t.id, t.buyer_id, t.seller_id, t.product_id, t.order_id, t.last_message_at,
             t.admin_user_id IS NOT NULL AS admin_joined,
             (SELECT count(*) FROM chat_message m
               WHERE m.thread_id = t.id AND m.sender_id <> :userId
                 AND m.seq > COALESCE(r.last_read_seq, 0)) AS unread
      FROM chat_thread t
      LEFT JOIN chat_read r ON r.thread_id = t.id AND r.user_id = :userId
      WHERE (t.buyer_id = :userId OR t.seller_id = :userId)
      """;

  private final JdbcClient jdbc;

  ChatRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Upsert on the buyer+seller pair. {@code (xmax = 0)} is true only for a fresh insert, so the
   * caller publishes ThreadOpened once. Card refs of an existing thread are left untouched.
   */
  OpenResult openThread(UUID id, long buyerId, long sellerId, Long productId, UUID orderId) {
    return jdbc.sql(
            """
            INSERT INTO chat_thread (id, buyer_id, seller_id, product_id, order_id)
            VALUES (:id, :buyerId, :sellerId, :productId, :orderId)
            ON CONFLICT (buyer_id, seller_id) DO UPDATE SET buyer_id = EXCLUDED.buyer_id
            RETURNING id, (xmax = 0) AS inserted
            """)
        .param("id", id)
        .param("buyerId", buyerId)
        .param("sellerId", sellerId)
        .param("productId", productId)
        .param("orderId", orderId)
        .query(
            (rs, row) -> new OpenResult(rs.getObject("id", UUID.class), rs.getBoolean("inserted")))
        .single();
  }

  record OpenResult(UUID threadId, boolean inserted) {}

  Optional<ChatThread> findThread(UUID threadId) {
    return jdbc.sql("SELECT id, buyer_id, seller_id FROM chat_thread WHERE id = :id")
        .param("id", threadId)
        .query(
            (rs, row) ->
                new ChatThread(
                    rs.getObject("id", UUID.class),
                    rs.getLong("buyer_id"),
                    rs.getLong("seller_id")))
        .optional();
  }

  /** Threads where the caller is buyer or seller, unread counted from the caller's read mark. */
  List<ThreadView> listThreads(long userId, int limit) {
    return jdbc.sql(
            THREADS_SQL
                + " ORDER BY t.last_message_at DESC NULLS LAST, t.created_at DESC LIMIT :limit")
        .param("userId", userId)
        .param("limit", limit)
        .query((rs, row) -> threadView(rs))
        .list();
  }

  Optional<ThreadView> findView(UUID threadId, long userId) {
    return jdbc.sql(THREADS_SQL + " AND t.id = :threadId")
        .param("userId", userId)
        .param("threadId", threadId)
        .query((rs, row) -> threadView(rs))
        .optional();
  }

  private static ThreadView threadView(ResultSet rs) throws SQLException {
    return new ThreadView(
        rs.getObject("id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("seller_id"),
        rs.getObject("product_id", Long.class),
        rs.getObject("order_id", UUID.class),
        toInstant(rs.getTimestamp("last_message_at")),
        rs.getInt("unread"),
        rs.getBoolean("admin_joined"));
  }

  /** Newest {@code limit} messages, returned oldest first. */
  List<MessageView> listMessages(UUID threadId, int limit) {
    return jdbc.sql(
            """
            SELECT newest.id, newest.thread_id, newest.sender_id, newest.body, newest.created_at,
                   (newest.sender_id = t.admin_user_id) AS from_admin
            FROM (
              SELECT id, thread_id, sender_id, body, created_at, seq FROM chat_message
              WHERE thread_id = :threadId ORDER BY seq DESC LIMIT :limit) newest
            JOIN chat_thread t ON t.id = newest.thread_id
            ORDER BY newest.seq
            """)
        .param("threadId", threadId)
        .param("limit", limit)
        .query(
            (rs, row) ->
                new MessageView(
                    rs.getObject("id", UUID.class),
                    rs.getObject("thread_id", UUID.class),
                    rs.getLong("sender_id"),
                    rs.getString("body"),
                    toInstant(rs.getTimestamp("created_at")),
                    rs.getBoolean("from_admin")))
        .list();
  }

  /** Sets the admin once. True only for the join that changed the row. */
  boolean joinAdmin(UUID threadId, long adminId) {
    return jdbc.sql(
                """
            UPDATE chat_thread SET admin_user_id = :admin, admin_joined_at = now()
            WHERE id = :threadId AND admin_user_id IS NULL
            """)
            .param("threadId", threadId)
            .param("admin", adminId)
            .update()
        == 1;
  }

  boolean isJoinedAdmin(UUID threadId, long adminId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM chat_thread WHERE id = :threadId AND admin_user_id = :admin)
            """)
        .param("threadId", threadId)
        .param("admin", adminId)
        .query(Boolean.class)
        .single();
  }

  /** Inserts the message and bumps the thread's last_message_at in the same statement set. */
  Instant insertMessage(UUID messageId, UUID threadId, long senderId, String body) {
    jdbc.sql(
            """
            INSERT INTO chat_message (id, thread_id, sender_id, body)
            VALUES (:id, :threadId, :senderId, :body)
            """)
        .param("id", messageId)
        .param("threadId", threadId)
        .param("senderId", senderId)
        .param("body", body)
        .update();
    Timestamp sentAt =
        jdbc.sql(
                """
                UPDATE chat_thread SET last_message_at = now() WHERE id = :threadId
                RETURNING last_message_at
                """)
            .param("threadId", threadId)
            .query((rs, row) -> rs.getTimestamp("last_message_at"))
            .single();
    return sentAt.toInstant();
  }

  /** Moves the caller's read mark to the newest message; never moves it backwards. */
  void markRead(UUID threadId, long userId) {
    jdbc.sql(
            """
            INSERT INTO chat_read (thread_id, user_id, last_read_seq)
            SELECT :threadId, :userId, COALESCE(MAX(seq), 0)
            FROM chat_message WHERE thread_id = :threadId
            ON CONFLICT (thread_id, user_id)
            DO UPDATE SET last_read_seq = GREATEST(chat_read.last_read_seq, EXCLUDED.last_read_seq)
            """)
        .param("threadId", threadId)
        .param("userId", userId)
        .update();
  }

  boolean isSeller(long userId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM user_role WHERE user_id = :id AND role = 'SELLER')")
        .param("id", userId)
        .query(Boolean.class)
        .single();
  }

  boolean productOwnedBy(long productId, long sellerId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM products WHERE id = :p AND seller_id = :s)")
        .param("p", productId)
        .param("s", sellerId)
        .query(Boolean.class)
        .single();
  }

  boolean orderOwnedBy(UUID orderId, long buyerId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM orders WHERE id = :o AND buyer_id = :b)")
        .param("o", orderId)
        .param("b", buyerId)
        .query(Boolean.class)
        .single();
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
