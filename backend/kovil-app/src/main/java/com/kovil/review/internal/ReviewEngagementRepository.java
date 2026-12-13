package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.AppealView;
import com.kovil.review.api.ReviewDtos.ReportReason;
import com.kovil.review.api.ReviewDtos.ReportRequest;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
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

  /** Locks every OPEN report on the review, so one decision closes them together. */
  List<ReportRow> lockOpenForReview(long reviewId) {
    return jdbc.sql(
            "SELECT "
                + REPORT_COLUMNS
                + " FROM review_report WHERE review_id = :rid AND status = 'OPEN' FOR UPDATE")
        .param("rid", reviewId)
        .query(ReviewEngagementRepository::mapReport)
        .list();
  }

  /** staffId is null for a system decision (hold expiry). */
  void resolveOpenForReview(long reviewId, ReportStatus status, Long staffId) {
    jdbc.sql(
            "UPDATE review_report SET status = :status, resolved_by = :staff,"
                + " resolved_at = now() WHERE review_id = :rid AND status = 'OPEN'")
        .param("status", status.name())
        .param("staff", staffId, Types.BIGINT)
        .param("rid", reviewId)
        .update();
  }

  /** True when the appeal is new. One appeal per review. */
  boolean insertAppeal(UUID publicId, long reviewId, long authorId, String body) {
    return jdbc.sql(
                "INSERT INTO review_appeal (public_id, review_id, author_id, body)"
                    + " VALUES (:pid, :rid, :uid, :body) ON CONFLICT (review_id) DO NOTHING")
            .param("pid", publicId)
            .param("rid", reviewId)
            .param("uid", authorId)
            .param("body", body)
            .update()
        == 1;
  }

  Map<Long, AppealView> appealsFor(List<Long> reviewIds) {
    if (reviewIds.isEmpty()) {
      return Map.of();
    }
    return jdbc
        .sql("SELECT review_id, body, created_at FROM review_appeal WHERE review_id IN (:ids)")
        .param("ids", reviewIds)
        .query(
            (rs, n) ->
                Map.entry(
                    rs.getLong("review_id"),
                    new AppealView(
                        rs.getString("body"), rs.getTimestamp("created_at").toInstant())))
        .list()
        .stream()
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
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
