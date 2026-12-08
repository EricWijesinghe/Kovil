package com.kovil.settlement.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class PayoutRepository {

  private static final String SELECT =
      "SELECT p.id, p.seller_id, sp.public_id AS seller_public_id, p.amount_krw, p.status,"
          + " p.proposed_by, p.approved_by, p.proposed_at, p.decided_at FROM payout p"
          + " JOIN seller_profiles sp ON sp.user_id = p.seller_id";

  private final JdbcClient jdbc;

  PayoutRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(
      UUID id, long sellerId, long amountKrw, long proposedBy, UUID batchId, UUID journalId) {
    jdbc.sql(
            """
            INSERT INTO payout (id, seller_id, amount_krw, status, proposed_by, batch_id, journal_id)
            VALUES (:id, :s, :a, 'PROPOSED', :by, :batch, :j)""")
        .param("id", id)
        .param("s", sellerId)
        .param("a", amountKrw)
        .param("by", proposedBy)
        .param("batch", batchId)
        .param("j", journalId)
        .update();
  }

  Optional<PayoutRow> lock(UUID id) {
    return jdbc.sql(SELECT + " WHERE p.id = :id FOR UPDATE OF p")
        .param("id", id)
        .query(PayoutRepository::map)
        .optional();
  }

  Optional<PayoutRow> find(UUID id) {
    return jdbc.sql(SELECT + " WHERE p.id = :id")
        .param("id", id)
        .query(PayoutRepository::map)
        .optional();
  }

  void setDecision(UUID id, String status, Long approvedBy, Instant at) {
    jdbc.sql(
            "UPDATE payout SET status = :st, approved_by = COALESCE(:ab, approved_by),"
                + " decided_at = :at WHERE id = :id")
        .param("st", status)
        .param("ab", approvedBy)
        .param("at", Timestamp.from(at))
        .param("id", id)
        .update();
  }

  void setSubmitResult(UUID id, String status, String providerKey, String lastError) {
    jdbc.sql("UPDATE payout SET status = :st, provider_key = :k, last_error = :e WHERE id = :id")
        .param("st", status)
        .param("k", providerKey)
        .param("e", lastError)
        .param("id", id)
        .update();
  }

  void setStatus(UUID id, String status) {
    jdbc.sql("UPDATE payout SET status = :st WHERE id = :id")
        .param("st", status)
        .param("id", id)
        .update();
  }

  void setLastError(UUID id, String lastError) {
    jdbc.sql("UPDATE payout SET last_error = :e WHERE id = :id")
        .param("e", lastError)
        .param("id", id)
        .update();
  }

  /** Requests counted against the monthly cap. Rejected ones are excluded. */
  long sumProposedSince(long sellerId, Instant from) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(amount_krw), 0) FROM payout"
                + " WHERE seller_id = :s AND status <> 'REJECTED' AND proposed_at >= :f")
        .param("s", sellerId)
        .param("f", Timestamp.from(from))
        .query(Long.class)
        .single();
  }

  long sumByStatuses(long sellerId, String first, String second) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(amount_krw), 0) FROM payout"
                + " WHERE seller_id = :s AND status IN (:a, :b)")
        .param("s", sellerId)
        .param("a", first)
        .param("b", second)
        .query(Long.class)
        .single();
  }

  List<PayoutRow> listForSeller(long sellerId, int limit) {
    return jdbc.sql(SELECT + " WHERE p.seller_id = :s ORDER BY p.proposed_at DESC LIMIT :lim")
        .param("s", sellerId)
        .param("lim", limit)
        .query(PayoutRepository::map)
        .list();
  }

  /**
   * SENT rows due for a provider status poll, leased to this poller (see {@link #claimForPoll}).
   */
  List<PayoutRow> claimSentForPoll(Instant now, Instant leaseUntil, int limit) {
    return claimForPoll("p.status = 'SENT'", now, leaseUntil, limit);
  }

  /** APPROVED rows whose provider outcome is unknown. Only the status poll may resolve them. */
  List<PayoutRow> claimUnknownForPoll(Instant now, Instant leaseUntil, int limit) {
    return claimForPoll("p.status = 'APPROVED' AND p.dispatch_unknown", now, leaseUntil, limit);
  }

  /**
   * Stamps a lease on up to {@code limit} due rows and returns them. SKIP LOCKED plus the lease
   * keeps two pollers from taking the same row, even though the row lock ends when the statement
   * commits.
   */
  private List<PayoutRow> claimForPoll(String filter, Instant now, Instant leaseUntil, int limit) {
    List<UUID> ids =
        jdbc.sql(
                """
                UPDATE payout SET poll_lease_until = :lease
                 WHERE id IN (SELECT p.id FROM payout p
                               WHERE %s AND (p.poll_lease_until IS NULL OR p.poll_lease_until < :now)
                               ORDER BY p.proposed_at LIMIT :lim FOR UPDATE SKIP LOCKED)
                RETURNING id"""
                    .formatted(filter))
            .param("lease", Timestamp.from(leaseUntil))
            .param("now", Timestamp.from(now))
            .param("lim", limit)
            .query(UUID.class)
            .list();
    return ids.stream().map(this::find).flatMap(Optional::stream).toList();
  }

  void markUnknown(UUID id, String error) {
    jdbc.sql("UPDATE payout SET dispatch_unknown = TRUE, last_error = :e WHERE id = :id")
        .param("e", error)
        .param("id", id)
        .update();
  }

  void clearUnknown(UUID id) {
    jdbc.sql("UPDATE payout SET dispatch_unknown = FALSE WHERE id = :id").param("id", id).update();
  }

  List<PayoutRow> listByStatus(String status, int limit) {
    return jdbc.sql(SELECT + " WHERE p.status = :st ORDER BY p.proposed_at DESC LIMIT :lim")
        .param("st", status)
        .param("lim", limit)
        .query(PayoutRepository::map)
        .list();
  }

  /**
   * Claims APPROVED rows decided before the cutoff whose lease has lapsed, for redispatch. SKIP
   * LOCKED plus the lease keeps two nodes from taking the same row, so their batches never overlap.
   */
  List<PayoutRow> claimStale(Instant now, Instant cutoff, Instant leaseUntil, int limit) {
    List<UUID> ids =
        jdbc.sql(
                """
                UPDATE payout SET dispatch_lease_until = :lease
                 WHERE id IN (SELECT id FROM payout
                               WHERE status = 'APPROVED' AND decided_at < :cutoff
                                 AND NOT dispatch_unknown AND (dispatch_lease_until IS NULL OR dispatch_lease_until < :now)
                               ORDER BY decided_at LIMIT :lim FOR UPDATE SKIP LOCKED)
                RETURNING id""")
            .param("lease", Timestamp.from(leaseUntil))
            .param("now", Timestamp.from(now))
            .param("cutoff", Timestamp.from(cutoff))
            .param("lim", limit)
            .query(UUID.class)
            .list();
    return ids.stream().map(this::find).flatMap(Optional::stream).toList();
  }

  void insertBatch(UUID id, long createdBy) {
    jdbc.sql("INSERT INTO payout_batch (id, created_by, item_count) VALUES (:id, :c, 0)")
        .param("id", id)
        .param("c", createdBy)
        .update();
  }

  void setBatchCount(UUID id, int itemCount) {
    jdbc.sql("UPDATE payout_batch SET item_count = :n WHERE id = :id")
        .param("n", itemCount)
        .param("id", id)
        .update();
  }

  private static PayoutRow map(ResultSet rs, int n) throws SQLException {
    long approvedRaw = rs.getLong("approved_by");
    Long approved = rs.wasNull() ? null : approvedRaw;
    Timestamp decided = rs.getTimestamp("decided_at");
    return new PayoutRow(
        rs.getObject("id", UUID.class),
        rs.getLong("seller_id"),
        rs.getObject("seller_public_id", UUID.class),
        rs.getLong("amount_krw"),
        rs.getString("status"),
        rs.getLong("proposed_by"),
        approved,
        rs.getTimestamp("proposed_at").toInstant(),
        decided == null ? null : decided.toInstant());
  }
}
