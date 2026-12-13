package com.kovil.trust.internal;

import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SubjectType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** trust_sanction and trust_appeal access. */
@Repository
class TrustSanctionRepository {

  /** One sanction with the public id of its subject (product for PRODUCT, account for USER). */
  record SanctionRow(
      UUID id,
      SubjectType subjectType,
      long subjectUserId,
      Long productId,
      UUID targetPublicId,
      SanctionKind kind,
      String status,
      Instant startsAt,
      Instant expiresAt,
      UUID takedownId) {}

  /** One appeal and the sanction and account it belongs to. */
  record AppealRow(UUID id, UUID sanctionId, long appellantId, String status, Instant createdAt) {}

  private static final String SANCTION_SELECT =
      """
      SELECT s.id, s.subject_type, s.subject_user_id, s.product_id, s.kind, s.status, s.starts_at,
             s.expires_at, s.takedown_id,
             CASE WHEN s.subject_type = 'PRODUCT' THEN p.public_id ELSE u.public_id END AS target_public_id
      FROM trust_sanction s
      JOIN users u ON u.id = s.subject_user_id
      LEFT JOIN products p ON p.id = s.product_id
      """;

  private final JdbcClient jdbc;

  TrustSanctionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, NewSanction sanction, long createdBy, Instant now) {
    jdbc.sql(
            """
            INSERT INTO trust_sanction (id, subject_type, subject_user_id, product_id, kind, reason,
                                        report_id, takedown_id, starts_at, expires_at, created_by,
                                        created_at)
            VALUES (:id, :type, :owner, :product, :kind, :reason, :report, :takedown, :now,
                    :expires, :by, :now)
            """)
        .param("id", id)
        .param("type", sanction.subjectType().name())
        .param("owner", sanction.subjectUserId())
        .param("product", sanction.productId())
        .param("kind", sanction.kind().name())
        .param("reason", sanction.reason())
        .param("report", sanction.reportId())
        .param("takedown", sanction.takedownId())
        .param("now", Timestamp.from(now))
        .param("expires", ts(sanction.expiresAt()))
        .param("by", createdBy)
        .update();
  }

  Optional<SanctionRow> lock(UUID id) {
    return jdbc.sql(SANCTION_SELECT + " WHERE s.id = :id FOR UPDATE OF s")
        .param("id", id)
        .query(TrustSanctionRepository::mapSanction)
        .optional();
  }

  List<SanctionRow> activeByTakedown(UUID takedownId) {
    return jdbc.sql(
            SANCTION_SELECT + " WHERE s.takedown_id = :t AND s.status = 'ACTIVE' FOR UPDATE OF s")
        .param("t", takedownId)
        .query(TrustSanctionRepository::mapSanction)
        .list();
  }

  void lift(UUID id, long liftedBy, Instant now) {
    jdbc.sql(
            """
            UPDATE trust_sanction SET status = 'LIFTED', lifted_by = :by, lifted_at = :now
            WHERE id = :id
            """)
        .param("by", liftedBy)
        .param("now", Timestamp.from(now))
        .param("id", id)
        .update();
  }

  /** True when the account has an in-force sanction of one of the kinds (subject USER). */
  boolean accountActive(long userId, List<SanctionKind> kinds, Instant now) {
    return count(
            "subject_type = 'USER' AND subject_user_id = :subject", "subject", userId, kinds, now)
        > 0;
  }

  /** Latest expiry among in-force sanctions of one kind on a user; empty when none is in force. */
  Optional<Instant> latestActiveExpiry(long userId, SanctionKind kind, Instant now) {
    return jdbc.sql(
            """
            SELECT MAX(expires_at) FROM trust_sanction
            WHERE status = 'ACTIVE' AND subject_type = 'USER' AND subject_user_id = :subject
              AND kind = :kind AND expires_at > :now
            """)
        .param("subject", userId)
        .param("kind", kind.name())
        .param("now", Timestamp.from(now))
        .query(Timestamp.class)
        .optional()
        .map(Timestamp::toInstant);
  }

  /** True when the product has an in-force sanction of one of the kinds (subject PRODUCT). */
  boolean productActive(long productId, List<SanctionKind> kinds, Instant now) {
    return count(
            "subject_type = 'PRODUCT' AND product_id = :subject", "subject", productId, kinds, now)
        > 0;
  }

  private long count(
      String subjectSql, String param, long value, List<SanctionKind> kinds, Instant now) {
    return jdbc.sql(
            """
            SELECT COUNT(*) FROM trust_sanction
            WHERE status = 'ACTIVE' AND kind IN (:kinds) AND (expires_at IS NULL OR expires_at > :now)
              AND %s
            """
                .formatted(subjectSql))
        .param("kinds", kinds.stream().map(Enum::name).toList())
        .param("now", Timestamp.from(now))
        .param(param, value)
        .query(Long.class)
        .single();
  }

  void insertAppeal(UUID id, UUID sanctionId, long appellantId, String body, Instant now) {
    jdbc.sql(
            """
            INSERT INTO trust_appeal (id, sanction_id, appellant_id, body, created_at)
            VALUES (:id, :sanction, :appellant, :body, :now)
            """)
        .param("id", id)
        .param("sanction", sanctionId)
        .param("appellant", appellantId)
        .param("body", body)
        .param("now", Timestamp.from(now))
        .update();
  }

  boolean appealExists(UUID sanctionId) {
    return jdbc.sql("SELECT COUNT(*) FROM trust_appeal WHERE sanction_id = :s")
            .param("s", sanctionId)
            .query(Long.class)
            .single()
        > 0;
  }

  Optional<AppealRow> lockAppeal(UUID id) {
    return jdbc.sql(
            """
            SELECT id, sanction_id, appellant_id, status, created_at FROM trust_appeal
            WHERE id = :id FOR UPDATE
            """)
        .param("id", id)
        .query(TrustSanctionRepository::mapAppeal)
        .optional();
  }

  void decideAppeal(UUID id, String status, long decidedBy, Instant now) {
    jdbc.sql(
            """
            UPDATE trust_appeal SET status = :status, decided_by = :by, decided_at = :now
            WHERE id = :id
            """)
        .param("status", status)
        .param("by", decidedBy)
        .param("now", Timestamp.from(now))
        .param("id", id)
        .update();
  }

  private static Timestamp ts(Instant instant) {
    return instant == null ? null : Timestamp.from(instant);
  }

  private static SanctionRow mapSanction(ResultSet rs, int n) throws SQLException {
    return new SanctionRow(
        rs.getObject("id", UUID.class),
        SubjectType.valueOf(rs.getString("subject_type")),
        rs.getLong("subject_user_id"),
        rs.getObject("product_id", Long.class),
        rs.getObject("target_public_id", UUID.class),
        SanctionKind.valueOf(rs.getString("kind")),
        rs.getString("status"),
        rs.getTimestamp("starts_at").toInstant(),
        instant(rs, "expires_at"),
        rs.getObject("takedown_id", UUID.class));
  }

  private static AppealRow mapAppeal(ResultSet rs, int n) throws SQLException {
    return new AppealRow(
        rs.getObject("id", UUID.class),
        rs.getObject("sanction_id", UUID.class),
        rs.getLong("appellant_id"),
        rs.getString("status"),
        rs.getTimestamp("created_at").toInstant());
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp value = rs.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}
