package com.kovil.privacy.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only acceptance evidence. A second accept of the same version is a no-op. */
@Repository
class AcceptanceRepository {

  record AcceptanceEntry(String kind, String version, String source, Instant acceptedAt) {}

  private final JdbcClient jdbc;

  AcceptanceRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(long userId, UUID documentId, String source, Instant now) {
    jdbc.sql(
            """
            INSERT INTO legal_acceptance (user_id, document_id, source, accepted_at)
            VALUES (:user, :doc, :source, :now)
            ON CONFLICT (user_id, document_id) DO NOTHING
            """)
        .param("user", userId)
        .param("doc", documentId)
        .param("source", source)
        .param("now", Timestamp.from(now))
        .update();
  }

  Set<UUID> acceptedDocumentIds(long userId) {
    return new HashSet<>(
        jdbc.sql("SELECT document_id FROM legal_acceptance WHERE user_id = :user")
            .param("user", userId)
            .query((rs, n) -> rs.getObject("document_id", UUID.class))
            .list());
  }

  /** Export view: which version of which document was accepted, and when. */
  List<AcceptanceEntry> entries(long userId) {
    return jdbc.sql(
            """
            SELECT d.kind, d.version, a.source, a.accepted_at
              FROM legal_acceptance a JOIN legal_document d ON d.id = a.document_id
             WHERE a.user_id = :user
             ORDER BY a.accepted_at
            """)
        .param("user", userId)
        .query(
            (rs, n) ->
                new AcceptanceEntry(
                    rs.getString("kind"),
                    rs.getString("version"),
                    rs.getString("source"),
                    rs.getTimestamp("accepted_at").toInstant()))
        .list();
  }
}
