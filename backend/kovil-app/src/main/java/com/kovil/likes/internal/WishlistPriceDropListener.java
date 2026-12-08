package com.kovil.likes.internal;

import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * When a wishlisted product drops in price, alerts the buyers who liked it. MARKETING category, so
 * notify drops the alert for buyers without marketing consent. Price-protection covers recent
 * buyers separately.
 */
@Component
class WishlistPriceDropListener {

  private static final long PERCENT = 100;

  private final LikeRepository repo;
  private final NotifyApi notify;

  WishlistPriceDropListener(LikeRepository repo, NotifyApi notify) {
    this.repo = repo;
    this.notify = notify;
  }

  @EventListener
  void onPriceChanged(ProductPriceChanged event) {
    if (event.oldPriceKrw() <= 0 || event.newPriceKrw() >= event.oldPriceKrw()) {
      return;
    }
    String percent = String.valueOf(discountPercent(event.oldPriceKrw(), event.newPriceKrw()));
    Map<String, String> vars =
        Map.of("productId", event.productId().toString(), "percent", percent);
    repo.productId(event.productId())
        .ifPresent(
            id -> {
              for (long buyerId : repo.likerIds(id)) {
                notify.enqueue(
                    buyerId, NotifyCategory.MARKETING, TemplateKey.WISHLIST_PRICE_DROP, vars);
              }
            });
  }

  static long discountPercent(long oldPriceKrw, long newPriceKrw) {
    return (oldPriceKrw - newPriceKrw) * PERCENT / oldPriceKrw;
  }
}
