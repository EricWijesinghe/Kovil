package com.kovil.community.internal;

import com.kovil.community.api.CommunityAdminDtos.OperatorPostView;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Operator-post flags and the pinned list for the staff seed screen (A-21). */
@Repository
class OperatorPostRepository {

  private static final int PREVIEW_CHARS = 120;

  private final JdbcClient jdbc;

  OperatorPostRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void markOperator(long postId, boolean pinned) {
    jdbc.sql(
            """
            UPDATE community_post
               SET operator_post = true,
                   pinned_at = CASE WHEN :pinned THEN now() ELSE NULL END,
                   updated_at = now()
             WHERE id = :id""")
        .param("id", postId)
        .param("pinned", pinned)
        .update();
  }

  /** Pins or unpins an operator post. Returns 0 when the post is not an operator post. */
  int setPinned(long postId, boolean pinned) {
    return jdbc.sql(
            """
            UPDATE community_post
               SET pinned_at = CASE WHEN :pinned THEN now() ELSE NULL END,
                   updated_at = now()
             WHERE id = :id AND operator_post AND status <> 'DELETED'""")
        .param("id", postId)
        .param("pinned", pinned)
        .update();
  }

  List<OperatorPostView> pinned(int limit) {
    return jdbc.sql(
            """
            SELECT p.public_id, p.body, p.like_count, p.pinned_at
              FROM community_post p
             WHERE p.operator_post AND p.pinned_at IS NOT NULL AND p.status = 'VISIBLE'
             ORDER BY p.pinned_at DESC, p.id DESC LIMIT :limit""")
        .param("limit", limit)
        .query(
            (rs, n) ->
                new OperatorPostView(
                    rs.getObject("public_id", UUID.class),
                    preview(rs.getString("body")),
                    rs.getLong("like_count"),
                    rs.getTimestamp("pinned_at").toInstant()))
        .list();
  }

  private static String preview(String body) {
    return body.length() <= PREVIEW_CHARS ? body : body.substring(0, PREVIEW_CHARS);
  }
}
