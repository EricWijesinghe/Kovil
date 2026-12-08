package com.kovil.penalties.internal;

import com.kovil.penalties.api.PenaltyDtos.WarningView;
import com.kovil.penalties.api.PenaltyKind;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_penalty_warning. Every query is parameterized. */
@Repository
class PenaltyRepository {

  private final JdbcClient jdbc;

  PenaltyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insertWarning(long sellerId, PenaltyKind kind, String sourceRef, Instant issuedAt) {
    jdbc.sql(
            """
            INSERT INTO seller_penalty_warning (seller_id, kind, source_ref, issued_at)
            VALUES (:seller, :kind, :ref, :at)
            ON CONFLICT (seller_id, kind, source_ref) DO NOTHING
            """)
        .param("seller", sellerId)
        .param("kind", kind.name())
        .param("ref", sourceRef)
        .param("at", Timestamp.from(issuedAt))
        .update();
  }

  /** Oldest first, as the policy expects. */
  List<WarningView> warningsOldestFirst(long sellerId) {
    return jdbc.sql(
            """
            SELECT kind, issued_at FROM seller_penalty_warning
            WHERE seller_id = :seller ORDER BY issued_at, id
            """)
        .param("seller", sellerId)
        .query(
            (rs, n) ->
                new WarningView(
                    PenaltyKind.valueOf(rs.getString("kind")),
                    rs.getTimestamp("issued_at").toInstant()))
        .list();
  }
}
