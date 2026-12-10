package com.kovil.community.internal;

import com.kovil.community.internal.CommunityRows.CommentRef;
import com.kovil.community.internal.CommunityRows.CommentRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.community.internal.CommunityRows.ProductTagRow;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL only. Viewer-relative flags use EXISTS, so guests (viewer 0) see false. */
@Repository
class CommunityRepository {

  private static final String POST_SELECT =
      """
      SELECT p.id, p.public_id, p.author_id, p.kind, p.topic, p.author_locale,
             u.display_name AS author_name, u.country_code AS author_country, p.picked, p.body,
             p.photo_media_id, p.like_count, p.comment_count, p.created_at, p.is_pinned,
             EXISTS (SELECT 1 FROM community_like l WHERE l.post_id = p.id AND l.user_id = :viewer) AS liked,
             EXISTS (SELECT 1 FROM community_save s WHERE s.post_id = p.id AND s.user_id = :viewer) AS saved
        FROM community_post p
        JOIN users u ON u.id = p.author_id
      """;

  private final JdbcClient jdbc;

  CommunityRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Newest first, keyset on the post id. Blocked authors are hidden from the viewer. A null topic
   * means no topic filter.
   */
  List<PostRow> listPosts(long viewer, String kind, String topic, long afterId, int limit) {
    return jdbc.sql(
            POST_SELECT
                + """
                 WHERE p.status = 'VISIBLE' AND p.kind = :kind AND p.id < :after
                   AND NOT p.is_pinned
                   AND (CAST(:topic AS TEXT) IS NULL OR p.topic = :topic)
                   AND NOT EXISTS (SELECT 1 FROM community_block b
                                    WHERE b.blocker_id = :viewer AND b.blocked_id = p.author_id)
                 ORDER BY p.id DESC
                 LIMIT :limit
                """)
        .param("viewer", viewer)
        .param("kind", kind)
        .param("topic", topic)
        .param("after", afterId)
        .param("limit", limit)
        .query(this::postRow)
        .list();
  }

  /** Pinned operator posts for the first feed page. Same visibility and topic rules as the feed. */
  List<PostRow> listPinned(long viewer, String kind, String topic, int limit) {
    return jdbc.sql(
            POST_SELECT
                + """
                 WHERE p.status = 'VISIBLE' AND p.is_pinned AND p.kind = :kind
                   AND (CAST(:topic AS TEXT) IS NULL OR p.topic = :topic)
                   AND NOT EXISTS (SELECT 1 FROM community_block b
                                    WHERE b.blocker_id = :viewer AND b.blocked_id = p.author_id)
                 ORDER BY p.id DESC
                 LIMIT :limit
                """)
        .param("viewer", viewer)
        .param("kind", kind)
        .param("topic", topic)
        .param("limit", limit)
        .query(this::postRow)
        .list();
  }

  /** Operator seed posts, any status except deleted, newest first. */
  List<PostRow> listOperator(long viewer, long afterId, int limit) {
    return jdbc.sql(
            POST_SELECT
                + """
                 WHERE p.author_kind = 'KOVIL' AND p.status <> 'DELETED' AND p.id < :after
                 ORDER BY p.id DESC
                 LIMIT :limit
                """)
        .param("viewer", viewer)
        .param("after", afterId)
        .param("limit", limit)
        .query(this::postRow)
        .list();
  }

  /** Sets the pin on an operator post. Returns false for unknown or non-operator posts. */
  boolean setPinned(UUID publicId, boolean pinned) {
    return jdbc.sql(
                """
            UPDATE community_post SET is_pinned = :pinned, updated_at = now()
             WHERE public_id = :pid AND author_kind = 'KOVIL' AND status <> 'DELETED'
            """)
            .param("pinned", pinned)
            .param("pid", publicId)
            .update()
        > 0;
  }

  /**
   * Visible OOTD posts tagged with one product (public id), newest first, keyset on the post id.
   */
  List<PostRow> listOotdForProduct(long viewer, UUID productPublicId, long afterId, int limit) {
    return jdbc.sql(
            POST_SELECT
                + """
                 JOIN community_post_product cpp ON cpp.post_id = p.id
                 JOIN products pr ON pr.id = cpp.product_id
                 WHERE pr.public_id = :pid AND p.status = 'VISIBLE' AND p.kind = 'OOTD' AND p.id < :after
                   AND NOT EXISTS (SELECT 1 FROM community_block b
                                    WHERE b.blocker_id = :viewer AND b.blocked_id = p.author_id)
                 ORDER BY p.id DESC
                 LIMIT :limit
                """)
        .param("viewer", viewer)
        .param("pid", productPublicId)
        .param("after", afterId)
        .param("limit", limit)
        .query(this::postRow)
        .list();
  }

  /** Every post the viewer wrote, any moderation status. A null kind means every kind. */
  List<PostRow> listMine(long viewer, String kind, long afterId, int limit) {
    return jdbc.sql(
            POST_SELECT
                + """
                 WHERE p.author_id = :viewer AND p.id < :after
                   AND (CAST(:kind AS TEXT) IS NULL OR p.kind = :kind)
                 ORDER BY p.id DESC
                 LIMIT :limit
                """)
        .param("viewer", viewer)
        .param("kind", kind)
        .param("after", afterId)
        .param("limit", limit)
        .query(this::postRow)
        .list();
  }

  /**
   * Visible posts, plus the author's own hidden ones so they can see moderation on them. Posts by
   * an author the viewer blocked are hidden, so a shared link does not bypass the block (C-65).
   */
  Optional<PostRow> findPost(long viewer, UUID publicId) {
    return jdbc.sql(
            POST_SELECT
                + """
                 WHERE p.public_id = :pid
                   AND (p.status = 'VISIBLE' OR (p.status = 'HIDDEN' AND p.author_id = :viewer))
                   AND NOT EXISTS (SELECT 1 FROM community_block b
                                    WHERE b.blocker_id = :viewer AND b.blocked_id = p.author_id)
                """)
        .param("viewer", viewer)
        .param("pid", publicId)
        .query(this::postRow)
        .optional();
  }

  private PostRow postRow(ResultSet rs, int n) throws SQLException {
    return new PostRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getLong("author_id"),
        rs.getString("kind"),
        rs.getString("topic"),
        rs.getString("author_locale"),
        rs.getString("author_name"),
        rs.getString("author_country"),
        rs.getBoolean("picked"),
        rs.getString("body"),
        rs.getObject("photo_media_id", UUID.class),
        rs.getLong("like_count"),
        rs.getLong("comment_count"),
        rs.getBoolean("liked"),
        rs.getBoolean("saved"),
        rs.getTimestamp("created_at").toInstant(),
        rs.getBoolean("is_pinned"));
  }

  List<ProductTagRow> productTags(List<Long> postIds) {
    if (postIds.isEmpty()) {
      return List.of();
    }
    return jdbc.sql(
            """
            SELECT cpp.post_id, pr.public_id, pr.title, pr.price_krw
              FROM community_post_product cpp
              JOIN products pr ON pr.id = cpp.product_id
             WHERE cpp.post_id IN (:ids)
             ORDER BY cpp.post_id, pr.id
            """)
        .param("ids", postIds)
        .query(
            (rs, n) ->
                new ProductTagRow(
                    rs.getLong("post_id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("title"),
                    rs.getLong("price_krw")))
        .list();
  }

  /** Internal ids of LIVE products, or fewer rows than asked when a tag is not sellable. */
  List<Long> liveProductIds(List<UUID> publicIds) {
    return jdbc.sql("SELECT id FROM products WHERE public_id IN (:ids) AND status = 'LIVE'")
        .param("ids", publicIds)
        .query(Long.class)
        .list();
  }

  long insertPost(
      long authorId,
      String kind,
      String topic,
      String authorLocale,
      String body,
      UUID photoMediaId,
      UUID publicId,
      String authorKind,
      boolean pinned) {
    return jdbc.sql(
            """
            INSERT INTO community_post (public_id, author_id, kind, topic, author_locale, body, photo_media_id,
                                        author_kind, is_pinned)
            VALUES (:pid, :author, :kind, :topic, :locale, :body, :photo, :authorKind, :pinned)
            RETURNING id
            """)
        .param("pid", publicId)
        .param("author", authorId)
        .param("authorKind", authorKind)
        .param("pinned", pinned)
        .param("kind", kind)
        .param("topic", topic)
        .param("locale", authorLocale)
        .param("body", body)
        .param("photo", photoMediaId)
        .query(Long.class)
        .single();
  }

  void insertPostProduct(long postId, long productId) {
    jdbc.sql("INSERT INTO community_post_product (post_id, product_id) VALUES (:post, :product)")
        .param("post", postId)
        .param("product", productId)
        .update();
  }

  Optional<PostRef> postRef(UUID publicId) {
    return jdbc.sql("SELECT id, author_id, status FROM community_post WHERE public_id = :pid")
        .param("pid", publicId)
        .query(
            (rs, n) ->
                new PostRef(rs.getLong("id"), rs.getLong("author_id"), rs.getString("status")))
        .optional();
  }

  void updateBody(long postId, String body) {
    jdbc.sql("UPDATE community_post SET body = :body, updated_at = now() WHERE id = :id")
        .param("body", body)
        .param("id", postId)
        .update();
  }

  void setStatus(long postId, String status) {
    jdbc.sql("UPDATE community_post SET status = :status, updated_at = now() WHERE id = :id")
        .param("status", status)
        .param("id", postId)
        .update();
  }

  /** True when the like row was new. The primary key makes a repeat a no-op. */
  boolean insertLike(long userId, long postId) {
    return jdbc.sql(
                "INSERT INTO community_like (user_id, post_id) VALUES (:uid, :pid)"
                    + " ON CONFLICT DO NOTHING")
            .param("uid", userId)
            .param("pid", postId)
            .update()
        == 1;
  }

  boolean deleteLike(long userId, long postId) {
    return jdbc.sql("DELETE FROM community_like WHERE user_id = :uid AND post_id = :pid")
            .param("uid", userId)
            .param("pid", postId)
            .update()
        == 1;
  }

  void bumpLikeCount(long postId, int delta) {
    jdbc.sql("UPDATE community_post SET like_count = GREATEST(like_count + :d, 0) WHERE id = :id")
        .param("d", delta)
        .param("id", postId)
        .update();
  }

  void upsertSave(long userId, long postId) {
    jdbc.sql(
            "INSERT INTO community_save (user_id, post_id) VALUES (:uid, :pid) ON CONFLICT DO NOTHING")
        .param("uid", userId)
        .param("pid", postId)
        .update();
  }

  void deleteSave(long userId, long postId) {
    jdbc.sql("DELETE FROM community_save WHERE user_id = :uid AND post_id = :pid")
        .param("uid", userId)
        .param("pid", postId)
        .update();
  }

  /** Visible comments of visible posts, oldest first, keyset on the comment id. */
  List<CommentRow> listComments(long viewer, long postId, long afterId, int limit) {
    return jdbc.sql(
            """
            SELECT c.id, c.public_id, c.author_id, c.author_locale, u.display_name AS author_name,
                   c.body, c.created_at
              FROM community_comment c
              JOIN users u ON u.id = c.author_id
             WHERE c.post_id = :post AND c.id > :after AND c.status = 'VISIBLE'
               AND NOT EXISTS (SELECT 1 FROM community_block b
                                WHERE b.blocker_id = :viewer AND b.blocked_id = c.author_id)
             ORDER BY c.id
             LIMIT :limit
            """)
        .param("viewer", viewer)
        .param("post", postId)
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new CommentRow(
                    rs.getLong("id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getLong("author_id"),
                    rs.getString("author_name"),
                    rs.getString("body"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getString("author_locale")))
        .list();
  }

  long insertComment(long postId, long authorId, String authorLocale, String body, UUID publicId) {
    return jdbc.sql(
            """
            INSERT INTO community_comment (public_id, post_id, author_id, author_locale, body)
            VALUES (:pid, :post, :author, :locale, :body)
            RETURNING id
            """)
        .param("pid", publicId)
        .param("post", postId)
        .param("author", authorId)
        .param("locale", authorLocale)
        .param("body", body)
        .query(Long.class)
        .single();
  }

  void bumpCommentCount(long postId, int delta) {
    jdbc.sql(
            "UPDATE community_post SET comment_count = GREATEST(comment_count + :d, 0) WHERE id = :id")
        .param("d", delta)
        .param("id", postId)
        .update();
  }

  Optional<CommentRef> commentRef(UUID publicId) {
    return jdbc.sql(
            """
            SELECT id, post_id, author_id FROM community_comment
             WHERE public_id = :pid AND status = 'VISIBLE'
            """)
        .param("pid", publicId)
        .query(
            (rs, n) ->
                new CommentRef(rs.getLong("id"), rs.getLong("post_id"), rs.getLong("author_id")))
        .optional();
  }

  void hideComment(long commentId) {
    jdbc.sql("UPDATE community_comment SET status = 'DELETED' WHERE id = :id")
        .param("id", commentId)
        .update();
  }

  /** True when a new report row was written. A repeat by the same reporter is a no-op. */
  boolean insertReport(long reporterId, long postId, String reason) {
    return jdbc.sql(
                """
                INSERT INTO community_report (reporter_id, post_id, reason) VALUES (:uid, :pid, :reason)
                ON CONFLICT (reporter_id, post_id) DO NOTHING
                """)
            .param("uid", reporterId)
            .param("pid", postId)
            .param("reason", reason)
            .update()
        == 1;
  }

  /** Bumps the report counter and returns the new value. */
  long bumpReportCount(long postId) {
    return jdbc.sql(
            "UPDATE community_post SET report_count = report_count + 1 WHERE id = :id RETURNING report_count")
        .param("id", postId)
        .query(Long.class)
        .single();
  }

  void insertBlock(long blockerId, long blockedId) {
    jdbc.sql(
            "INSERT INTO community_block (blocker_id, blocked_id) VALUES (:b, :d) ON CONFLICT DO NOTHING")
        .param("b", blockerId)
        .param("d", blockedId)
        .update();
  }

  void deleteBlock(long blockerId, long blockedId) {
    jdbc.sql("DELETE FROM community_block WHERE blocker_id = :b AND blocked_id = :d")
        .param("b", blockerId)
        .param("d", blockedId)
        .update();
  }
}
