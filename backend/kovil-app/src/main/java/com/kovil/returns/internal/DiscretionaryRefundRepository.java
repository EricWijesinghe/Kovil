package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnDtos.DiscretionaryRefundView;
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
class DiscretionaryRefundRepository {

  private static final String COLUMNS =
      "id, return_id, order_id, amount_krw, reason, status, requested_by, requested_at,"
          + " decided_by, decided_at, decision_note";

  private final JdbcClient jdbc;

  DiscretionaryRefundRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean hasOpenRequest(UUID returnId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM discretionary_refund WHERE return_id = :returnId"
                + " AND status = 'PENDING')")
        .param("returnId", returnId)
        .query(Boolean.class)
        .single();
  }

  void insert(
      UUID id,
      UUID returnId,
      UUID orderId,
      long amountKrw,
      String reason,
      long requestedBy,
      Instant requestedAt) {
    jdbc.sql(
            """
            INSERT INTO discretionary_refund
              (id, return_id, order_id, amount_krw, reason, status, requested_by, requested_at)
            VALUES (:id, :returnId, :orderId, :amount, :reason, 'PENDING', :by, :at)
            """)
        .param("id", id)
        .param("returnId", returnId)
        .param("orderId", orderId)
        .param("amount", amountKrw)
        .param("reason", reason)
        .param("by", requestedBy)
        .param("at", Timestamp.from(requestedAt))
        .update();
  }

  /** Row-locks the request so two finance approvers cannot both decide it. */
  Optional<DiscretionaryRefundView> findForUpdate(UUID id) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM discretionary_refund WHERE id = :id FOR UPDATE")
        .param("id", id)
        .query(DiscretionaryRefundRepository::map)
        .optional();
  }

  void decide(UUID id, String status, long decidedBy, String note, Instant at) {
    jdbc.sql(
            """
            UPDATE discretionary_refund SET status = :status, decided_by = :by,
              decided_at = :at, decision_note = :note
            WHERE id = :id
            """)
        .param("id", id)
        .param("status", status)
        .param("by", decidedBy)
        .param("at", Timestamp.from(at))
        .param("note", note)
        .update();
  }

  List<DiscretionaryRefundView> list(String status, int limit) {
    return jdbc.sql(
            """
            SELECT %s FROM discretionary_refund
            WHERE (CAST(:status AS TEXT) IS NULL OR status = CAST(:status AS TEXT))
            ORDER BY requested_at DESC, id DESC
            LIMIT :limit
            """
                .formatted(COLUMNS))
        .param("status", status)
        .param("limit", limit)
        .query(DiscretionaryRefundRepository::map)
        .list();
  }

  private static DiscretionaryRefundView map(ResultSet rs, int row) throws SQLException {
    return new DiscretionaryRefundView(
        rs.getObject("id", UUID.class),
        rs.getObject("return_id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("amount_krw"),
        rs.getString("reason"),
        rs.getString("status"),
        rs.getLong("requested_by"),
        rs.getTimestamp("requested_at").toInstant(),
        nullableLong(rs, "decided_by"),
        instant(rs, "decided_at"),
        rs.getString("decision_note"));
  }

  private static Long nullableLong(ResultSet rs, String column) throws SQLException {
    long value = rs.getLong(column);
    return rs.wasNull() ? null : value;
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
