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

  private void applyDelta(long productId, ReviewStats d) {
    jdbc.sql(
            """
            INSERT INTO product_review_stats (product_id, review_count, rating_sum, fit_small,
                                              fit_true_to_size, fit_large)
            VALUES (:pid, :count, :sum, :small, :trueToSize, :large)
            ON CONFLICT (product_id) DO UPDATE SET
                review_count     = product_review_stats.review_count + EXCLUDED.review_count,
                rating_sum       = product_review_stats.rating_sum + EXCLUDED.rating_sum,
                fit_small        = product_review_stats.fit_small + EXCLUDED.fit_small,
                fit_true_to_size = product_review_stats.fit_true_to_size + EXCLUDED.fit_true_to_size,
                fit_large        = product_review_stats.fit_large + EXCLUDED.fit_large\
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
