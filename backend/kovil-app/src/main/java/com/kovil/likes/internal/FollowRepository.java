package com.kovil.likes.internal;

import com.kovil.likes.api.LikesDtos.FeedItem;
import com.kovil.likes.api.LikesDtos.FollowState;
import com.kovil.likes.api.LikesDtos.FollowedShop;
import com.kovil.trust.api.ExposureBlock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL only. Shop follow rows, the shop follower counter, and the follow feed. */
@Repository
class FollowRepository {

  private final JdbcClient jdbc;

  FollowRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Shop by public id. Only APPROVED shops can be followed. */
  Optional<ShopRef> approvedShop(UUID shopPublicId) {
    return shop(shopPublicId, " AND status = 'APPROVED'");
  }

  /** Any shop, so a buyer can always unfollow. */
  Optional<ShopRef> anyShop(UUID shopPublicId) {
    return shop(shopPublicId, "");
  }

  private Optional<ShopRef> shop(UUID shopPublicId, String statusFilter) {
    return jdbc.sql(
            "SELECT user_id, public_id, shop_name, follower_count FROM seller_profiles"
                + " WHERE public_id = :pid"
                + statusFilter)
        .param("pid", shopPublicId)
        .query(
            (rs, n) ->
                new ShopRef(
                    rs.getLong("user_id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("shop_name"),
                    rs.getLong("follower_count")))
        .optional();
  }

  /** True when a new row was written. The unique key makes a repeat follow a no-op. */
  boolean insertFollow(long followerId, long sellerId) {
    return jdbc.sql(
                "INSERT INTO shop_follow (follower_id, seller_id) VALUES (:f, :s)"
                    + " ON CONFLICT (follower_id, seller_id) DO NOTHING")
            .param("f", followerId)
            .param("s", sellerId)
            .update()
        == 1;
  }

  boolean deleteFollow(long followerId, long sellerId) {
    return jdbc.sql("DELETE FROM shop_follow WHERE follower_id = :f AND seller_id = :s")
            .param("f", followerId)
            .param("s", sellerId)
            .update()
        == 1;
  }

  /** Delta is +1 or -1. GREATEST keeps the CHECK constraint from failing a write. */
  void bumpFollowerCount(long sellerId, int delta) {
    jdbc.sql(
            "UPDATE seller_profiles SET follower_count = GREATEST(follower_count + :delta, 0)"
                + " WHERE user_id = :s")
        .param("delta", delta)
        .param("s", sellerId)
        .update();
  }

  FollowState state(long followerId, ShopRef shop) {
    boolean following =
        jdbc.sql(
                "SELECT EXISTS (SELECT 1 FROM shop_follow WHERE follower_id = :f AND seller_id = :s)")
            .param("f", followerId)
            .param("s", shop.sellerId())
            .query(Boolean.class)
            .single();
    return new FollowState(shop.publicId(), following, shop.followerCount());
  }

  /** Newest first, keyset on the follow row id. */
  List<FollowedRow> listFollowed(long followerId, long afterId, int limit) {
    return jdbc.sql(
            """
            SELECT f.id AS follow_id, f.created_at, sp.public_id, sp.shop_name, sp.follower_count
              FROM shop_follow f
              JOIN seller_profiles sp ON sp.user_id = f.seller_id
             WHERE f.follower_id = :uid AND f.id < :after
             ORDER BY f.id DESC
             LIMIT :limit
            """)
        .param("uid", followerId)
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new FollowedRow(
                    rs.getLong("follow_id"),
                    new FollowedShop(
                        rs.getObject("public_id", UUID.class),
                        rs.getString("shop_name"),
                        rs.getLong("follower_count"),
                        rs.getTimestamp("created_at").toInstant())))
        .list();
  }

  /** Feed query, exposed for a unit test of the exposure predicate. */
  static String feedSql() {
    return """
            SELECT p.id AS product_row_id, p.public_id AS product_id, p.title, p.price_krw,
                   sp.public_id AS shop_id, sp.shop_name
              FROM shop_follow f
              JOIN products p ON p.seller_id = f.seller_id
              JOIN seller_profiles sp ON sp.user_id = p.seller_id
             WHERE f.follower_id = :uid AND p.status = 'LIVE' AND %s AND p.id < :after
             ORDER BY p.id DESC
             LIMIT :limit
            """
        .formatted(ExposureBlock.sellerNotBlocked("p"));
  }

  /** LIVE products of followed shops, newest first, keyset on the product row id. */
  List<FeedRow> feed(long followerId, long afterId, int limit) {
    return jdbc.sql(feedSql())
        .param("uid", followerId)
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new FeedRow(
                    rs.getLong("product_row_id"),
                    new FeedItem(
                        rs.getObject("product_id", UUID.class),
                        rs.getString("title"),
                        rs.getLong("price_krw"),
                        rs.getObject("shop_id", UUID.class),
                        rs.getString("shop_name"))))
        .list();
  }

  /** Product title and shop, used by the new-arrival alert. */
  Optional<ArrivalInfo> arrivalInfo(UUID productPublicId) {
    return jdbc.sql(
            "SELECT p.title, sp.shop_name FROM products p"
                + " JOIN seller_profiles sp ON sp.user_id = p.seller_id"
                + " WHERE p.public_id = :pid")
        .param("pid", productPublicId)
        .query((rs, n) -> new ArrivalInfo(rs.getString("title"), rs.getString("shop_name")))
        .optional();
  }

  /** Buyers who follow this seller. */
  List<Long> followersOf(long sellerId) {
    return jdbc.sql("SELECT follower_id FROM shop_follow WHERE seller_id = :s ORDER BY follower_id")
        .param("s", sellerId)
        .query(Long.class)
        .list();
  }

  record ShopRef(long sellerId, UUID publicId, String shopName, long followerCount) {}

  record FollowedRow(long followId, FollowedShop view) {}

  record FeedRow(long productRowId, FeedItem view) {}

  record ArrivalInfo(String title, String shopName) {}
}
