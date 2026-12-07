package com.kovil.promo.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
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
    String status) {

  static final String COLUMNS =
      "c.id, c.name, c.funding, c.seller_user_id, c.kind, c.value_krw, c.percent, c.cap_krw,"
          + " c.min_spend_krw, c.starts_at, c.ends_at, c.per_user_limit, c.total_quota,"
          + " c.redeemed_count, c.status";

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
        rs.getObject("starts_at", Instant.class),
        rs.getObject("ends_at", Instant.class),
        rs.getInt("per_user_limit"),
        rs.getObject("total_quota", Integer.class),
        rs.getInt("redeemed_count"),
        rs.getString("status"));
  }

  boolean platformFunded() {
    return "PLATFORM".equals(funding);
  }
}
