package com.kovil.review.api;

import com.kovil.review.api.ReviewDtos.ReviewSummary;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.internal.ReviewQueryService;
import com.kovil.shared.web.CursorPage;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Anonymous reads of published reviews and aggregates. Needs PUBLIC_GET_ROUTES entries (see docs).
 */
@RestController
@RequestMapping("/v1/products/{productId}")
public class PublicReviewController {

  private final ReviewQueryService queries;

  public PublicReviewController(ReviewQueryService queries) {
    this.queries = queries;
  }

  @GetMapping("/reviews")
  @PreAuthorize("permitAll()")
  public CursorPage<ReviewView> reviews(
      @PathVariable("productId") UUID productId,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return queries.published(productId, cursor, limit);
  }

  @GetMapping("/review-summary")
  @PreAuthorize("permitAll()")
  public ReviewSummary summary(@PathVariable("productId") UUID productId) {
    return queries.summary(productId);
  }
}
