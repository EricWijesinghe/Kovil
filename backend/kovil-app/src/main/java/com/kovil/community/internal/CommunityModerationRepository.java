package com.kovil.community.internal;

import com.kovil.community.api.AdminCommunityDtos.ReportedPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff queries and status changes for reported community posts. */
@Repository
class CommunityModerationRepository {

  private final JdbcClient jdbc;

  CommunityModerationRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Posts with at least one report that are not deleted, most reported first. */
  List<ReportedPost> reportedPosts(int limit) {
    return jdbc.sql(
            """
            SELECT p.public_id, p.kind, p.status, p.report_count, u.public_id AS author_public_id,
                   left(p.body, 200) AS excerpt, p.created_at
              FROM community_post p JOIN users u ON u.id = p.author_id
             WHERE p.report_count > 0 AND p.status <> 'DELETED'
             ORDER BY p.report_count DESC, p.id DESC
             LIMIT :limit""")
        .param("limit", limit)
        .query(
            (rs, n) ->
                new ReportedPost(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("status"),
                    rs.getInt("report_count"),
                    rs.getObject("author_public_id", UUID.class),
                    rs.getString("excerpt"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  /** Locks the post for a status change. */
  Optional<PostRef> lockPost(UUID publicId) {
    return jdbc.sql(
            "SELECT id, author_id, status FROM community_post WHERE public_id = :pid FOR UPDATE")
        .param("pid", publicId)
        .query(
            (rs, n) ->
                new PostRef(rs.getLong("id"), rs.getLong("author_id"), rs.getString("status")))
        .optional();
  }

  void setStatus(long postId, String status) {
    jdbc.sql("UPDATE community_post SET status = :s, updated_at = now() WHERE id = :id")
        .param("s", status)
        .param("id", postId)
        .update();
  }
}
