package com.kovil.community.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff queries for reports, seed posts and sanctions. Parameterized SQL only. */
@Repository
class CommunityAdminRepository {

  record ReportedPost(
      UUID id,
      String kind,
      String status,
      long reportCount,
      long authorId,
      String excerpt,
      String reasons,
      Instant createdAt) {}

  record SeedPost(
      UUID id, String kind, String body, String status, boolean pinned, Instant createdAt) {}

  record Sanction(
      UUID id, String kind, String reason, Instant startsAt, Instant expiresAt, Instant liftedAt) {}

  private final JdbcClient jdbc;

  CommunityAdminRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Posts with reports or already hidden, hidden first then by report count. */
  List<ReportedPost> reported(int limit) {
    return jdbc.sql(
            """
            SELECT p.public_id, p.kind, p.status, p.report_count, p.author_id,
                   LEFT(p.body, 120) AS excerpt, p.created_at,
                   (SELECT string_agg(DISTINCT r.reason, ' | ') FROM community_report r WHERE r.post_id = p.id) AS reasons
              FROM community_post p
             WHERE p.report_count > 0 OR p.status = 'HIDDEN'
             ORDER BY (p.status = 'HIDDEN') DESC, p.report_count DESC, p.id DESC
             LIMIT :limit""")
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ReportedPost(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("status"),
                    rs.getLong("report_count"),
                    rs.getLong("author_id"),
                    rs.getString("excerpt"),
                    rs.getString("reasons"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  List<SeedPost> seeds() {
    return jdbc.sql(
            """
            SELECT public_id, kind, body, status, pinned, created_at FROM community_post
             WHERE seed ORDER BY pinned DESC, id DESC LIMIT 200""")
        .query(
            (rs, n) ->
                new SeedPost(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("body"),
                    rs.getString("status"),
                    rs.getBoolean("pinned"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  /** Marks a post as an operator seed post. False when the post does not exist. */
  boolean markSeed(UUID publicId, boolean pinned) {
    return jdbc.sql(
                "UPDATE community_post SET seed = true, pinned = :pinned WHERE public_id = :pid")
            .param("pinned", pinned)
            .param("pid", publicId)
            .update()
        == 1;
  }

  /**
   * Pins or unpins a seed post only; ordinary posts are not pinnable. False when no seed post
   * matched.
   */
  boolean setPinned(UUID publicId, boolean pinned) {
    return jdbc.sql("UPDATE community_post SET pinned = :pinned WHERE public_id = :pid AND seed")
            .param("pinned", pinned)
            .param("pid", publicId)
            .update()
        == 1;
  }

  void insertSanction(
      UUID id, long userId, String kind, String reason, long actorId, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO community_sanction (id, user_id, kind, reason, actor_id, expires_at)
            VALUES (:id, :uid, :kind, :reason, :actor, :expires)""")
        .param("id", id)
        .param("uid", userId)
        .param("kind", kind)
        .param("reason", reason)
        .param("actor", actorId)
        .param("expires", expiresAt == null ? null : Timestamp.from(expiresAt))
        .update();
  }

  boolean liftSanction(UUID id, Instant now) {
    return jdbc.sql(
                "UPDATE community_sanction SET lifted_at = :now WHERE id = :id AND lifted_at IS NULL")
            .param("now", Timestamp.from(now))
            .param("id", id)
            .update()
        == 1;
  }

  List<Sanction> sanctions(long userId) {
    return jdbc.sql(
            """
            SELECT id, kind, reason, starts_at, expires_at, lifted_at FROM community_sanction
             WHERE user_id = :uid ORDER BY starts_at DESC LIMIT 50""")
        .param("uid", userId)
        .query(
            (rs, n) ->
                new Sanction(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("reason"),
                    rs.getTimestamp("starts_at").toInstant(),
                    toInstant(rs.getTimestamp("expires_at")),
                    toInstant(rs.getTimestamp("lifted_at"))))
        .list();
  }

  /**
   * True while a lift-free sanction is in force at now. Expired restrictions stop applying by
   * themselves.
   */
  boolean hasActiveRestriction(long userId, Instant now) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM community_sanction
                            WHERE user_id = :uid AND lifted_at IS NULL
                              AND (expires_at IS NULL OR expires_at > :now))""")
        .param("uid", userId)
        .param("now", Timestamp.from(now))
        .query(Boolean.class)
        .single();
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
