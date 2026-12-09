package com.kovil.likes.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.inventory.api.ProductRestocked;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tells the buyers who asked for a back-in-stock alert when their product has sellable stock again:
 * on approval, and on restock (returned or released units). The buyer asked for it, so the alert is
 * SERVICE, not marketing, and carries no ad tag. Subscriptions are taken once, so each alert is
 * sent once.
 */
@Component
class StockAlertListener {

  private final StockAlertRepository alerts;
  private final NotifyApi notify;

  StockAlertListener(StockAlertRepository alerts, NotifyApi notify) {
    this.alerts = alerts;
    this.notify = notify;
  }

  @EventListener
  void onApproved(ProductApproved event) {
    alertSubscribers(event.productId());
  }

  @EventListener
  void onRestocked(ProductRestocked event) {
    alertSubscribers(event.productId());
  }

  private void alertSubscribers(UUID productId) {
    if (!alerts.hasSellable(productId)) {
      return;
    }
    String title = alerts.title(productId).orElse("");
    Map<String, String> vars = Map.of("productId", productId.toString(), "body", title);
    for (long buyerId : alerts.takeSubscribers(productId)) {
      notify.enqueue(buyerId, NotifyCategory.SERVICE, TemplateKey.RESTOCK_ALERT, vars);
    }
  }
}
