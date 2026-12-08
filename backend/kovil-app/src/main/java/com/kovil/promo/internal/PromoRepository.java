package com.kovil.promo.internal;

import com.kovil.shared.id.Ids;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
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
            + CouponRow.COLUMNS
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
            "INSERT INTO promo_coupon (id, code_hash, name, funding, seller_user_id, kind,"
                + " value_krw, percent, cap_krw, min_spend_krw, starts_at, ends_at, per_user_limit,"
                + " total_quota, issuance, created_at) VALUES (:id, :hash, :name, :funding,"
                + " :seller, :kind, :value, :pct, :cap, :min, :starts, :ends, :perUser, :quota,"
                + " :issuance, :created)")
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
        .param("issuance", s.issuance())
        .param("created", Timestamp.from(createdAt))
        .update();
  }

  int setStatus(UUID id, String status) {
    return jdbc.sql("UPDATE promo_coupon SET status = :status WHERE id = :id")
        .param("status", status)
        .param("id", id)
        .update();
  }

  void insertRedemption(
      UUID couponId, long userId, UUID orderId, long discountKrw, long eligibleKrw) {
    jdbc.sql(
            "INSERT INTO promo_redemption (id, coupon_id, user_id, order_id, discount_krw, state,"
                + " eligible_krw) VALUES (:id, :coupon, :user, :order, :discount, 'RESERVED',"
                + " :eligible)")
        .param("id", Ids.newUuidV7())
        .param("coupon", couponId)
        .param("user", userId)
        .param("order", orderId)
        .param("discount", discountKrw)
        .param("eligible", eligibleKrw)
        .update();
  }

  /** Seller center list: each seller coupon with issued, used, discount and order-sales totals. */
  List<SellerCouponStats> sellerCoupons(long sellerId, int limit) {
    return jdbc.sql(
            """
            SELECT c.id, c.name, c.funding, c.seller_user_id, c.kind, c.value_krw, c.percent,
                   c.cap_krw, c.min_spend_krw, c.starts_at, c.ends_at, c.per_user_limit,
                   c.total_quota, c.redeemed_count, c.status, c.issuance,
                   (SELECT count(*) FROM promo_wallet w WHERE w.coupon_id = c.id) AS issued,
                   (SELECT count(*) FROM promo_redemption r
                     WHERE r.coupon_id = c.id AND r.state = 'COMMITTED') AS used,
                   (SELECT COALESCE(sum(r.discount_krw), 0) FROM promo_redemption r
                     WHERE r.coupon_id = c.id AND r.state = 'COMMITTED') AS total_discount,
                   (SELECT COALESCE(sum(r.eligible_krw), 0) FROM promo_redemption r
                     WHERE r.coupon_id = c.id AND r.state = 'COMMITTED') AS order_sales
              FROM promo_coupon c
             WHERE c.seller_user_id = :seller AND c.funding = 'SELLER'
             ORDER BY c.created_at DESC LIMIT :lim\
            """)
        .param("seller", sellerId)
        .param("lim", limit)
        .query(
            (rs, n) ->
                new SellerCouponStats(
                    CouponRow.from(rs),
                    rs.getLong("issued"),
                    rs.getLong("used"),
                    rs.getLong("total_discount"),
                    rs.getLong("order_sales")))
        .list();
  }

  /** Stops a seller's own active coupon. New issuance only; issued coupons keep working. */
  int stopSellerCoupon(UUID id, long sellerId) {
    return jdbc.sql(
            "UPDATE promo_coupon SET status = 'STOPPED'"
                + " WHERE id = :id AND seller_user_id = :seller AND funding = 'SELLER'"
                + " AND status = 'ACTIVE'")
        .param("id", id)
        .param("seller", sellerId)
        .update();
  }

  record SellerCouponStats(
      CouponRow coupon, long issued, long used, long totalDiscountKrw, long orderSalesKrw) {}

  void incrementRedeemed(UUID couponId) {
    jdbc.sql("UPDATE promo_coupon SET redeemed_count = redeemed_count + 1 WHERE id = :id")
        .param("id", couponId)
        .update();
  }

  void commitRedemptions(UUID orderId) {
    jdbc.sql(
            "UPDATE promo_redemption SET state = 'COMMITTED' WHERE order_id = :order AND state ="
                + " 'RESERVED'")
        .param("order", orderId)
        .update();
  }

  /**
   * Releases the order's redemptions and gives back the quota they held. A committed redemption is
   * restored only while its coupon is still live (ADR-MRP-1 item 3); an expired one stays consumed.
   */
  void releaseRedemptions(UUID orderId, Instant now) {
    jdbc.sql(
            "WITH released AS (UPDATE promo_redemption r SET state = 'RELEASED'"
                + " FROM promo_coupon c"
                + " WHERE c.id = r.coupon_id AND r.order_id = :order AND r.state <> 'RELEASED'"
                + "   AND (r.state = 'RESERVED' OR (c.ends_at > :now AND c.status <> 'PAUSED'))"
                + " RETURNING r.coupon_id)"
                + " UPDATE promo_coupon c SET redeemed_count = c.redeemed_count - r.n"
                + " FROM (SELECT coupon_id, count(*) AS n FROM released GROUP BY coupon_id) r"
                + " WHERE c.id = r.coupon_id")
        .param("order", orderId)
        .param("now", Timestamp.from(now))
        .update();
  }
}
