package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.ReportReason;
import com.kovil.review.api.ReviewDtos.ReportRequest;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Helpful votes and abuse reports. Uniqueness is enforced by the database, not by checks. */
@Repository
class ReviewEngagementRepository {

  record ReportRow(
      long id,
      UUID publicId,
      long reviewId,
      ReportReason reason,
      String detail,
      ReportStatus status,
      Instant createdAt) {}

  private static final String REPORT_COLUMNS =
      "id, public_id, review_id, reason, detail, status, created_at";

  private final JdbcClient jdbc;

  ReviewEngagementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** True when the vote is new. */
  boolean insertVote(long reviewId, long userId) {
    return jdbc.sql(
                "INSERT INTO review_vote (review_id, user_id) VALUES (:rid, :uid)"
                    + " ON CONFLICT DO NOTHING")
            .param("rid", reviewId)
            .param("uid", userId)
            .update()
        == 1;
  }

  /** True when a vote was removed. */
  boolean deleteVote(long reviewId, long userId) {
    return jdbc.sql("DELETE FROM review_vote WHERE review_id = :rid AND user_id = :uid")
            .param("rid", reviewId)
            .param("uid", userId)
            .update()
        == 1;
  }

  /** True when the report is new for this reporter. */
  boolean insertReport(UUID publicId, long reviewId, long reporterId, ReportRequest r) {
    return jdbc.sql(
                """
                INSERT INTO review_report (public_id, review_id, reporter_id, reason, detail)
                VALUES (:pid, :rid, :uid, :reason, :detail)
                ON CONFLICT (review_id, reporter_id) DO NOTHING\
                """)
            .param("pid", publicId)
            .param("rid", reviewId)
            .param("uid", reporterId)
            .param("reason", r.reason().name())
            .param("detail", r.detail())
            .update()
        == 1;
  }

  Optional<ReportRow> lockReport(UUID publicId) {
    return jdbc.sql(
            "SELECT " + REPORT_COLUMNS + " FROM review_report WHERE public_id = :pid FOR UPDATE")
        .param("pid", publicId)
        .query(ReviewEngagementRepository::mapReport)
        .optional();
  }

  /** Keyset page of OPEN reports, oldest first, so the queue drains in order. */
  List<ReportRow> listOpen(long afterId, int limit) {
    return jdbc.sql(
            "SELECT "
                + REPORT_COLUMNS
                + " FROM review_report WHERE status = 'OPEN' AND id > :after"
                + " ORDER BY id LIMIT :limit")
        .param("after", afterId)
        .param("limit", limit)
        .query(ReviewEngagementRepository::mapReport)
        .list();
  }

  void resolve(long reportId, ReportStatus status, long staffId) {
    jdbc.sql(
            "UPDATE review_report SET status = :status, resolved_by = :staff,"
                + " resolved_at = now() WHERE id = :id")
        .param("status", status.name())
        .param("staff", staffId)
        .param("id", reportId)
        .update();
  }

  private static ReportRow mapReport(ResultSet rs, int n) throws SQLException {
    return new ReportRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getLong("review_id"),
        ReportReason.valueOf(rs.getString("reason")),
        rs.getString("detail"),
        ReportStatus.valueOf(rs.getString("status")),
        rs.getTimestamp("created_at").toInstant());
  }
}
