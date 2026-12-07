package com.kovil.qna.internal;

import com.kovil.qna.api.QnaDtos.QuestionStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/** One product question joined with its product (public id, title, seller). */
record QnaRow(
    long id,
    UUID publicId,
    UUID productPublicId,
    String productTitle,
    long sellerId,
    long askerId,
    boolean secret,
    String body,
    QuestionStatus status,
    String answer,
    Instant answeredAt,
    Instant createdAt) {

  static final String COLUMNS =
      "q.id, q.public_id, q.is_secret, q.body, q.status, q.answer, q.answered_at, q.created_at,"
          + " q.asker_id, p.public_id AS product_public_id, p.title AS product_title,"
          + " p.seller_id";
  static final String FROM = " FROM product_question q JOIN products p ON p.id = q.product_id";

  static QnaRow map(ResultSet rs, int rowNum) throws SQLException {
    return new QnaRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getObject("product_public_id", UUID.class),
        rs.getString("product_title"),
        rs.getLong("seller_id"),
        rs.getLong("asker_id"),
        rs.getBoolean("is_secret"),
        rs.getString("body"),
        QuestionStatus.valueOf(rs.getString("status")),
        rs.getString("answer"),
        instant(rs, "answered_at"),
        instant(rs, "created_at"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
