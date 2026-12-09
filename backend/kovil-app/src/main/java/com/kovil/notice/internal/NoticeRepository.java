package com.kovil.notice.internal;

import com.kovil.notice.api.NoticeAudience;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class NoticeRepository {

  private static final String SELECT =
      """
      SELECT public_id, audience, title_ko, body_ko, title_en, body_en, published_at
        FROM notice
      """;

  private final JdbcClient jdbc;

  NoticeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(
      UUID publicId,
      NoticeAudience audience,
      String titleKo,
      String bodyKo,
      String titleEn,
      String bodyEn,
      long createdBy) {
    jdbc.sql(
            """
            INSERT INTO notice (public_id, audience, title_ko, body_ko, title_en, body_en, created_by)
            VALUES (:pid, :audience, :titleKo, :bodyKo, :titleEn, :bodyEn, :createdBy)
            """)
        .param("pid", publicId)
        .param("audience", audience.name())
        .param("titleKo", titleKo)
        .param("bodyKo", bodyKo)
        .param("titleEn", titleEn)
        .param("bodyEn", bodyEn)
        .param("createdBy", createdBy)
        .update();
  }

  /** Newest first. A null audience returns every notice (admin list). */
  List<NoticeRow> list(NoticeAudience audience, int limit) {
    String filter = audience == null ? "" : "WHERE audience = :audience ";
    var spec = jdbc.sql(SELECT + filter + "ORDER BY published_at DESC, id DESC LIMIT :limit");
    if (audience != null) {
      spec = spec.param("audience", audience.name());
    }
    return spec.param("limit", limit).query((rs, n) -> row(rs)).list();
  }

  private static NoticeRow row(ResultSet rs) throws SQLException {
    return new NoticeRow(
        rs.getObject("public_id", UUID.class),
        NoticeAudience.valueOf(rs.getString("audience")),
        rs.getString("title_ko"),
        rs.getString("body_ko"),
        rs.getString("title_en"),
        rs.getString("body_en"),
        rs.getTimestamp("published_at").toInstant());
  }
}
