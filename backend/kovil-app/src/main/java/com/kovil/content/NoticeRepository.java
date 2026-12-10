package com.kovil.content;

import com.kovil.content.api.NoticeDtos.NoticeView;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Admin notice rows (A-23). Korean source only; translations are produced on preview. */
@Repository
class NoticeRepository {

  private final JdbcClient jdbc;

  NoticeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(
      UUID publicId, String audience, String title, String body, boolean inboxCopy, long actorId) {
    jdbc.sql(
            """
            INSERT INTO admin_notice (public_id, audience, title, body, inbox_copy, created_by)
            VALUES (:id, :audience, :title, :body, :inbox, :actor)""")
        .param("id", publicId)
        .param("audience", audience)
        .param("title", title)
        .param("body", body)
        .param("inbox", inboxCopy)
        .param("actor", actorId)
        .update();
  }

  List<NoticeView> list(String audience, int limit) {
    return jdbc.sql(
            """
            SELECT public_id, audience, title, inbox_copy, created_at
              FROM admin_notice
             WHERE audience = :audience
             ORDER BY id DESC LIMIT :limit""")
        .param("audience", audience)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new NoticeView(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("audience"),
                    rs.getString("title"),
                    rs.getBoolean("inbox_copy"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }
}
