package com.kovil.review.internal;

import static com.kovil.review.api.ReviewDtos.ReviewStatus.PUBLISHED;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.api.ReviewEvents;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewPurchasePort.DeliveredPurchase;
import com.kovil.review.internal.ReviewProductRepository.ProductRef;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A buyer's own review lifecycle: create after delivery, edit, delete, list mine. */
@Service
public class ReviewService {

  static final RateRule WRITE_RULE = new RateRule("review.write", 10, Duration.ofHours(1));

  private final ReviewRepository reviews;
  private final ReviewStatsRepository stats;
  private final ReviewProductRepository products;
  private final ReviewPurchasePort purchases;
  private final RateLimiter rateLimiter;
  private final ApplicationEventPublisher events;
  private final MediaApi media;

  ReviewService(
      ReviewRepository reviews,
      ReviewStatsRepository stats,
      ReviewProductRepository products,
      ReviewPurchasePort purchases,
      RateLimiter rateLimiter,
      ApplicationEventPublisher events,
      MediaApi media) {
    this.reviews = reviews;
    this.stats = stats;
    this.products = products;
    this.purchases = purchases;
    this.rateLimiter = rateLimiter;
    this.events = events;
    this.media = media;
  }

  /** Only a verified buyer of a delivered order may review; one review per user per product. */
  @Transactional
  public ReviewView create(long userId, UUID productPublicId, ReviewRequest request) {
    ReviewValidator.check(request, userId);
    media.requireReadyOwned(userId, MediaPurpose.REVIEW, request.mediaIds());
    rateLimiter.consume(String.valueOf(userId), WRITE_RULE);
    ProductRef product =
        products.findByPublicId(productPublicId).orElseThrow(ReviewErrors::productNotFound);
    DeliveredPurchase purchase =
        purchases
            .findDeliveredPurchase(userId, productPublicId)
            .orElseThrow(ReviewErrors::notEligible);
    long reviewId =
        reviews
            .insert(Ids.newUuidV7(), product.id(), userId, purchase.orderId(), request)
            .orElseThrow(ReviewErrors::alreadyReviewed);
    reviews.replaceMedia(reviewId, ReviewMedia.stored(request));
    stats.move(
        product.id(),
        ReviewStats.NONE,
        ReviewStats.contribution(PUBLISHED, request.rating(), request.fit()));
    events.publishEvent(
        new ReviewEvents.ReviewPublished(
            userId,
            purchase.orderId(),
            product.id(),
            request.hasPhoto(),
            request.body() == null ? 0 : request.body().strip().length(),
            purchase.paidKrw()));
    return reviews.view(reviews.findById(reviewId).orElseThrow());
  }

  @Transactional
  public ReviewView update(long userId, UUID reviewPublicId, ReviewRequest request) {
    ReviewValidator.check(request, userId);
    media.requireReadyOwned(userId, MediaPurpose.REVIEW, request.mediaIds());
    ReviewRow before =
        reviews.lockOwned(reviewPublicId, userId).orElseThrow(ReviewErrors::notFound);
    reviews.updateContent(before.id(), request);
    reviews.replaceMedia(before.id(), ReviewMedia.stored(request));
    ReviewRow after = reviews.findById(before.id()).orElseThrow();
    stats.move(before.productId(), ReviewStats.of(before), ReviewStats.of(after));
    return reviews.view(after);
  }

  @Transactional
  public void delete(long userId, UUID reviewPublicId) {
    ReviewRow before =
        reviews.lockOwned(reviewPublicId, userId).orElseThrow(ReviewErrors::notFound);
    reviews.delete(before.id());
    stats.move(before.productId(), ReviewStats.of(before), ReviewStats.NONE);
    events.publishEvent(
        new ReviewEvents.ReviewDeleted(userId, before.orderId(), before.productId()));
  }

  /** The caller's reviews in every status, newest first. */
  @Transactional(readOnly = true)
  public CursorPage<ReviewView> listMine(long userId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    long after = afterId(cursor);
    List<ReviewRow> rows = reviews.listByUser(userId, after, size + 1);
    CursorPage<ReviewRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(reviews.views(page.items()), page.nextCursor());
  }

  static long afterId(String cursor) {
    Long decoded = RequestParams.longCursor(CursorCodec.decode(cursor));
    return decoded == null ? Long.MAX_VALUE : decoded;
  }
}
