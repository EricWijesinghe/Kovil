package com.kovil.seller.internal;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_withdrawal. */
@Repository
class SellerWithdrawalRepository {

  /** Latest leave request of a seller, open or completed. */
  record Filed(UUID id, String status, Instant requestedAt) {}

  private final JdbcClient jdbc;

  SellerWithdrawalRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Filed> findFiled(long sellerId) {
    return jdbc.sql(
            """
            SELECT id, status, requested_at FROM seller_withdrawal
            WHERE seller_id = :seller ORDER BY requested_at DESC LIMIT 1
            """)
        .param("seller", sellerId)
        .query(
            (rs, n) ->
                new Filed(
                    rs.getObject("id", UUID.class),
                    rs.getString("status"),
                    rs.getTimestamp("requested_at").toInstant()))
        .optional();
  }

  Optional<Long> findSellerOf(UUID id) {
    return jdbc.sql(
            "SELECT seller_id FROM seller_withdrawal WHERE id = :id AND status = 'REQUESTED'")
        .param("id", id)
        .query(Long.class)
        .optional();
  }

  Instant insertRequested(UUID id, long sellerId) {
    return jdbc.sql(
            "INSERT INTO seller_withdrawal (id, seller_id, status)"
                + " VALUES (:id, :seller, 'REQUESTED') RETURNING requested_at")
        .param("id", id)
        .param("seller", sellerId)
        .query((rs, n) -> rs.getTimestamp("requested_at").toInstant())
        .single();
  }

  /** Moves an open request to COMPLETED. Returns false when it was no longer REQUESTED. */
  boolean markCompleted(UUID id) {
    return jdbc.sql(
                """
            UPDATE seller_withdrawal SET status = 'COMPLETED', completed_at = now()
            WHERE id = :id AND status = 'REQUESTED'
            """)
            .param("id", id)
            .update()
        == 1;
  }
}
