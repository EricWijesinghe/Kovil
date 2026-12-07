package com.kovil.trust.internal;

import com.kovil.trust.api.TrustDtos.RightsBasis;
import com.kovil.trust.api.TrustDtos.TakedownNotice;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** trust_takedown and trust_counter_notice access. */
@Repository
class TrustTakedownRepository {

  /** One notice with the product it targets and that product's seller. */
  record TakedownRow(
      UUID id,
      TakedownStatus status,
      RightsBasis rightsBasis,
      long productId,
      UUID productPublicId,
      long sellerId,
      Instant createdAt,
      Instant restoreAfter) {}

  private static final String SELECT =
      """
      SELECT t.id, t.status, t.rights_basis, t.product_id, p.public_id AS product_public_id,
             p.seller_id, t.created_at, t.restore_after
      FROM trust_takedown t
      JOIN products p ON p.id = t.product_id
      """;

  private final JdbcClient jdbc;

  TrustTakedownRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, TakedownNotice notice, long productId, Instant now) {
    jdbc.sql(
            """
            INSERT INTO trust_takedown (id, claimant_name, claimant_email, rights_basis, work_ref,
                                        product_id, good_faith_attested, created_at, updated_at)
            VALUES (:id, :name, :email, :basis, :work, :product, :good, :now, :now)
            """)
        .param("id", id)
        .param("name", notice.claimantName())
        .param("email", notice.claimantEmail())
        .param("basis", notice.rightsBasis().name())
        .param("work", notice.workRef())
        .param("product", productId)
        .param("good", notice.goodFaithAttested())
        .param("now", Timestamp.from(now))
        .update();
  }

  List<TakedownRow> queue(TakedownStatus status, int limit) {
    return jdbc.sql(
            SELECT
                + """
                WHERE (CAST(:status AS TEXT) IS NULL OR t.status = :status)
                ORDER BY t.created_at, t.id LIMIT :limit
                """)
        .param("status", status == null ? null : status.name())
        .param("limit", limit)
        .query(TrustTakedownRepository::map)
        .list();
  }

  Optional<TakedownRow> lock(UUID id) {
    return jdbc.sql(SELECT + " WHERE t.id = :id FOR UPDATE OF t")
        .param("id", id)
        .query(TrustTakedownRepository::map)
        .optional();
  }

  /** Sets status and any timestamps that are provided; null keeps the stored value. */
  void update(
      UUID id,
      TakedownStatus status,
      Instant removedAt,
      Instant restoreAfter,
      long decidedBy,
      Instant now) {
    jdbc.sql(
            """
            UPDATE trust_takedown
            SET status = :status, removed_at = COALESCE(:removed, removed_at),
                restore_after = COALESCE(:restore, restore_after), decided_by = :by,
                updated_at = :now
            WHERE id = :id
            """)
        .param("status", status.name())
        .param("removed", ts(removedAt))
        .param("restore", ts(restoreAfter))
        .param("by", decidedBy)
        .param("now", Timestamp.from(now))
        .param("id", id)
        .update();
  }

  void insertCounterNotice(UUID takedownId, long uploaderId, String statement, Instant now) {
    jdbc.sql(
            """
            INSERT INTO trust_counter_notice (takedown_id, uploader_id, statement,
                                              consent_jurisdiction, created_at)
            VALUES (:id, :uploader, :statement, TRUE, :now)
            """)
        .param("id", takedownId)
        .param("uploader", uploaderId)
        .param("statement", statement)
        .param("now", Timestamp.from(now))
        .update();
  }

  private static Timestamp ts(Instant instant) {
    return instant == null ? null : Timestamp.from(instant);
  }

  private static TakedownRow map(ResultSet rs, int n) throws SQLException {
    Timestamp restore = rs.getTimestamp("restore_after");
    return new TakedownRow(
        rs.getObject("id", UUID.class),
        TakedownStatus.valueOf(rs.getString("status")),
        RightsBasis.valueOf(rs.getString("rights_basis")),
        rs.getLong("product_id"),
        rs.getObject("product_public_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getTimestamp("created_at").toInstant(),
        restore == null ? null : restore.toInstant());
  }
}
