package com.kovil.timedeal.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Checkout side of time deals: prices deal SKUs and holds quota under the item row lock. */
@Service
public class TimeDealService implements TimeDealApi {

  private final TimeDealRepository repo;
  private final Clock clock;

  public TimeDealService(TimeDealRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<Long, Long> activeDealPrices(long buyerId, Collection<Long> skuIds) {
    if (skuIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, Long> prices = new HashMap<>();
    for (ActiveItem item : repo.activeItems(buyerId, skuIds, clock.instant())) {
      prices.put(item.skuId(), item.dealPriceKrw());
    }
    return prices;
  }

  /**
   * shortcut: a line that loses the race to the cap fails the whole checkout instead of falling
   * back to the regular price; upgrade if conversion data shows it matters.
   */
  @Override
  @Transactional
  public void reserve(UUID orderId, long buyerId, Map<Long, Integer> qtyBySku) {
    if (qtyBySku.isEmpty()) {
      return;
    }
    Instant now = clock.instant();
    List<ActiveItem> items = repo.activeItems(buyerId, qtyBySku.keySet(), now);
    Set<Long> live = items.stream().map(ActiveItem::skuId).collect(Collectors.toSet());
    if (!live.containsAll(qtyBySku.keySet())) {
      // Quoted deal lost its quota before the lock: never price at deal without a reservation.
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.TIME_DEAL_UNAVAILABLE,
          "A time deal item is sold out or has ended");
    }
    for (ActiveItem item : items) {
      int qty = qtyBySku.get(item.skuId());
      if (!repo.reserveStock(item.itemId(), qty, now)) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.TIME_DEAL_UNAVAILABLE,
            "A time deal item is sold out or has ended");
      }
      repo.insertPurchase(orderId, item.itemId(), buyerId, qty);
      // Runs after the row lock, so concurrent checkouts by this buyer see each other's rows.
      if (repo.boughtQty(item.itemId(), buyerId) > item.perUserLimit()) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.TIME_DEAL_LIMIT_EXCEEDED,
            "Per-user limit for this time deal is reached");
      }
    }
  }

  @Override
  @Transactional
  public void confirm(UUID orderId) {
    repo.confirmPurchases(orderId);
  }

  /** Cancel: holds (RESERVED) and sold units (SOLD) both go back to stock and quota. */
  @Override
  @Transactional
  public void release(UUID orderId) {
    repo.releasePurchases(orderId);
    repo.releaseSoldPurchases(orderId, null);
  }

  /** Full return of one deal line: that SKU's sold units go back to stock and the buyer's quota. */
  @Override
  @Transactional
  public void releaseLine(UUID orderId, long skuId) {
    repo.releaseSoldPurchases(orderId, skuId);
  }

  /** Partial return: the SOLD purchase shrinks by qty and the sold count drops with it. */
  @Override
  @Transactional
  public void releaseQty(UUID orderId, long skuId, int qty) {
    repo.reduceSoldQty(orderId, skuId, qty);
  }
}
