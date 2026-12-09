package com.kovil.notify.internal;

import com.kovil.notify.api.InboxDtos.Item;
import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyCategory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Persistence for {@code notify_inbox}. Every statement filters on user_id, so ownership is
 * enforced in SQL.
 */
@Repository
class InboxRepository {

  private static final String COLUMNS =
      "id, kind, category, title, body, deep_link, created_at, read_at, image_url, discount_percent";
  private static final String FIRST_PAGE_SQL =
      "SELECT "
          + COLUMNS
          + " FROM notify_inbox WHERE user_id = :userId ORDER BY id DESC LIMIT :limit";
  private static final String PAGE_SQL =
      "SELECT "
          + COLUMNS
          + " FROM notify_inbox WHERE user_id = :userId AND id < :before"
          + " ORDER BY id DESC LIMIT :limit";

  private final JdbcClient jdbc;

  InboxRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, long userId, InboxPost post) {
    jdbc.sql(
            """
            INSERT INTO notify_inbox
                (id, user_id, kind, category, title, body, deep_link, image_url, discount_percent)
            VALUES (:id, :userId, :kind, :category, :title, :body, :deepLink, :imageUrl, :discount)
            """)
        .param("id", id)
        .param("userId", userId)
        .param("kind", post.kind().name())
        .param("category", post.kind().category().name())
        .param("title", post.title())
        .param("body", post.body() == null ? "" : post.body())
        .param("deepLink", post.deepLink())
        .param("imageUrl", post.imageUrl())
        .param("discount", post.discountPercent())
        .update();
  }

  List<Item> page(long userId, UUID before, int limit) {
    if (before == null) {
      return jdbc.sql(FIRST_PAGE_SQL)
          .param("userId", userId)
          .param("limit", limit)
          .query((rs, row) -> toItem(rs))
          .list();
    }
    return jdbc.sql(PAGE_SQL)
        .param("userId", userId)
        .param("before", before)
        .param("limit", limit)
        .query((rs, row) -> toItem(rs))
        .list();
  }

  long unreadCount(long userId) {
    return jdbc.sql("SELECT count(*) FROM notify_inbox WHERE user_id = :userId AND read_at IS NULL")
        .param("userId", userId)
        .query(Long.class)
        .single();
  }

  /** Idempotent: an already-read row still matches, so 0 means "not yours or missing". */
  int markRead(long userId, UUID id) {
    return jdbc.sql(
            """
            UPDATE notify_inbox SET read_at = COALESCE(read_at, now())
            WHERE id = :id AND user_id = :userId
            """)
        .param("id", id)
        .param("userId", userId)
        .update();
  }

  int markAllRead(long userId) {
    return jdbc.sql(
            "UPDATE notify_inbox SET read_at = now() WHERE user_id = :userId AND read_at IS NULL")
        .param("userId", userId)
        .update();
  }

  private Item toItem(ResultSet rs) throws SQLException {
    Timestamp readAt = rs.getTimestamp("read_at");
    return new Item(
        rs.getObject("id", UUID.class),
        InboxKind.valueOf(rs.getString("kind")),
        NotifyCategory.valueOf(rs.getString("category")),
        rs.getString("title"),
        rs.getString("body"),
        rs.getString("deep_link"),
        rs.getTimestamp("created_at").toInstant(),
        readAt != null,
        rs.getString("image_url"),
        rs.getObject("discount_percent", Integer.class));
  }
}
