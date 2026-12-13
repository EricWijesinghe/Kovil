package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos;
import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.shared.crypto.BodyMetricCipher;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One review joined to its product. Mapped by hand: nullable columns and enum text need it. */
record ReviewRow(
    long id,
    UUID publicId,
    UUID productPublicId,
    long productId,
    UUID orderId,
    long userId,
    int rating,
    FitFeedback fit,
    Integer heightCm,
    Integer weightKg,
    String title,
    String body,
    ReviewStatus status,
    int helpfulCount,
    String sellerReply,
    Instant sellerReplyAt,
    Instant createdAt,
    Instant updatedAt,
    String usualSize,
    boolean pointsRewarded,
    Instant holdUntil) {

  static final String COLUMNS =
      "r.id, r.public_id, p.public_id AS product_public_id, r.product_id, r.user_id, r.rating,"
          + " r.order_id, r.fit, r.height_enc, r.weight_enc, r.title, r.body, r.status, r.helpful_count,"
          + " r.seller_reply, r.seller_reply_at, r.created_at, r.updated_at,"
          + " r.usual_size, r.points_rewarded, r.hold_until";

  static final String FROM = " FROM review r JOIN products p ON p.id = r.product_id";

  static ReviewRow map(ResultSet rs, int rowNum, BodyMetricCipher metrics) throws SQLException {
    String fit = rs.getString("fit");
    return new ReviewRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getObject("product_public_id", UUID.class),
        rs.getLong("product_id"),
        rs.getObject("order_id", UUID.class),
        rs.getLong("user_id"),
        rs.getInt("rating"),
        fit == null ? null : FitFeedback.valueOf(fit),
        metrics.open(rs.getBytes("height_enc")),
        metrics.open(rs.getBytes("weight_enc")),
        rs.getString("title"),
        rs.getString("body"),
        ReviewStatus.valueOf(rs.getString("status")),
        rs.getInt("helpful_count"),
        rs.getString("seller_reply"),
        instant(rs, "seller_reply_at"),
        instant(rs, "created_at"),
        instant(rs, "updated_at"),
        rs.getString("usual_size"),
        rs.getBoolean("points_rewarded"),
        instant(rs, "hold_until"));
  }

  ReviewView toView(List<String> mediaKeys, List<ReviewDtos.ReviewPhoto> photos) {
    return new ReviewView(
        publicId,
        productPublicId,
        rating,
        fit,
        heightCm,
        weightKg,
        title,
        body,
        mediaKeys,
        status,
        helpfulCount,
        sellerReply,
        sellerReplyAt,
        createdAt,
        updatedAt,
        usualSize,
        pointsRewarded,
        photos);
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
