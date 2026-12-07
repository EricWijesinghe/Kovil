package com.kovil.likes.internal;

import com.kovil.likes.api.LikesDtos.FeedItem;
import com.kovil.likes.api.LikesDtos.FollowState;
import com.kovil.likes.api.LikesDtos.FollowedShop;
import com.kovil.likes.internal.FollowRepository.ShopRef;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer shop follows and the feed of new products from followed shops. */
@Service
public class FollowService {

  private final FollowRepository repo;
  private final RateLimiter rateLimiter;

  FollowService(FollowRepository repo, RateLimiter rateLimiter) {
    this.repo = repo;
    this.rateLimiter = rateLimiter;
  }

  @Transactional
  public void follow(long userId, UUID shopId) {
    rateLimiter.consume(String.valueOf(userId), LikeService.WRITE_RULE);
    ShopRef shop = repo.approvedShop(shopId).orElseThrow(LikesErrors::shopNotFound);
    if (shop.sellerId() == userId) {
      throw LikesErrors.ownShop();
    }
    if (repo.insertFollow(userId, shop.sellerId())) {
      repo.bumpFollowerCount(shop.sellerId(), 1);
    }
  }

  @Transactional
  public void unfollow(long userId, UUID shopId) {
    rateLimiter.consume(String.valueOf(userId), LikeService.WRITE_RULE);
    ShopRef shop = repo.anyShop(shopId).orElseThrow(LikesErrors::shopNotFound);
    if (repo.deleteFollow(userId, shop.sellerId())) {
      repo.bumpFollowerCount(shop.sellerId(), -1);
    }
  }

  @Transactional(readOnly = true)
  public FollowState state(long userId, UUID shopId) {
    ShopRef shop = repo.anyShop(shopId).orElseThrow(LikesErrors::shopNotFound);
    return repo.state(userId, shop);
  }

  @Transactional(readOnly = true)
  public CursorPage<FollowedShop> list(long userId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<FollowRepository.FollowedRow> rows =
        repo.listFollowed(userId, LikesErrors.afterId(cursor), size + 1);
    CursorPage<FollowRepository.FollowedRow> page =
        CursorPage.of(rows, size, r -> String.valueOf(r.followId()));
    return new CursorPage<>(
        page.items().stream().map(FollowRepository.FollowedRow::view).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public CursorPage<FeedItem> feed(long userId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<FollowRepository.FeedRow> rows = repo.feed(userId, LikesErrors.afterId(cursor), size + 1);
    CursorPage<FollowRepository.FeedRow> page =
        CursorPage.of(rows, size, r -> String.valueOf(r.productRowId()));
    return new CursorPage<>(
        page.items().stream().map(FollowRepository.FeedRow::view).toList(), page.nextCursor());
  }
}
