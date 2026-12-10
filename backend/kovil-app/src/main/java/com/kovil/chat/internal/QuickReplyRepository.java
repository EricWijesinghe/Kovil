package com.kovil.chat.internal;

import com.kovil.chat.api.QuickReplyDtos.QuickReplyView;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class QuickReplyRepository {

  private final JdbcClient jdbc;

  QuickReplyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<QuickReplyView> list(long sellerId) {
    return jdbc.sql(
            """
            SELECT id, body, created_at FROM seller_quick_reply
            WHERE seller_id = :seller ORDER BY created_at, id
            """)
        .param("seller", sellerId)
        .query(
            (rs, row) ->
                new QuickReplyView(
                    rs.getObject("id", UUID.class),
                    rs.getString("body"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  long count(long sellerId) {
    return jdbc.sql("SELECT count(*) FROM seller_quick_reply WHERE seller_id = :seller")
        .param("seller", sellerId)
        .query(Long.class)
        .single();
  }

  void insert(UUID id, long sellerId, String body, Instant createdAt) {
    jdbc.sql(
            """
            INSERT INTO seller_quick_reply (id, seller_id, body, created_at)
            VALUES (:id, :seller, :body, :createdAt)
            """)
        .param("id", id)
        .param("seller", sellerId)
        .param("body", body)
        .param("createdAt", Timestamp.from(createdAt))
        .update();
  }

  /** Owner-scoped delete; returns 0 for another seller's id so it reads as not found. */
  int delete(long sellerId, UUID id) {
    return jdbc.sql("DELETE FROM seller_quick_reply WHERE id = :id AND seller_id = :seller")
        .param("id", id)
        .param("seller", sellerId)
        .update();
  }
}
