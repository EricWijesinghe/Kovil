package com.kovil.settlement.internal;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FeePolicyRepository {

  private final JdbcClient jdbc;

  FeePolicyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Category-specific policy wins over the default (NULL category); newest effective wins. */
  FeePolicy current(Long categoryId, Instant at) {
    return jdbc.sql(
            """
            SELECT id, rate_bp, pg_pass_through_bp FROM fee_policy
             WHERE effective_from <= :at AND (category_id IS NULL OR category_id = :cat)
             ORDER BY (category_id IS NULL), effective_from DESC, version DESC
             LIMIT 1""")
        .param("at", Timestamp.from(at))
        .param("cat", categoryId, Types.BIGINT)
        .query(
            (rs, n) ->
                new FeePolicy(
                    rs.getObject("id", UUID.class),
                    rs.getInt("rate_bp"),
                    rs.getInt("pg_pass_through_bp")))
        .optional()
        .orElseThrow(() -> new IllegalStateException("no fee policy in effect"));
  }
}
