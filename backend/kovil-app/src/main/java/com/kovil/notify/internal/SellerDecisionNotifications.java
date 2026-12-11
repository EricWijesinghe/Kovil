package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.seller.api.SellerApproved;
import com.kovil.seller.api.SellerRejected;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tells the applicant the seller review outcome (SERVICE notice). The approval message points at
 * the terms gate that comes next; the rejection points at the reason in the seller center.
 */
@Component
class SellerDecisionNotifications {

  private final NotifyApi notify;

  SellerDecisionNotifications(NotifyApi notify) {
    this.notify = notify;
  }

  @EventListener
  void onApproved(SellerApproved event) {
    notify.enqueue(event.userId(), NotifyCategory.SERVICE, TemplateKey.SELLER_APPROVED, Map.of());
  }

  @EventListener
  void onRejected(SellerRejected event) {
    notify.enqueue(event.userId(), NotifyCategory.SERVICE, TemplateKey.SELLER_REJECTED, Map.of());
  }
}
