package com.kovil.likes.internal;

import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * When a wishlisted product goes on sale, alerts the buyers who liked it. A drop counts as a sale
 * only when the new price sits below the compare-at price, the same rule the wishlist uses for its
 * sale tag, so the alert and the tag never disagree. MARKETING category, so notify drops the alert
 * for buyers without marketing consent. Price-protection covers recent buyers separately.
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
    Long compareAt = event.newCompareAtKrw();
    if (event.oldPriceKrw() <= 0
        || event.newPriceKrw() >= event.oldPriceKrw()
        || compareAt == null
        || compareAt <= event.newPriceKrw()) {
      return;
    }
    String percent = String.valueOf(discountPercent(compareAt, event.newPriceKrw()));
    repo.productId(event.productId())
        .ifPresent(
            id -> {
              Map<String, String> vars = dealVars(event, id, percent);
              for (long buyerId : repo.likerIds(id)) {
                notify.enqueue(
                    buyerId, NotifyCategory.MARKETING, TemplateKey.WISHLIST_PRICE_DROP, vars);
              }
            });
  }

  private Map<String, String> dealVars(ProductPriceChanged event, long rowId, String percent) {
    String photo = repo.thumbnail(rowId).orElse("");
    return Map.of("productId", event.productId().toString(), "percent", percent, "imageUrl", photo);
  }

  static long discountPercent(long oldPriceKrw, long newPriceKrw) {
    return (oldPriceKrw - newPriceKrw) * PERCENT / oldPriceKrw;
  }
}
