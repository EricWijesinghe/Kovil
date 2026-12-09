package com.kovil.notice.internal;

import com.kovil.notice.api.NoticeDtos.NoticeView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class NoticeRepository {

  private static final String VIEW_COLUMNS =
      "public_id, audience, title, body, in_app, published_at";

  private final JdbcClient jdbc;

  NoticeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  UUID insert(long createdBy, String audience, String title, String body, boolean inApp) {
    return jdbc.sql(
            """
            INSERT INTO notice (audience, title, body, in_app, created_by)
            VALUES (:audience, :title, :body, :inApp, :by)
            RETURNING public_id
            """)
        .param("audience", audience)
        .param("title", title)
        .param("body", body)
        .param("inApp", inApp)
        .param("by", createdBy)
        .query(UUID.class)
        .single();
  }

  /** Newest first. Audience null means both audiences. */
  List<NoticeView> list(String audience, int limit) {
    return jdbc.sql(
            "SELECT "
                + VIEW_COLUMNS
                + " FROM notice"
                + " WHERE (CAST(:audience AS TEXT) IS NULL OR audience = :audience)"
                + " ORDER BY published_at DESC, id DESC LIMIT :limit")
        .param("audience", audience)
        .param("limit", limit)
        .query(NoticeRepository::view)
        .list();
  }

  /** Active accounts that should see a consumer notice: every active user. */
  List<Long> consumerRecipients() {
    return jdbc.sql("SELECT id FROM users WHERE status = 'ACTIVE' ORDER BY id")
        .query(Long.class)
        .list();
  }

  /** Active sellers, for seller notices. */
  List<Long> sellerRecipients() {
    return jdbc.sql(
            """
            SELECT ur.user_id FROM user_role ur
              JOIN users u ON u.id = ur.user_id
             WHERE ur.role = 'SELLER' AND u.status = 'ACTIVE'
             ORDER BY ur.user_id
            """)
        .query(Long.class)
        .list();
  }

  private static NoticeView view(ResultSet rs, int n) throws SQLException {
    return new NoticeView(
        rs.getObject("public_id", UUID.class),
        rs.getString("audience"),
        rs.getString("title"),
        rs.getString("body"),
        rs.getBoolean("in_app"),
        rs.getTimestamp("published_at").toInstant());
  }
}
