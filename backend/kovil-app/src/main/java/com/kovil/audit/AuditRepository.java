package com.kovil.audit;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AuditRepository {

  private static final String INSERT =
      """
      INSERT INTO audit_log (seq, created_at, actor_id, actor_role, action, target_type, target_id,
                             request_id, before_state, after_state, prev_hash, row_hash)
      VALUES (CAST(:seq AS bigint), CAST(:at AS timestamptz), CAST(:actor AS bigint),
              CAST(:role AS text), CAST(:action AS text), CAST(:tt AS text), CAST(:tid AS text),
              CAST(:rid AS text), CAST(:before AS jsonb), CAST(:after AS jsonb), CAST(:prev AS text),
              audit_row_hash(CAST(:seq AS bigint), CAST(:at AS timestamptz), CAST(:actor AS bigint),
                             CAST(:role AS text), CAST(:action AS text), CAST(:tt AS text),
                             CAST(:tid AS text), CAST(:rid AS text), CAST(:before AS jsonb),
                             CAST(:after AS jsonb), CAST(:prev AS text)))
      """;

  private static final String PAGE =
      """
      SELECT a.id, a.seq, a.created_at, u.public_id AS actor_public_id, a.actor_role, a.action,
             a.target_type, a.target_id, a.request_id, a.before_state::text AS before_text,
             a.after_state::text AS after_text
        FROM audit_log a
        LEFT JOIN users u ON u.id = a.actor_id
       WHERE a.seq IS NOT NULL
         AND (CAST(:actor AS uuid) IS NULL OR u.public_id = CAST(:actor AS uuid))
         AND (CAST(:action AS text) IS NULL OR a.action = CAST(:action AS text))
         AND (CAST(:tt AS text) IS NULL OR a.target_type = CAST(:tt AS text))
         AND (CAST(:from AS timestamptz) IS NULL OR a.created_at >= CAST(:from AS timestamptz))
         AND (CAST(:to AS timestamptz) IS NULL OR a.created_at < CAST(:to AS timestamptz))
         AND (CAST(:cursor AS bigint) IS NULL OR a.seq < CAST(:cursor AS bigint))
       ORDER BY a.seq DESC
       LIMIT :limit
      """;

  private static final String VERIFY =
      """
      SELECT seq, prev_hash, row_hash,
             audit_row_hash(seq, created_at, actor_id, actor_role, action, target_type, target_id,
                            request_id, before_state, after_state, prev_hash) AS recomputed
        FROM audit_log
       WHERE seq IS NOT NULL
       ORDER BY seq
      """;

  private final JdbcClient jdbc;

  public AuditRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Creates the current and next monthly partitions (see V45). Never takes user input. */
  void ensurePartitions(int monthsAhead) {
    jdbc.sql("SELECT audit_ensure_partitions(date_trunc('month', now())::date, :ahead)")
        .param("ahead", monthsAhead)
        .query()
        .listOfRows();
  }

  void lockChain() {
    jdbc.sql("SELECT pg_advisory_xact_lock(:k)::text")
        .param("k", AuditWriter.CHAIN_LOCK_KEY)
        .query(String.class)
        .single();
  }

  /** Head of the chain: latest seq and its row_hash. */
  Optional<Head> head() {
    return jdbc.sql(
            "SELECT seq, row_hash FROM audit_log WHERE seq IS NOT NULL ORDER BY seq DESC LIMIT 1")
        .query((rs, n) -> new Head(rs.getLong("seq"), rs.getString("row_hash")))
        .optional();
  }

  void insert(long seq, Instant at, AuditEvent e, String prevHash) {
    jdbc.sql(INSERT)
        .param("seq", seq)
        .param("at", Timestamp.from(at))
        .param("actor", e.actorId())
        .param("role", e.actorRole() == null ? null : e.actorRole().name())
        .param("action", e.action())
        .param("tt", e.targetType())
        .param("tid", e.targetId())
        .param("rid", e.requestId())
        .param("before", e.before())
        .param("after", e.after())
        .param("prev", prevHash)
        .update();
  }

  List<AuditRow> page(AuditQuery q, int limit) {
    return jdbc.sql(PAGE)
        .param("actor", q.actorPublicId() == null ? null : q.actorPublicId().toString())
        .param("action", q.action())
        .param("tt", q.targetType())
        .param("from", q.from() == null ? null : Timestamp.from(q.from()))
        .param("to", q.to() == null ? null : Timestamp.from(q.to()))
        .param("cursor", q.cursorSeq())
        .param("limit", limit)
        .query((rs, n) -> AuditRow.from(rs))
        .list();
  }

  List<ChainLink> chain() {
    return jdbc.sql(VERIFY)
        .query(
            (rs, n) ->
                new ChainLink(
                    rs.getLong("seq"),
                    rs.getString("prev_hash"),
                    rs.getString("row_hash"),
                    rs.getString("recomputed")))
        .list();
  }

  record Head(long seq, String rowHash) {}
}
