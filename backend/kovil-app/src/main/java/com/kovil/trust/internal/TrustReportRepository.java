package com.kovil.trust.internal;

import com.kovil.trust.api.TrustDtos.ReportStatus;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustReason;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** trust_report access. Every read exposes public ids, never internal keys. */
@Repository
class TrustReportRepository {

  /** Subject ids resolved for an action. sellerId is set only for PRODUCT reports. */
  record ReportRow(
      UUID id,
      long reporterId,
      SubjectType subjectType,
      UUID targetPublicId,
      Long productId,
      Long targetUserId,
      Long sellerId,
      TrustReason reason,
      ReportStatus status,
      Instant createdAt) {}

  private static final String SELECT =
      """
      SELECT r.id, r.reporter_id, r.subject_type, r.product_id, r.target_user_id, r.reason,
             r.status, r.created_at, p.seller_id,
             COALESCE(p.public_id, u.public_id) AS target_public_id
      FROM trust_report r
      LEFT JOIN products p ON p.id = r.product_id
      LEFT JOIN users u ON u.id = r.target_user_id
      """;

  private final JdbcClient jdbc;

  TrustReportRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(
      UUID id,
      long reporterId,
      SubjectType subject,
      Long productId,
      Long userId,
      TrustReason reason,
      String detail,
      Instant now) {
    jdbc.sql(
            """
            INSERT INTO trust_report (id, reporter_id, subject_type, product_id, target_user_id,
                                      reason, detail, created_at)
            VALUES (:id, :reporter, :subject, :product, :user, :reason, :detail, :now)
            """)
        .param("id", id)
        .param("reporter", reporterId)
        .param("subject", subject.name())
        .param("product", productId)
        .param("user", userId)
        .param("reason", reason.name())
        .param("detail", detail)
        .param("now", Timestamp.from(now))
        .update();
  }

  boolean openExists(long reporterId, SubjectType subject, Long productId, Long userId) {
    Long count =
        jdbc.sql(
                """
                SELECT COUNT(*) FROM trust_report
                WHERE reporter_id = :reporter AND status = 'OPEN' AND subject_type = :subject
                  AND product_id IS NOT DISTINCT FROM :product
                  AND target_user_id IS NOT DISTINCT FROM :user
                """)
            .param("reporter", reporterId)
            .param("subject", subject.name())
            .param("product", productId)
            .param("user", userId)
            .query(Long.class)
            .single();
    return count > 0;
  }

  List<ReportRow> openQueue(int limit) {
    return jdbc.sql(SELECT + " WHERE r.status = 'OPEN' ORDER BY r.created_at, r.id LIMIT :limit")
        .param("limit", limit)
        .query(TrustReportRepository::map)
        .list();
  }

  Optional<ReportRow> lock(UUID id) {
    return jdbc.sql(SELECT + " WHERE r.id = :id FOR UPDATE OF r")
        .param("id", id)
        .query(TrustReportRepository::map)
        .optional();
  }

  void resolve(UUID id, ReportStatus status, long decidedBy, Instant now) {
    jdbc.sql(
            """
            UPDATE trust_report SET status = :status, decided_by = :by, decided_at = :now
            WHERE id = :id
            """)
        .param("status", status.name())
        .param("by", decidedBy)
        .param("now", Timestamp.from(now))
        .param("id", id)
        .update();
  }

  private static ReportRow map(ResultSet rs, int n) throws SQLException {
    return new ReportRow(
        rs.getObject("id", UUID.class),
        rs.getLong("reporter_id"),
        SubjectType.valueOf(rs.getString("subject_type")),
        rs.getObject("target_public_id", UUID.class),
        getLong(rs, "product_id"),
        getLong(rs, "target_user_id"),
        getLong(rs, "seller_id"),
        TrustReason.valueOf(rs.getString("reason")),
        ReportStatus.valueOf(rs.getString("status")),
        rs.getTimestamp("created_at").toInstant());
  }

  private static Long getLong(ResultSet rs, String column) throws SQLException {
    long value = rs.getLong(column);
    return rs.wasNull() ? null : value;
  }
}
