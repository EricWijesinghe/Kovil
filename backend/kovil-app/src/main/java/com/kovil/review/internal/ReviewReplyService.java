package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewDtos.ReviewView;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller reply to a published review of a product the seller owns. */
@Service
public class ReviewReplyService {

  private final ReviewRepository reviews;
  private final ReviewProductRepository products;

  ReviewReplyService(ReviewRepository reviews, ReviewProductRepository products) {
    this.reviews = reviews;
    this.products = products;
  }

  /** Another seller's review gets the same 404 as a missing one. */
  @Transactional
  public ReviewView reply(long sellerId, UUID reviewPublicId, String body) {
    ReviewRow row = reviews.lockByPublicId(reviewPublicId).orElseThrow(ReviewErrors::notFound);
    if (row.status() != ReviewStatus.PUBLISHED) {
      throw ReviewErrors.notFound();
    }
    long owner = products.findById(row.productId()).orElseThrow(ReviewErrors::notFound).sellerId();
    if (owner != sellerId) {
      throw ReviewErrors.notFound();
    }
    reviews.setSellerReply(row.id(), body);
    return reviews.view(reviews.findById(row.id()).orElseThrow());
  }
}
