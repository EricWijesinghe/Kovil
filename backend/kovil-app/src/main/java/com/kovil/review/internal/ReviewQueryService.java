package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.FitDistribution;
import com.kovil.review.api.ReviewDtos.ReviewSummary;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.api.ReviewStatusPort;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public reads: published reviews and per-product aggregates. Hidden reviews never appear. */
@Service
public class ReviewQueryService implements ReviewStatusPort {

  private static final int AVERAGE_SCALE = 1;

  private final ReviewRepository reviews;
  private final ReviewStatsRepository stats;
  private final ReviewProductRepository products;

  ReviewQueryService(
      ReviewRepository reviews, ReviewStatsRepository stats, ReviewProductRepository products) {
    this.reviews = reviews;
    this.stats = stats;
    this.products = products;
  }

  @Override
  @Transactional(readOnly = true)
  public boolean hasReviewed(long userId, UUID productPublicId) {
    return reviews.existsByProductAndUser(productPublicId, userId);
  }

  @Transactional(readOnly = true)
  public CursorPage<ReviewView> published(UUID productPublicId, String cursor, Integer limit) {
    long productId = productId(productPublicId);
    int size = Limit.clamp(limit);
    List<ReviewRow> rows =
        reviews.listPublished(productId, ReviewService.afterId(cursor), size + 1);
    CursorPage<ReviewRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(reviews.views(page.items()), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public ReviewSummary summary(UUID productPublicId) {
    ReviewStats s = stats.find(productId(productPublicId));
    BigDecimal average =
        s.count() == 0
            ? null
            : BigDecimal.valueOf(s.ratingSum())
                .divide(BigDecimal.valueOf(s.count()), AVERAGE_SCALE, RoundingMode.HALF_UP);
    return new ReviewSummary(
        average, s.count(), new FitDistribution(s.fitSmall(), s.fitTrueToSize(), s.fitLarge()));
  }

  private long productId(UUID productPublicId) {
    return products.findByPublicId(productPublicId).orElseThrow(ReviewErrors::productNotFound).id();
  }
}
