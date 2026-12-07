package com.kovil.review.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Per-product aggregates. Only deltas are written, inside the same transaction as the review. */
@Repository
class ReviewStatsRepository {

  private final JdbcClient jdbc;

  ReviewStatsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Moves the product aggregates from one review state to another; no-op when nothing changes. */
  void move(long productId, ReviewStats before, ReviewStats after) {
    ReviewStats delta = after.minus(before);
    if (!delta.isZero()) {
      applyDelta(productId, delta);
    }
  }

  ReviewStats find(long productId) {
    return jdbc.sql(
            "SELECT review_count, rating_sum, fit_small, fit_true_to_size, fit_large"
                + " FROM product_review_stats WHERE product_id = :pid")
        .param("pid", productId)
        .query(
            (rs, n) ->
                new ReviewStats(
                    rs.getLong("review_count"),
                    rs.getLong("rating_sum"),
                    rs.getLong("fit_small"),
                    rs.getLong("fit_true_to_size"),
                    rs.getLong("fit_large")))
        .optional()
        .orElse(ReviewStats.NONE);
  }

  /**
   * Two statements on purpose: CHECK constraints run on the proposed row before ON CONFLICT, so a
   * negative delta in an upsert's VALUES always fails. Ensure the row exists, then UPDATE by delta.
   */
  private void applyDelta(long productId, ReviewStats d) {
    jdbc.sql("INSERT INTO product_review_stats (product_id) VALUES (:pid) ON CONFLICT DO NOTHING")
        .param("pid", productId)
        .update();
    jdbc.sql(
            """
            UPDATE product_review_stats SET
                review_count     = review_count + :count,
                rating_sum       = rating_sum + :sum,
                fit_small        = fit_small + :small,
                fit_true_to_size = fit_true_to_size + :trueToSize,
                fit_large        = fit_large + :large
            WHERE product_id = :pid
            """)
        .param("pid", productId)
        .param("count", d.count())
        .param("sum", d.ratingSum())
        .param("small", d.fitSmall())
        .param("trueToSize", d.fitTrueToSize())
        .param("large", d.fitLarge())
        .update();
  }
}
