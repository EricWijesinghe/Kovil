package com.kovil.solution.internal;

import com.kovil.solution.api.SolutionDtos.IntegrationView;
import com.kovil.solution.api.SolutionDtos.SyncErrorView;
import com.kovil.solution.api.SolutionDtos.SyncMetrics;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * JdbcClient access to seller_solution_integration and seller_solution_sync_error. Parameterized.
 */
@Repository
class SolutionIntegrationRepository {

  private final JdbcClient jdbc;

  SolutionIntegrationRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<IntegrationView> find(long sellerId) {
    return jdbc.sql(
            """
            SELECT status, solution_name, api_key_prefix, last_sync_at,
                   products_synced, stock_synced, tracking_synced
            FROM seller_solution_integration WHERE seller_user_id = :s
            """)
        .param("s", sellerId)
        .query(
            (rs, n) ->
                new IntegrationView(
                    rs.getString("status"),
                    rs.getString("solution_name"),
                    rs.getString("api_key_prefix"),
                    toInstant(rs.getTimestamp("last_sync_at")),
                    new SyncMetrics(
                        rs.getInt("products_synced"),
                        rs.getInt("stock_synced"),
                        rs.getInt("tracking_synced"))))
        .optional();
  }

  /** Connects or rotates: a new hash replaces the old one, so the previous key stops matching. */
  void upsertConnected(long sellerId, String solutionName, String keyHash, String keyPrefix) {
    jdbc.sql(
            """
            INSERT INTO seller_solution_integration
              (seller_user_id, solution_name, status, api_key_hash, api_key_prefix, updated_at)
            VALUES (:s, :name, 'CONNECTED', :hash, :prefix, now())
            ON CONFLICT (seller_user_id) DO UPDATE SET
              solution_name = EXCLUDED.solution_name,
              status = 'CONNECTED',
              api_key_hash = EXCLUDED.api_key_hash,
              api_key_prefix = EXCLUDED.api_key_prefix,
              updated_at = now()
            """)
        .param("s", sellerId)
        .param("name", solutionName)
        .param("hash", keyHash)
        .param("prefix", keyPrefix)
        .update();
  }

  /** Returns false when no active connection exists. The key hash is cleared so it cannot match. */
  boolean disconnect(long sellerId) {
    return jdbc.sql(
                """
            UPDATE seller_solution_integration
            SET status = 'DISCONNECTED', api_key_hash = NULL, api_key_prefix = NULL, updated_at = now()
            WHERE seller_user_id = :s AND status = 'CONNECTED'
            """)
            .param("s", sellerId)
            .update()
        > 0;
  }

  List<SyncErrorView> recentErrors(long sellerId, int limit) {
    return jdbc.sql(
            """
            SELECT occurred_at, scope, message FROM seller_solution_sync_error
            WHERE seller_user_id = :s ORDER BY occurred_at DESC, id DESC LIMIT :limit
            """)
        .param("s", sellerId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new SyncErrorView(
                    toInstant(rs.getTimestamp("occurred_at")),
                    rs.getString("scope"),
                    rs.getString("message")))
        .list();
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
