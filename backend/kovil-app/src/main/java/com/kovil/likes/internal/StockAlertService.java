package com.kovil.likes.internal;

import com.kovil.likes.api.LikesDtos.StockAlertState;
import com.kovil.shared.ratelimit.RateLimiter;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer asks for a back-in-stock alert on a LIVE product. The alert is sent by
 * StockAlertListener when the product is approved again with sellable stock.
 */
@Service
public class StockAlertService {

  private final StockAlertRepository alerts;
  private final LikeRepository likes;
  private final RateLimiter rateLimiter;

  StockAlertService(StockAlertRepository alerts, LikeRepository likes, RateLimiter rateLimiter) {
    this.alerts = alerts;
    this.likes = likes;
    this.rateLimiter = rateLimiter;
  }

  @Transactional
  public void subscribe(long userId, UUID productId) {
    rateLimiter.consume(String.valueOf(userId), LikeService.WRITE_RULE);
    long id = likes.liveProductId(productId).orElseThrow(LikesErrors::productNotFound);
    alerts.insert(userId, id);
  }

  @Transactional
  public void unsubscribe(long userId, UUID productId) {
    rateLimiter.consume(String.valueOf(userId), LikeService.WRITE_RULE);
    likes.productId(productId).ifPresent(id -> alerts.delete(userId, id));
  }

  @Transactional(readOnly = true)
  public StockAlertState state(long userId, UUID productId) {
    long id = likes.productId(productId).orElseThrow(LikesErrors::productNotFound);
    return new StockAlertState(productId, alerts.exists(userId, id));
  }
}
