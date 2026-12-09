package com.kovil.community.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff queries and writes for reported posts and member sanctions. */
@Repository
class CommunityModerationRepository {

  /** A reported post with its newest report reason, for the staff queue. */
  record ReportedPostRow(
      long id,
      UUID publicId,
      String kind,
      String body,
      String status,
      long authorId,
      int reportCount,
      String latestReason,
      Instant createdAt) {}

  private final JdbcClient jdbc;

  CommunityModerationRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<ReportedPostRow> reportedPosts(long afterId, int limit) {
    return jdbc.sql(
            """
            SELECT p.id, p.public_id, p.kind, p.body, p.status, p.author_id, p.report_count,
                   p.created_at,
                   (SELECT r.reason FROM community_report r WHERE r.post_id = p.id
                     ORDER BY r.created_at DESC, r.id DESC LIMIT 1) AS latest_reason
              FROM community_post p
             WHERE p.report_count > 0 AND p.status <> 'DELETED' AND p.id < :after
             ORDER BY p.id DESC
             LIMIT :limit""")
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ReportedPostRow(
                    rs.getLong("id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("body"),
                    rs.getString("status"),
                    rs.getLong("author_id"),
                    rs.getInt("report_count"),
                    rs.getString("latest_reason"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  /** Clears the report counter; an auto-hidden post goes back to the feed. */
  void keepPost(long postId) {
    jdbc.sql(
            """
            UPDATE community_post
               SET report_count = 0,
                   status = CASE WHEN status = 'HIDDEN' THEN 'VISIBLE' ELSE status END,
                   updated_at = now()
             WHERE id = :id""")
        .param("id", postId)
        .update();
  }

  /** Ends the member's active sanction, if any. Returns true when one was lifted. */
  boolean liftActive(long userId, Instant now) {
    return jdbc.sql(
                "UPDATE community_sanction SET lifted_at = :now WHERE user_id = :u AND lifted_at IS NULL")
            .param("now", Timestamp.from(now))
            .param("u", userId)
            .update()
        > 0;
  }

  void insertSanction(
      long userId, String kind, String reason, Instant expiresAt, long createdBy, Instant now) {
    jdbc.sql(
            """
            INSERT INTO community_sanction (user_id, kind, reason, expires_at, created_by, created_at)
            VALUES (:u, :kind, :reason, :exp, :by, :now)""")
        .param("u", userId)
        .param("kind", kind)
        .param("reason", reason)
        .param("exp", expiresAt == null ? null : Timestamp.from(expiresAt))
        .param("by", createdBy)
        .param("now", Timestamp.from(now))
        .update();
  }

  /** True while a posting limit or suspension is in force for the member. */
  boolean isRestricted(long userId, Instant now) {
    return Boolean.TRUE.equals(
        jdbc.sql(
                """
                SELECT EXISTS (SELECT 1 FROM community_sanction
                                WHERE user_id = :u AND lifted_at IS NULL
                                  AND (expires_at IS NULL OR expires_at > :now))""")
            .param("u", userId)
            .param("now", Timestamp.from(now))
            .query(Boolean.class)
            .single());
  }
}
