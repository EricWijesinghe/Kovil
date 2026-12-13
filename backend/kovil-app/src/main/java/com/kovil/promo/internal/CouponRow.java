package com.kovil.promo.internal;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** One promo_coupon row. Column list is {@link #COLUMNS}; keep the two in step. */
record CouponRow(
    UUID id,
    String name,
    String funding,
    Long sellerUserId,
    String kind,
    Long valueKrw,
    Integer percent,
    Long capKrw,
    long minSpendKrw,
    Instant startsAt,
    Instant endsAt,
    int perUserLimit,
    Integer totalQuota,
    int redeemedCount,
    String status,
    String issuanceMode,
    boolean issuanceOpen,
    boolean needsReview,
    List<UUID> targetProductIds,
    String audience) {

  /** Rows built before 대상 existed (tests, seller coupons) are for everyone. */
  CouponRow(
      UUID id,
      String name,
      String funding,
      Long sellerUserId,
      String kind,
      Long valueKrw,
      Integer percent,
      Long capKrw,
      long minSpendKrw,
      Instant startsAt,
      Instant endsAt,
      int perUserLimit,
      Integer totalQuota,
      int redeemedCount,
      String status,
      String issuanceMode,
      boolean issuanceOpen,
      boolean needsReview,
      List<UUID> targetProductIds) {
    this(
        id,
        name,
        funding,
        sellerUserId,
        kind,
        valueKrw,
        percent,
        capKrw,
        minSpendKrw,
        startsAt,
        endsAt,
        perUserLimit,
        totalQuota,
        redeemedCount,
        status,
        issuanceMode,
        issuanceOpen,
        needsReview,
        targetProductIds,
        "ALL");
  }

  static final String COLUMNS = columns("c.ends_at");

  /** Column list with {@code endsAt} as the effective end (wallet extensions may push it later). */
  static String columns(String endsAt) {
    return "c.id, c.name, c.funding, c.seller_user_id, c.kind, c.value_krw, c.percent, c.cap_krw,"
        + " c.min_spend_krw, c.starts_at, "
        + endsAt
        + " AS ends_at, c.per_user_limit, c.total_quota,"
        + " c.redeemed_count, c.status, c.issuance_mode, c.issuance_open, c.needs_review,"
        + " c.audience,"
        + " ARRAY(SELECT t.product_public_id FROM promo_coupon_product t"
        + " WHERE t.coupon_id = c.id) AS target_products";
  }

  static CouponRow from(ResultSet rs) throws SQLException {
    return new CouponRow(
        rs.getObject("id", UUID.class),
        rs.getString("name"),
        rs.getString("funding"),
        rs.getObject("seller_user_id", Long.class),
        rs.getString("kind"),
        rs.getObject("value_krw", Long.class),
        rs.getObject("percent", Integer.class),
        rs.getObject("cap_krw", Long.class),
        rs.getLong("min_spend_krw"),
        rs.getTimestamp("starts_at").toInstant(),
        rs.getTimestamp("ends_at").toInstant(),
        rs.getInt("per_user_limit"),
        rs.getObject("total_quota", Integer.class),
        rs.getInt("redeemed_count"),
        rs.getString("status"),
        rs.getString("issuance_mode"),
        rs.getBoolean("issuance_open"),
        rs.getBoolean("needs_review"),
        targets(rs.getArray("target_products")),
        rs.getString("audience"));
  }

  private static List<UUID> targets(Array array) throws SQLException {
    Object[] ids = (Object[]) array.getArray();
    return Arrays.stream(ids).map(id -> UUID.fromString(id.toString())).toList();
  }

  boolean platformFunded() {
    return "PLATFORM".equals(funding);
  }
}
