package com.kovil.privacy.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class LegalDocumentRepository {

  private static final String COLUMNS = "id, kind, version, title, body, required, effective_at";
  private static final RowMapper<LegalDocument> ROW =
      (rs, n) ->
          new LegalDocument(
              rs.getObject("id", UUID.class),
              rs.getString("kind"),
              rs.getString("version"),
              rs.getString("title"),
              rs.getString("body"),
              rs.getBoolean("required"),
              rs.getTimestamp("effective_at").toInstant());

  private final JdbcClient jdbc;

  LegalDocumentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(LegalDocument doc, UUID createdBy) {
    jdbc.sql(
            """
            INSERT INTO legal_document (id, kind, version, title, body, required, effective_at,
                                        created_by)
            VALUES (:id, :kind, :version, :title, :body, :required, :effectiveAt, :createdBy)
            """)
        .param("id", doc.id())
        .param("kind", doc.kind())
        .param("version", doc.version())
        .param("title", doc.title())
        .param("body", doc.body())
        .param("required", doc.required())
        .param("effectiveAt", Timestamp.from(doc.effectiveAt()))
        .param("createdBy", createdBy)
        .update();
  }

  /** Latest effective version per kind in {@code kinds} as of {@code now}. */
  List<LegalDocument> current(Instant now, Collection<String> kinds) {
    return jdbc.sql(
            "SELECT DISTINCT ON (kind) "
                + COLUMNS
                + " FROM legal_document WHERE effective_at <= :now AND kind IN (:kinds)"
                + " ORDER BY kind, effective_at DESC")
        .param("now", Timestamp.from(now))
        .param("kinds", List.copyOf(kinds))
        .query(ROW)
        .list();
  }

  List<LegalDocument> all() {
    return jdbc.sql("SELECT " + COLUMNS + " FROM legal_document ORDER BY kind, effective_at DESC")
        .query(ROW)
        .list();
  }
}
