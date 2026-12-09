package com.kovil.notify.internal;

import com.kovil.catalog.api.ProductTakenDown;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tells the seller their product was taken down (SERVICE notice, so no marketing consent needed).
 * The AlimTalk/SMS channel is chosen by config in ChannelRouter; unconfigured, it stays dormant.
 */
@Component
class ProductTakedownNotifications {

  private final NotifyApi notify;

  ProductTakedownNotifications(NotifyApi notify) {
    this.notify = notify;
  }

  @EventListener
  void onProductTakenDown(ProductTakenDown event) {
    notify.enqueue(
        event.sellerUserId(),
        NotifyCategory.SERVICE,
        TemplateKey.PRODUCT_TAKEN_DOWN,
        Map.of("productTitle", event.title(), "reason", event.reason().name()));
  }
}
