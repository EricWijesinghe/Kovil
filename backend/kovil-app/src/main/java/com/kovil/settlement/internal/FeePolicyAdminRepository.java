package com.kovil.settlement.internal;

import com.kovil.settlement.api.FeePolicyDtos.FeeVersionView;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeView;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FeePolicyAdminRepository {

  private final JdbcClient jdbc;

  FeePolicyAdminRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Serialises fee-rate changes so the pending-change check and the insert cannot race. */
  void lockFeeDomain() {
    jdbc.sql("SELECT pg_advisory_xact_lock(hashtext('fee_policy_admin'))").query().listOfRows();
  }

  List<FeeVersionView> commissionHistory() {
    return jdbc.sql(
            """
            SELECT p.id, p.category_id, c.slug, p.version, p.rate_bp, p.pg_pass_through_bp,
                   p.effective_from, p.effective_from > now() AS pending, p.changed_by, p.changed_at
              FROM fee_policy p
              LEFT JOIN categories c ON c.id = p.category_id
             ORDER BY p.category_id NULLS FIRST, p.effective_from DESC, p.version DESC""")
        .query(
            (rs, n) ->
                new FeeVersionView(
                    rs.getObject("id", UUID.class),
                    rs.getObject("category_id", Long.class),
                    rs.getString("slug"),
                    rs.getInt("version"),
                    rs.getInt("rate_bp"),
                    rs.getInt("pg_pass_through_bp"),
                    rs.getTimestamp("effective_from").toInstant(),
                    rs.getBoolean("pending"),
                    rs.getObject("changed_by", Long.class),
                    toInstant(rs.getTimestamp("changed_at"))))
        .list();
  }

  boolean categoryExists(long categoryId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM categories WHERE id = :id)")
        .param("id", categoryId)
        .query(Boolean.class)
        .single();
  }

  boolean commissionPending(Long categoryId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM fee_policy
                            WHERE category_id IS NOT DISTINCT FROM :cat AND effective_from > now())""")
        .param("cat", categoryId, Types.BIGINT)
        .query(Boolean.class)
        .single();
  }

  int nextCommissionVersion(Long categoryId) {
    return jdbc.sql(
            "SELECT COALESCE(MAX(version), 0) + 1 FROM fee_policy WHERE category_id IS NOT DISTINCT FROM :cat")
        .param("cat", categoryId, Types.BIGINT)
        .query(Integer.class)
        .single();
  }

  void insertCommission(
      UUID id,
      int version,
      Long categoryId,
      int rateBp,
      int pgPassThroughBp,
      Instant effectiveFrom,
      long changedBy,
      Instant changedAt) {
    jdbc.sql(
            """
            INSERT INTO fee_policy (id, version, category_id, rate_bp, pg_pass_through_bp,
                                    effective_from, changed_by, changed_at)
            VALUES (:id, :version, :cat, :rate, :pg, :at, :by, :changedAt)""")
        .param("id", id)
        .param("version", version)
        .param("cat", categoryId, Types.BIGINT)
        .param("rate", rateBp)
        .param("pg", pgPassThroughBp)
        .param("at", Timestamp.from(effectiveFrom))
        .param("by", changedBy)
        .param("changedAt", Timestamp.from(changedAt))
        .update();
  }

  /** Sellers with products in the category, or every seller with products when it is null. */
  List<Long> sellersAffected(Long categoryId) {
    return jdbc.sql(
            """
            SELECT DISTINCT seller_id FROM products
             WHERE :cat::BIGINT IS NULL OR category_id = :cat::BIGINT
             ORDER BY seller_id""")
        .param("cat", categoryId, Types.BIGINT)
        .query(Long.class)
        .list();
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }

  List<PaymentFeeView> paymentHistory() {
    return jdbc.sql(
            """
            SELECT id, method, version, rate_bp, effective_from, effective_from > now() AS pending,
                   changed_by, changed_at
              FROM payment_method_fee_policy
             ORDER BY method, effective_from DESC, version DESC""")
        .query(
            (rs, n) ->
                new PaymentFeeView(
                    rs.getObject("id", UUID.class),
                    rs.getString("method"),
                    rs.getInt("version"),
                    rs.getInt("rate_bp"),
                    rs.getTimestamp("effective_from").toInstant(),
                    rs.getBoolean("pending"),
                    rs.getObject("changed_by", Long.class),
                    toInstant(rs.getTimestamp("changed_at"))))
        .list();
  }

  boolean paymentPending(String method) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM payment_method_fee_policy
                            WHERE method = :m AND effective_from > now())""")
        .param("m", method)
        .query(Boolean.class)
        .single();
  }

  Optional<Integer> currentPaymentBp(String method, Instant at) {
    return jdbc.sql(
            """
            SELECT rate_bp FROM payment_method_fee_policy
             WHERE method = :m AND effective_from <= :at
             ORDER BY effective_from DESC, version DESC
             LIMIT 1""")
        .param("m", method)
        .param("at", Timestamp.from(at))
        .query(Integer.class)
        .optional();
  }

  int nextPaymentVersion(String method) {
    return jdbc.sql(
            "SELECT COALESCE(MAX(version), 0) + 1 FROM payment_method_fee_policy WHERE method = :m")
        .param("m", method)
        .query(Integer.class)
        .single();
  }

  void insertPayment(
      UUID id,
      int version,
      String method,
      int rateBp,
      Instant effectiveFrom,
      long changedBy,
      Instant changedAt) {
    jdbc.sql(
            """
            INSERT INTO payment_method_fee_policy (id, version, method, rate_bp, effective_from,
                                                   changed_by, changed_at)
            VALUES (:id, :version, :m, :rate, :at, :by, :changedAt)""")
        .param("id", id)
        .param("version", version)
        .param("m", method)
        .param("rate", rateBp)
        .param("at", Timestamp.from(effectiveFrom))
        .param("by", changedBy)
        .param("changedAt", Timestamp.from(changedAt))
        .update();
  }
}
