package com.kovil.likes.internal;

import com.kovil.likes.api.LikesDtos.LikeState;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL only. Wishlist rows and the product like counter. */
@Repository
class LikeRepository {

  private final JdbcClient jdbc;

  LikeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Internal id of a LIVE product, the only kind a buyer can like. */
  Optional<Long> liveProductId(UUID publicId) {
    return jdbc.sql("SELECT id FROM products WHERE public_id = :pid AND status = 'LIVE'")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  /** Internal id of a product in any status, so a buyer can always remove a like. */
  Optional<Long> productId(UUID publicId) {
    return jdbc.sql("SELECT id FROM products WHERE public_id = :pid")
        .param("pid", publicId)
        .query(Long.class)
        .optional();
  }

  /** True when a new row was written. The unique key makes a repeat like a no-op. */
  boolean insertLike(long userId, long productId) {
    return jdbc.sql(
                "INSERT INTO product_like (user_id, product_id) VALUES (:uid, :pid)"
                    + " ON CONFLICT (user_id, product_id) DO NOTHING")
            .param("uid", userId)
            .param("pid", productId)
            .update()
        == 1;
  }

  boolean deleteLike(long userId, long productId) {
    return jdbc.sql("DELETE FROM product_like WHERE user_id = :uid AND product_id = :pid")
            .param("uid", userId)
            .param("pid", productId)
            .update()
        == 1;
  }

  /** Delta is +1 or -1. GREATEST keeps the CHECK constraint from failing a write. */
  void bumpLikeCount(long productId, int delta) {
    jdbc.sql("UPDATE products SET like_count = GREATEST(like_count + :delta, 0) WHERE id = :pid")
        .param("delta", delta)
        .param("pid", productId)
        .update();
  }

  /** First product photo (sort order) for inbox deal rows; empty when the product has none. */
  Optional<String> thumbnail(long productRowId) {
    return jdbc.sql(
            "SELECT url FROM product_images WHERE product_id = :pid ORDER BY sort, id LIMIT 1")
        .param("pid", productRowId)
        .query(String.class)
        .optional();
  }

  Optional<LikeState> state(long userId, UUID productPublicId) {
    return jdbc.sql(
            """
            SELECT p.like_count,
                   EXISTS (SELECT 1 FROM product_like pl
                            WHERE pl.product_id = p.id AND pl.user_id = :uid) AS liked
              FROM products p
             WHERE p.public_id = :pid AND p.status = 'LIVE'
            """)
        .param("uid", userId)
        .param("pid", productPublicId)
        .query(
            (rs, n) ->
                new LikeState(productPublicId, rs.getBoolean("liked"), rs.getLong("like_count")))
        .optional();
  }

  /** Buyers who liked a product, for price-drop alerts. */
  List<Long> likerIds(long productId) {
    return jdbc.sql("SELECT user_id FROM product_like WHERE product_id = :pid")
        .param("pid", productId)
        .query(Long.class)
        .list();
  }

  /** Newest first, keyset on the like row id. */
  List<LikedRow> listLiked(long userId, long afterId, int limit) {
    return jdbc.sql(
            """
            SELECT pl.id AS like_id, pl.created_at, p.public_id, p.title, p.price_krw,
                   p.status, p.like_count, p.compare_at_krw,
                   (SELECT i.url FROM product_images i WHERE i.product_id = p.id
                     ORDER BY i.sort, i.id LIMIT 1) AS thumb,
                   NOT EXISTS (SELECT 1 FROM product_variant v
                                 JOIN inventory_level il ON il.sku_id = v.id
                                WHERE v.product_id = p.id AND il.on_hand - il.reserved > 0) AS sold_out
              FROM product_like pl
              JOIN products p ON p.id = pl.product_id
             WHERE pl.user_id = :uid AND pl.id < :after
             ORDER BY pl.id DESC
             LIMIT :limit
            """)
        .param("uid", userId)
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new LikedRow(
                    rs.getLong("like_id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("title"),
                    rs.getLong("price_krw"),
                    rs.getString("status"),
                    rs.getLong("like_count"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getObject("compare_at_krw", Long.class),
                    rs.getString("thumb"),
                    rs.getBoolean("sold_out")))
        .list();
  }

  long countLiked(long userId) {
    return jdbc.sql("SELECT count(*) FROM product_like WHERE user_id = :uid")
        .param("uid", userId)
        .query(Long.class)
        .single();
  }
}
