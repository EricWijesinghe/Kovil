package com.kovil.likes.internal;

import com.kovil.likes.api.LikesDtos.LikeCount;
import com.kovil.likes.api.LikesDtos.LikeState;
import com.kovil.likes.api.LikesDtos.LikedProduct;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer wishlist. Like and unlike move the product counter only when a row really changed. */
@Service
public class LikeService {

  static final RateRule WRITE_RULE = new RateRule("social.write", 120, Duration.ofHours(1));

  private final LikeRepository repo;
  private final RateLimiter rateLimiter;

  LikeService(LikeRepository repo, RateLimiter rateLimiter) {
    this.repo = repo;
    this.rateLimiter = rateLimiter;
  }

  @Transactional
  public void like(long userId, UUID productId) {
    rateLimiter.consume(String.valueOf(userId), WRITE_RULE);
    long id = repo.liveProductId(productId).orElseThrow(LikesErrors::productNotFound);
    if (repo.insertLike(userId, id)) {
      repo.bumpLikeCount(id, 1);
    }
  }

  @Transactional
  public void unlike(long userId, UUID productId) {
    rateLimiter.consume(String.valueOf(userId), WRITE_RULE);
    long id = repo.productId(productId).orElseThrow(LikesErrors::productNotFound);
    if (repo.deleteLike(userId, id)) {
      repo.bumpLikeCount(id, -1);
    }
  }

  @Transactional(readOnly = true)
  public LikeState state(long userId, UUID productId) {
    return repo.state(userId, productId).orElseThrow(LikesErrors::productNotFound);
  }

  @Transactional(readOnly = true)
  public CursorPage<LikedProduct> list(long userId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<LikedRow> rows = repo.listLiked(userId, LikesErrors.afterId(cursor), size + 1);
    CursorPage<LikedRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.likeId()));
    return new CursorPage<>(
        page.items().stream().map(LikeService::view).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public LikeCount count(long userId) {
    return new LikeCount(repo.countLiked(userId));
  }

  private static LikedProduct view(LikedRow r) {
    return new LikedProduct(
        r.productId(),
        r.title(),
        r.priceKrw(),
        r.status(),
        r.likeCount(),
        r.likedAt(),
        r.compareAtKrw(),
        r.thumbnailUrl(),
        r.soldOut());
  }
}
