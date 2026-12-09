package com.kovil.seller.internal;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_withdrawal. */
@Repository
class SellerWithdrawalRepository {

  private final JdbcClient jdbc;

  SellerWithdrawalRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Instant> findOpenSince(long sellerId) {
    return jdbc.sql(
            "SELECT requested_at FROM seller_withdrawal"
                + " WHERE seller_id = :seller AND status = 'REQUESTED'")
        .param("seller", sellerId)
        .query((rs, n) -> rs.getTimestamp("requested_at").toInstant())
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
}
