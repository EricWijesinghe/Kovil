package com.kovil.chat.internal;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.ProductCard;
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
      SELECT t.id, t.buyer_id, t.seller_id, t.order_id, t.last_message_at,
             p.public_id AS product_public_id, p.title AS product_title,
             (SELECT i.url FROM product_images i WHERE i.product_id = p.id
               ORDER BY i.sort, i.id LIMIT 1) AS product_image,
             sp.shop_name AS seller_name,
             (SELECT CASE WHEN m.sender_id = :userId THEN m.body
                          ELSE COALESCE(m.translated_body, m.body) END
               FROM chat_message m WHERE m.thread_id = t.id
               ORDER BY m.seq DESC LIMIT 1) AS last_message,
             (SELECT count(*) FROM chat_message m
               WHERE m.thread_id = t.id AND m.sender_id <> :userId
                 AND m.seq > COALESCE(r.last_read_seq, 0)) AS unread
      FROM chat_thread t
      LEFT JOIN chat_read r ON r.thread_id = t.id AND r.user_id = :userId
      LEFT JOIN products p ON p.id = t.product_id
      LEFT JOIN seller_profiles sp ON sp.user_id = t.seller_id
      WHERE (t.buyer_id = :userId OR t.seller_id = :userId)
      """;

  private final JdbcClient jdbc;

  ChatRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Upsert on the buyer+seller pair. {@code (xmax = 0)} is true only for a fresh insert, so the
   * caller publishes ThreadOpened once. The product card follows the latest product asked about;
   * the order card of an existing thread is left untouched.
   */
  OpenResult openThread(UUID id, long buyerId, long sellerId, Long productId, UUID orderId) {
    return jdbc.sql(
            """
            INSERT INTO chat_thread (id, buyer_id, seller_id, product_id, order_id)
            VALUES (:id, :buyerId, :sellerId, :productId, :orderId)
            ON CONFLICT (buyer_id, seller_id) DO UPDATE
              SET product_id = COALESCE(EXCLUDED.product_id, chat_thread.product_id)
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
    UUID productId = rs.getObject("product_public_id", UUID.class);
    ProductCard product =
        productId == null
            ? null
            : new ProductCard(
                productId, rs.getString("product_title"), rs.getString("product_image"));
    return new ThreadView(
        rs.getObject("id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("seller_id"),
        rs.getString("seller_name"),
        product,
        rs.getObject("order_id", UUID.class),
        rs.getString("last_message"),
        toInstant(rs.getTimestamp("last_message_at")),
        rs.getInt("unread"));
  }

  /** Newest {@code limit} messages, returned oldest first. */
  List<MessageView> listMessages(UUID threadId, int limit) {
    return jdbc.sql(
            """
            SELECT id, thread_id, sender_id, body, translated_body, created_at FROM (
              SELECT id, thread_id, sender_id, body, translated_body, created_at, seq
              FROM chat_message
              WHERE thread_id = :threadId ORDER BY seq DESC LIMIT :limit) newest
            ORDER BY seq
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
                    rs.getString("translated_body"),
                    toInstant(rs.getTimestamp("created_at"))))
        .list();
  }

  /** Inserts the message and bumps the thread's last_message_at in the same statement set. */
  Instant insertMessage(
      UUID messageId, UUID threadId, long senderId, String body, String translatedBody) {
    jdbc.sql(
            """
            INSERT INTO chat_message (id, thread_id, sender_id, body, translated_body)
            VALUES (:id, :threadId, :senderId, :body, :translatedBody)
            """)
        .param("id", messageId)
        .param("threadId", threadId)
        .param("senderId", senderId)
        .param("body", body)
        .param("translatedBody", translatedBody)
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

  /** Product by public id: internal id and the seller who lists it. */
  Optional<ProductRef> productByPublicId(UUID publicId) {
    return jdbc.sql("SELECT id, seller_id FROM products WHERE public_id = :p")
        .param("p", publicId)
        .query((rs, row) -> new ProductRef(rs.getLong("id"), rs.getLong("seller_id")))
        .optional();
  }

  record ProductRef(long id, long sellerId) {}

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
