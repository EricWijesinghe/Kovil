package com.kovil.content;

import com.kovil.content.api.ContentDtos.PageView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** CMS page persistence. JSON columns are written and read through Jackson. */
@Repository
class ContentRepository {

  private static final String SELECT =
      """
      SELECT p.id, p.kind, p.slug, p.status, p.title::text AS title, p.body::text AS body,
             p.seo_meta::text AS seo_meta, p.publish_at
        FROM content_page p
      """;

  private static final TypeReference<Map<String, String>> STRINGS = new TypeReference<>() {};
  private static final TypeReference<Map<String, List<Map<String, Object>>>> BODY =
      new TypeReference<>() {};

  private final JdbcClient jdbc;

  ContentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(
      UUID id,
      String kind,
      String slug,
      Map<String, String> title,
      Map<String, List<Map<String, Object>>> body,
      Map<String, String> seo,
      Instant publishAt,
      long by) {
    jdbc.sql(
            """
            INSERT INTO content_page (id, kind, slug, title, body, seo_meta, publish_at, created_by)
            VALUES (:id, :kind, :slug, CAST(:title AS jsonb), CAST(:body AS jsonb),
                    CAST(:seo AS jsonb), :publishAt, :by)
            """)
        .param("id", id)
        .param("kind", kind)
        .param("slug", slug)
        .param("title", json(title))
        .param("body", json(body))
        .param("seo", json(seo))
        .param("publishAt", publishAt == null ? null : java.sql.Timestamp.from(publishAt))
        .param("by", by)
        .update();
  }

  boolean update(
      UUID id,
      Map<String, String> title,
      Map<String, List<Map<String, Object>>> body,
      Map<String, String> seo,
      Instant publishAt) {
    return jdbc.sql(
                """
            UPDATE content_page
               SET title = CAST(:title AS jsonb), body = CAST(:body AS jsonb),
                   seo_meta = CAST(:seo AS jsonb), publish_at = :publishAt, updated_at = now()
             WHERE id = :id
            """)
            .param("id", id)
            .param("title", json(title))
            .param("body", json(body))
            .param("seo", json(seo))
            .param("publishAt", publishAt == null ? null : java.sql.Timestamp.from(publishAt))
            .update()
        == 1;
  }

  /** Publishes now unless a publish_at was set; ARCHIVED pages go back out the same way. */
  boolean setStatus(UUID id, String status) {
    return jdbc.sql(
                """
            UPDATE content_page
               SET status = :status,
                   publish_at = CASE WHEN :status = 'PUBLISHED' THEN COALESCE(publish_at, now())
                                     ELSE publish_at END,
                   updated_at = now()
             WHERE id = :id
            """)
            .param("status", status)
            .param("id", id)
            .update()
        == 1;
  }

  Optional<PageView> find(UUID id) {
    return jdbc.sql(SELECT + " WHERE p.id = :id")
        .param("id", id)
        .query((rs, n) -> map(rs))
        .optional();
  }

  /** Live means PUBLISHED and publish_at reached (null publish_at counts as already live). */
  Optional<PageView> findLive(String kind, String slug) {
    return jdbc.sql(
            SELECT
                + " WHERE p.kind = :kind AND p.slug = :slug AND p.status = 'PUBLISHED'"
                + " AND (p.publish_at IS NULL OR p.publish_at <= now())")
        .param("kind", kind)
        .param("slug", slug)
        .query((rs, n) -> map(rs))
        .optional();
  }

  List<PageView> listLive(String kind, int limit) {
    return jdbc.sql(
            SELECT
                + " WHERE p.kind = :kind AND p.status = 'PUBLISHED'"
                + " AND (p.publish_at IS NULL OR p.publish_at <= now())"
                + " ORDER BY p.publish_at DESC NULLS LAST, p.id LIMIT :limit")
        .param("kind", kind)
        .param("limit", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  List<PageView> listByStatus(String status, int limit) {
    return jdbc.sql(SELECT + " WHERE p.status = :status ORDER BY p.updated_at DESC LIMIT :limit")
        .param("status", status)
        .param("limit", limit)
        .query((rs, n) -> map(rs))
        .list();
  }

  private static PageView map(ResultSet rs) throws SQLException {
    return new PageView(
        rs.getObject("id", UUID.class),
        rs.getString("kind"),
        rs.getString("slug"),
        rs.getString("status"),
        read(rs.getString("title"), STRINGS),
        read(rs.getString("body"), BODY),
        read(rs.getString("seo_meta"), STRINGS),
        rs.getTimestamp("publish_at") == null ? null : rs.getTimestamp("publish_at").toInstant());
  }

  private static String json(Object value) {
    return JsonMapper.shared().writeValueAsString(value);
  }

  private static <T> T read(String json, TypeReference<T> type) {
    return JsonMapper.shared().readValue(json, type);
  }
}
