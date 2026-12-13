package com.kovil.settlement.internal;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class FeePolicyRepository {

  private final JdbcClient jdbc;

  FeePolicyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Guards the category walk against a cycle in categories.parent_id. */
  static final int MAX_CATEGORY_DEPTH = 10;

  /**
   * Commission policy for a category (BR-02): the nearest category up the parent chain with a row
   * wins, else the default (NULL category); among those, the newest effective version wins.
   */
  FeePolicy current(Long categoryId, Instant at) {
    return jdbc.sql(
            """
            WITH RECURSIVE chain (id, parent_id, depth) AS (
                SELECT id, parent_id, 0 FROM categories WHERE id = :cat
                UNION ALL
                SELECT c.id, c.parent_id, chain.depth + 1
                  FROM categories c JOIN chain ON c.id = chain.parent_id
                 WHERE chain.depth < :maxDepth)
            SELECT p.id, p.rate_bp, p.pg_pass_through_bp FROM fee_policy p
              LEFT JOIN chain ON chain.id = p.category_id
             WHERE p.effective_from <= :at AND (p.category_id IS NULL OR chain.id IS NOT NULL)
             ORDER BY (p.category_id IS NULL), chain.depth, p.effective_from DESC, p.version DESC
             LIMIT 1""")
        .param("at", Timestamp.from(at))
        .param("cat", categoryId, Types.BIGINT)
        .param("maxDepth", MAX_CATEGORY_DEPTH)
        .query(
            (rs, n) ->
                new FeePolicy(
                    rs.getObject("id", UUID.class),
                    rs.getInt("rate_bp"),
                    rs.getInt("pg_pass_through_bp")))
        .optional()
        .orElseThrow(() -> new IllegalStateException("no fee policy in effect"));
  }

  /** Payment fee rate of a method (BR-03) in effect at that time; newest version wins. */
  Optional<Integer> paymentMethodBp(String method, Instant at) {
    return jdbc.sql(
            """
            SELECT rate_bp FROM payment_method_fee_policy
             WHERE method = :m AND effective_from <= :at
             ORDER BY effective_from DESC, version DESC
             LIMIT 1""")
        .param("m", method)
        .param("at", Timestamp.from(at))
        .query(Integer.class)
        .optional();
  }
}
