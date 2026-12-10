package com.kovil.settlement.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Read and lock seller_profiles for payout decisions. FOR UPDATE serializes proposals per seller.
 */
@Repository
class SellerDirectory {

  record SellerRef(long userId, UUID publicId, String status, String payoutStatus) {}

  private static final String COLUMNS =
      "user_id, public_id, status, payout_status FROM seller_profiles";

  private final JdbcClient jdbc;

  SellerDirectory(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<SellerRef> lockByPublicId(UUID publicId) {
    return jdbc.sql("SELECT " + COLUMNS + " WHERE public_id = :p FOR UPDATE")
        .param("p", publicId)
        .query(SellerDirectory::map)
        .optional();
  }

  Optional<SellerRef> lockByUserId(long userId) {
    return jdbc.sql("SELECT " + COLUMNS + " WHERE user_id = :u FOR UPDATE")
        .param("u", userId)
        .query(SellerDirectory::map)
        .optional();
  }

  Optional<SellerRef> findByUserId(long userId) {
    return jdbc.sql("SELECT " + COLUMNS + " WHERE user_id = :u")
        .param("u", userId)
        .query(SellerDirectory::map)
        .optional();
  }

  /** Every approved seller, for fee change notices. */
  List<Long> approvedSellerIds() {
    return jdbc.sql(
            "SELECT user_id FROM seller_profiles WHERE status = 'APPROVED' ORDER BY user_id")
        .query(Long.class)
        .list();
  }

  /** Approved sellers that have a payout account, oldest first, for one weekly batch. */
  List<Long> batchCandidates(int limit) {
    return jdbc.sql(
            """
            SELECT p.user_id FROM seller_profiles p
              JOIN seller_payout_account a ON a.user_id = p.user_id
             WHERE p.status = 'APPROVED'
             ORDER BY p.user_id LIMIT :lim""")
        .param("lim", limit)
        .query(Long.class)
        .list();
  }

  private static SellerRef map(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
    return new SellerRef(
        rs.getLong("user_id"),
        rs.getObject("public_id", UUID.class),
        rs.getString("status"),
        rs.getString("payout_status"));
  }
}
