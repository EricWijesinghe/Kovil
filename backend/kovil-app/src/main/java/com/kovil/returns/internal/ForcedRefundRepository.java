package com.kovil.returns.internal;

import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ForcedRefundRepository {

  private static final String COLUMNS =
      "id, return_id, order_id, amount_krw, reason, status, requested_by, requested_at,"
          + " decided_by, decided_at, decision_reason";

  private final JdbcClient jdbc;

  ForcedRefundRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean hasPending(UUID returnId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM forced_refund_request WHERE return_id = :ret AND status = 'PENDING')")
        .param("ret", returnId)
        .query(Boolean.class)
        .single();
  }

  void insert(
      UUID id, UUID returnId, UUID orderId, long amountKrw, String reason, long requestedBy) {
    jdbc.sql(
            """
            INSERT INTO forced_refund_request (id, return_id, order_id, amount_krw, reason, requested_by)
            VALUES (:id, :ret, :order, :amount, :reason, :by)
            """)
        .param("id", id)
        .param("ret", returnId)
        .param("order", orderId)
        .param("amount", amountKrw)
        .param("reason", reason)
        .param("by", requestedBy)
        .update();
  }

  Optional<ForcedRefundView> find(UUID id) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM forced_refund_request WHERE id = :id")
        .param("id", id)
        .query(ForcedRefundRepository::map)
        .optional();
  }

  List<ForcedRefundView> list(String status, int limit) {
    return jdbc.sql(
            "SELECT "
                + COLUMNS
                + " FROM forced_refund_request WHERE status = :status"
                + " ORDER BY requested_at, id LIMIT :limit")
        .param("status", status)
        .param("limit", limit)
        .query(ForcedRefundRepository::map)
        .list();
  }

  /** Decides a PENDING request once. Returns false if it was already decided. */
  boolean decide(UUID id, String status, long decidedBy, String reason) {
    return jdbc.sql(
                """
            UPDATE forced_refund_request
            SET status = :status, decided_by = :by, decided_at = now(), decision_reason = :reason
            WHERE id = :id AND status = 'PENDING'
            """)
            .param("status", status)
            .param("by", decidedBy)
            .param("reason", reason)
            .param("id", id)
            .update()
        == 1;
  }

  private static ForcedRefundView map(ResultSet rs, int rowNum) throws SQLException {
    Timestamp decidedAt = rs.getTimestamp("decided_at");
    return new ForcedRefundView(
        rs.getObject("id", UUID.class),
        rs.getObject("return_id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("amount_krw"),
        rs.getString("reason"),
        rs.getString("status"),
        rs.getLong("requested_by"),
        rs.getTimestamp("requested_at").toInstant(),
        rs.getObject("decided_by", Long.class),
        decidedAt == null ? null : decidedAt.toInstant(),
        rs.getString("decision_reason"));
  }
}
