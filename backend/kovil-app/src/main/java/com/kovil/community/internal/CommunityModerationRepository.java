package com.kovil.community.internal;

import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff reads and writes for reported posts and member sanctions. */
@Repository
class CommunityModerationRepository {

  private static final int PREVIEW_CHARS = 120;

  private final JdbcClient jdbc;

  CommunityModerationRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Posts with reports or hidden by staff, most reported first. */
  List<ReportedPost> reported(int limit) {
    return jdbc.sql(
            """
            SELECT p.public_id, p.kind, p.status, p.report_count, p.body, u.public_id AS author_public_id,
                   p.created_at
            FROM community_post p JOIN users u ON u.id = p.author_id
            WHERE p.report_count > 0 OR p.status = 'HIDDEN'
            ORDER BY p.report_count DESC, p.id DESC LIMIT :limit""")
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ReportedPost(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("status"),
                    rs.getInt("report_count"),
                    preview(rs.getString("body")),
                    rs.getObject("author_public_id", UUID.class),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  void resetReports(long postId) {
    jdbc.sql("UPDATE community_post SET report_count = 0, updated_at = now() WHERE id = :id")
        .param("id", postId)
        .update();
  }

  void insertRestriction(
      UUID id, long userId, String kind, String reason, long actorId, Instant endsAt) {
    jdbc.sql(
            """
            INSERT INTO community_restriction (id, user_id, kind, reason, actor_id, ends_at)
            VALUES (:id, :uid, :kind, :reason, :actor, :ends)""")
        .param("id", id)
        .param("uid", userId)
        .param("kind", kind)
        .param("reason", reason)
        .param("actor", actorId)
        .param("ends", endsAt == null ? null : Timestamp.from(endsAt))
        .update();
  }

  /** Ends every open sanction of the member. Returns how many were lifted. */
  int lift(long userId) {
    return jdbc.sql(
            """
            UPDATE community_restriction SET lifted_at = now()
            WHERE user_id = :uid AND lifted_at IS NULL""")
        .param("uid", userId)
        .update();
  }

  /** A POSTING_RESTRICTED or SUSPENDED sanction that has not ended or been lifted. */
  boolean postingBlocked(long userId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM community_restriction
            WHERE user_id = :uid AND lifted_at IS NULL AND (ends_at IS NULL OR ends_at > now()))""")
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  private static String preview(String body) {
    return body.length() <= PREVIEW_CHARS ? body : body.substring(0, PREVIEW_CHARS);
  }
}
