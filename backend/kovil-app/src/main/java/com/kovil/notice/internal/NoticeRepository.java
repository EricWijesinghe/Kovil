package com.kovil.notice.internal;

import com.kovil.notice.api.NoticeDtos.NoticeView;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class NoticeRepository {

  private final JdbcClient jdbc;

  NoticeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, long actorId, NoticeView n, Instant createdAt) {
    jdbc.sql(
            """
            INSERT INTO admin_notice (id, audience, title_ko, body_ko, title_en, body_en, created_by, created_at)
            VALUES (:id, :audience, :titleKo, :bodyKo, :titleEn, :bodyEn, :actor, :at)""")
        .param("id", id)
        .param("audience", n.audience())
        .param("titleKo", n.titleKo())
        .param("bodyKo", n.bodyKo())
        .param("titleEn", n.titleEn())
        .param("bodyEn", n.bodyEn())
        .param("actor", actorId)
        .param("at", Timestamp.from(createdAt))
        .update();
  }

  List<NoticeView> recent(int limit) {
    return jdbc.sql(
            """
            SELECT id, audience, title_ko, body_ko, title_en, body_en, created_at
              FROM admin_notice ORDER BY created_at DESC, id DESC LIMIT :limit""")
        .param("limit", limit)
        .query(
            (rs, n) ->
                new NoticeView(
                    rs.getObject("id", UUID.class),
                    rs.getString("audience"),
                    rs.getString("title_ko"),
                    rs.getString("body_ko"),
                    rs.getString("title_en"),
                    rs.getString("body_en"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }
}
