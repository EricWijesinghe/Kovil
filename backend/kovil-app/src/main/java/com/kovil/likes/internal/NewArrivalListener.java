package com.kovil.likes.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.likes.internal.FollowRepository.ArrivalInfo;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * When a product goes LIVE, alerts buyers who follow its shop. MARKETING category, so notify drops
 * the alert for buyers without marketing consent.
 */
@Component
class NewArrivalListener {

  private final FollowRepository repo;
  private final NotifyApi notify;

  NewArrivalListener(FollowRepository repo, NotifyApi notify) {
    this.repo = repo;
    this.notify = notify;
  }

  @EventListener
  void onApproved(ProductApproved event) {
    Optional<ArrivalInfo> info = repo.arrivalInfo(event.productId());
    if (info.isEmpty()) {
      return;
    }
    Map<String, String> vars =
        Map.of("headline", info.get().shopName(), "body", info.get().title());
    for (long buyerId : repo.followersOf(event.sellerUserId())) {
      notify.enqueue(buyerId, NotifyCategory.MARKETING, TemplateKey.MARKETING_NOTICE, vars);
    }
  }
}
