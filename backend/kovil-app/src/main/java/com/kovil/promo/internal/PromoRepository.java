package com.kovil.promo.internal;

import com.kovil.shared.id.Ids;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Coupon, wallet and redemption SQL. Parameterized JdbcClient only. */
@Repository
class PromoRepository {

  private final JdbcClient jdbc;

  PromoRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<CouponRow> walletCoupons(long userId, int limit) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c"
                + " JOIN promo_wallet w ON w.coupon_id = c.id"
                + " WHERE w.user_id = :user ORDER BY c.ends_at LIMIT :lim")
        .param("user", userId)
        .param("lim", limit)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** Wallet coupons among {@code ids}. With {@code lock}, row-locks the coupons in id order. */
  List<CouponRow> walletCouponsFor(long userId, List<UUID> ids, boolean lock) {
    String sql =
        "SELECT "
            + CouponRow.columns("GREATEST(c.ends_at, COALESCE(w.valid_until, c.ends_at))")
            + " FROM promo_coupon c"
            + " JOIN promo_wallet w ON w.coupon_id = c.id"
            + " WHERE w.user_id = :user AND c.id IN (:ids) ORDER BY c.id"
            + (lock ? " FOR UPDATE OF c" : "");
    return jdbc.sql(sql)
        .param("user", userId)
        .param("ids", ids)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  Optional<CouponRow> findByCodeHash(String codeHash) {
    return jdbc.sql(
            "SELECT " + CouponRow.COLUMNS + " FROM promo_coupon c WHERE c.code_hash = :hash")
        .param("hash", codeHash)
        .query((rs, n) -> CouponRow.from(rs))
        .optional();
  }

  Optional<CouponRow> findById(UUID id) {
    return jdbc.sql("SELECT " + CouponRow.COLUMNS + " FROM promo_coupon c WHERE c.id = :id")
        .param("id", id)
        .query((rs, n) -> CouponRow.from(rs))
        .optional();
  }

  List<CouponRow> listAll(int limit) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c ORDER BY c.created_at DESC LIMIT :lim")
        .param("lim", limit)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  List<CouponRow> listSellerFunded(int limit) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c WHERE c.funding = 'SELLER'"
                + " ORDER BY c.created_at DESC LIMIT :lim")
        .param("lim", limit)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** Active coupon counts: {@code [0]} all funding, {@code [1]} seller-funded. */
  long[] activeCounts() {
    return jdbc.sql(
            "SELECT count(*) AS total,"
                + " count(*) FILTER (WHERE c.funding = 'SELLER') AS seller"
                + " FROM promo_coupon c WHERE c.status = 'ACTIVE'")
        .query((rs, n) -> new long[] {rs.getLong("total"), rs.getLong("seller")})
        .single();
  }

  /** Inserts a wallet row. Returns true when it was new, false when the user already held it. */
  boolean insertWallet(UUID couponId, long userId) {
    return jdbc.sql(
                "INSERT INTO promo_wallet (id, coupon_id, user_id) VALUES (:id, :coupon, :user)"
                    + " ON CONFLICT (coupon_id, user_id) DO NOTHING")
            .param("id", Ids.newUuidV7())
            .param("coupon", couponId)
            .param("user", userId)
            .update()
        > 0;
  }

  /** Redemptions this user already holds for the coupon, excluding released ones. */
  long usageCount(UUID couponId, long userId) {
    return jdbc.sql(
            "SELECT count(*) FROM promo_redemption"
                + " WHERE coupon_id = :coupon AND user_id = :user AND state <> 'RELEASED'")
        .param("coupon", couponId)
        .param("user", userId)
        .query(Long.class)
        .single();
  }

  void insertCoupon(UUID id, String codeHash, CouponSpec s, Instant createdAt) {
    jdbc.sql(
            "INSERT INTO promo_coupon (id, code_hash, name, funding, seller_user_id, kind, value_krw,"
                + " percent, cap_krw, min_spend_krw, starts_at, ends_at, per_user_limit, total_quota,"
                + " created_at, issuance_mode, needs_review, audience) VALUES (:id, :hash, :name,"
                + " :funding, :seller, :kind, :value, :pct, :cap, :min, :starts, :ends, :perUser,"
                + " :quota, :created, :mode, :review, :audience)")
        .param("id", id)
        .param("hash", codeHash)
        .param("name", s.name())
        .param("funding", s.funding())
        .param("seller", s.sellerUserId())
        .param("kind", s.kind())
        .param("value", s.valueKrw())
        .param("pct", s.percent())
        .param("cap", s.capKrw())
        .param("min", s.minSpendKrw())
        .param("starts", Timestamp.from(s.startsAt()))
        .param("ends", Timestamp.from(s.endsAt()))
        .param("perUser", s.perUserLimit())
        .param("quota", s.totalQuota())
        .param("created", Timestamp.from(createdAt))
        .param("mode", s.issuanceMode())
        .param("review", s.needsReview())
        .param("audience", s.audience())
        .update();
  }

  void insertTargets(UUID couponId, List<UUID> productPublicIds) {
    for (UUID product : productPublicIds) {
      jdbc.sql(
              "INSERT INTO promo_coupon_product (coupon_id, product_public_id)"
                  + " VALUES (:coupon, :p)")
          .param("coupon", couponId)
          .param("p", product)
          .update();
    }
  }

  int setStatus(UUID id, String status) {
    return jdbc.sql("UPDATE promo_coupon SET status = :status WHERE id = :id")
        .param("status", status)
        .param("id", id)
        .update();
  }

  /** Stops or resumes new issuance. Wallet coupons already held are not touched. */
  int setIssuanceOpen(UUID id, boolean open) {
    return jdbc.sql("UPDATE promo_coupon SET issuance_open = :open WHERE id = :id")
        .param("open", open)
        .param("id", id)
        .update();
  }

  List<CouponRow> listBySeller(long sellerUserId, int limit) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c WHERE c.seller_user_id = :seller"
                + " ORDER BY c.created_at DESC LIMIT :lim")
        .param("seller", sellerUserId)
        .param("lim", limit)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** Seller coupons still inside their window and status, any mode. Callers filter the mode. */
  List<CouponRow> liveForSeller(long sellerUserId, Instant now) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c WHERE c.seller_user_id = :seller AND c.status = 'ACTIVE'"
                + " AND c.starts_at <= :now AND c.ends_at > :now ORDER BY c.ends_at")
        .param("seller", sellerUserId)
        .param("now", Timestamp.from(now))
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** Live, active coupons for one 대상 (e.g. SURVEY_COMPLETE), soonest-ending first. */
  List<CouponRow> liveForAudience(String audience, Instant now) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c WHERE c.audience = :audience AND c.status = 'ACTIVE'"
                + " AND c.starts_at <= :now AND c.ends_at > :now ORDER BY c.ends_at")
        .param("audience", audience)
        .param("now", Timestamp.from(now))
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** 발급 (wallet count) and 비용 (committed discount KRW) per coupon, for the admin status table. */
  Map<UUID, long[]> issuedAndCost(List<UUID> couponIds) {
    if (couponIds.isEmpty()) {
      return Map.of();
    }
    Map<UUID, long[]> out = new HashMap<>();
    jdbc.sql(
            "SELECT c.id,"
                + " (SELECT count(*) FROM promo_wallet w WHERE w.coupon_id = c.id) AS issued,"
                + " (SELECT COALESCE(sum(r.discount_krw), 0) FROM promo_redemption r"
                + " WHERE r.coupon_id = c.id AND r.state = 'COMMITTED') AS cost"
                + " FROM promo_coupon c WHERE c.id IN (:ids)")
        .param("ids", couponIds)
        .query(
            rs -> {
              out.put(
                  rs.getObject("id", UUID.class),
                  new long[] {rs.getLong("issued"), rs.getLong("cost")});
            });
    return out;
  }

  List<CouponRow> listNeedingReview(int limit) {
    return jdbc.sql(
            "SELECT "
                + CouponRow.COLUMNS
                + " FROM promo_coupon c WHERE c.needs_review ORDER BY c.created_at DESC LIMIT :lim")
        .param("lim", limit)
        .query((rs, n) -> CouponRow.from(rs))
        .list();
  }

  /** A wallet row whose coupon has ended and was not used, marked as notified in the same step. */
  record ExpiredWallet(UUID couponId, long userId) {}

  /** Claims up to {@code limit} unnotified expired wallets. Concurrent sweeps skip locked rows. */
  List<ExpiredWallet> claimExpiredWallets(Instant now, int limit) {
    return jdbc.sql(
            "UPDATE promo_wallet w SET expiry_notified_at = :now WHERE w.id IN ("
                + " SELECT w2.id FROM promo_wallet w2 JOIN promo_coupon c ON c.id = w2.coupon_id"
                + " WHERE c.ends_at <= :now AND w2.expiry_notified_at IS NULL"
                + " AND NOT EXISTS (SELECT 1 FROM promo_redemption r"
                + "   WHERE r.coupon_id = w2.coupon_id AND r.user_id = w2.user_id"
                + "   AND r.state = 'COMMITTED')"
                + " ORDER BY c.ends_at LIMIT :lim FOR UPDATE OF w2 SKIP LOCKED)"
                + " RETURNING w.coupon_id, w.user_id")
        .param("now", Timestamp.from(now))
        .param("lim", limit)
        .query(
            (rs, n) ->
                new ExpiredWallet(rs.getObject("coupon_id", UUID.class), rs.getLong("user_id")))
        .list();
  }

  void insertRedemption(UUID couponId, long userId, UUID orderId, long discountKrw) {
    jdbc.sql(
            "INSERT INTO promo_redemption (id, coupon_id, user_id, order_id, discount_krw, state)"
                + " VALUES (:id, :coupon, :user, :order, :discount, 'RESERVED')")
        .param("id", Ids.newUuidV7())
        .param("coupon", couponId)
        .param("user", userId)
        .param("order", orderId)
        .param("discount", discountKrw)
        .update();
  }

  void incrementRedeemed(UUID couponId) {
    jdbc.sql("UPDATE promo_coupon SET redeemed_count = redeemed_count + 1 WHERE id = :id")
        .param("id", couponId)
        .update();
  }

  void commitRedemptions(UUID orderId) {
    jdbc.sql(
            "UPDATE promo_redemption SET state = 'COMMITTED' WHERE order_id = :order AND state = 'RESERVED'")
        .param("order", orderId)
        .update();
  }

  /**
   * Releases the order's redemptions and gives back the quota they held. A committed redemption is
   * restored only while its coupon is still live (ADR-MRP-1 item 3); an expired one stays consumed.
   */
  /** Coupons still reserved (not released) for an order, distinct. */
  List<UUID> reservedCouponIds(UUID orderId) {
    return jdbc.sql(
            "SELECT DISTINCT coupon_id FROM promo_redemption WHERE order_id = :order AND state <> 'RELEASED'")
        .param("order", orderId)
        .query(UUID.class)
        .list();
  }

  /** Sold-out: 7 more days on each wallet the order used, from its effective end or from now. */
  void extendWalletsForOrder(UUID orderId, Instant now) {
    jdbc.sql(
            "UPDATE promo_wallet w"
                + " SET valid_until = GREATEST(COALESCE(w.valid_until, c.ends_at), :now) + INTERVAL '7 days'"
                + " FROM promo_redemption r JOIN promo_coupon c ON c.id = r.coupon_id"
                + " WHERE r.order_id = :order AND w.coupon_id = r.coupon_id AND w.user_id = r.user_id")
        .param("order", orderId)
        .param("now", Timestamp.from(now))
        .update();
  }

  void releaseRedemptions(UUID orderId, Instant now) {
    jdbc.sql(
            "WITH released AS (UPDATE promo_redemption r SET state = 'RELEASED'"
                + " FROM promo_coupon c"
                + " WHERE c.id = r.coupon_id AND r.order_id = :order AND r.state <> 'RELEASED'"
                + "   AND (r.state = 'RESERVED' OR (c.status = 'ACTIVE' AND (c.ends_at > :now"
                + "     OR EXISTS (SELECT 1 FROM promo_wallet w WHERE w.coupon_id = c.id"
                + "       AND w.user_id = r.user_id AND w.valid_until > :now))))"
                + " RETURNING r.coupon_id)"
                + " UPDATE promo_coupon c SET redeemed_count = c.redeemed_count - r.n"
                + " FROM (SELECT coupon_id, count(*) AS n FROM released GROUP BY coupon_id) r"
                + " WHERE c.id = r.coupon_id")
        .param("order", orderId)
        .param("now", Timestamp.from(now))
        .update();
  }
}
