package com.kovil.likes.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * When a product is approved with sellable stock, tells the buyers who asked to hear about it.
 * MARKETING category: notify drops the alert for buyers without marketing consent. shortcut:
 * restock via a returned order (StockLedger.release) does not alert yet, only an approved product
 * does; add an inventory event when returns restock matters.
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
    if (!alerts.hasSellable(event.productId())) {
      return;
    }
    String title = alerts.title(event.productId()).orElse("");
    Map<String, String> vars = Map.of("headline", "재입고 알림", "body", title);
    for (long buyerId : alerts.takeSubscribers(event.productId())) {
      notify.enqueue(buyerId, NotifyCategory.MARKETING, TemplateKey.MARKETING_NOTICE, vars);
    }
  }
}
