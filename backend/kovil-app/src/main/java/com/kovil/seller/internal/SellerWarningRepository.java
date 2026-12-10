package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.WarningEntry;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only seller_penalty queries for the warnings screen. Writes stay with the penalty job. */
@Repository
class SellerWarningRepository {

  private final JdbcClient jdbc;

  SellerWarningRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  int warningCount(long sellerUserId) {
    return jdbc.sql(
            """
            SELECT COUNT(*) FROM seller_penalty
             WHERE seller_user_id = :s AND kind = 'SOLD_OUT_WARNING'""")
        .param("s", sellerUserId)
        .query(Integer.class)
        .single();
  }

  /** Latest exposure block still running, or null when none is. */
  Instant exposureBlockedUntil(long sellerUserId, Instant now) {
    Timestamp until =
        jdbc.sql(
                """
                SELECT MAX(expires_at) FROM seller_penalty
                 WHERE seller_user_id = :s AND kind = 'EXPOSURE_BLOCK' AND expires_at > :now""")
            .param("s", sellerUserId)
            .param("now", Timestamp.from(now))
            .query(Timestamp.class)
            .optional()
            .orElse(null);
    return until == null ? null : until.toInstant();
  }

  List<WarningEntry> history(long sellerUserId, int limit) {
    return jdbc.sql(
            """
            SELECT kind, created_at FROM seller_penalty
             WHERE seller_user_id = :s ORDER BY created_at DESC, id DESC LIMIT :lim""")
        .param("s", sellerUserId)
        .param("lim", limit)
        .query(
            (rs, n) ->
                new WarningEntry(rs.getString("kind"), rs.getTimestamp("created_at").toInstant()))
        .list();
  }
}
