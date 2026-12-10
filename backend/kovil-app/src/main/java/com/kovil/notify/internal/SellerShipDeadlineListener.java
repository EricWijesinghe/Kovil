package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerShipDeadlinePassed;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineWarning;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * D-1 AlimTalk to the seller; delay notice to the buyer once the dispatch deadline has passed
 * (S-22).
 */
@Component
class SellerShipDeadlineListener {

  private final NotifyApi notify;

  SellerShipDeadlineListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void onWarning(SellerShipDeadlineWarning event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_SHIP_DEADLINE,
        Map.of("orderNo", event.sellerOrderId().toString()));
  }

  @ApplicationModuleListener
  void onPassed(SellerShipDeadlinePassed event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SHIPPING_DELAYED,
        Map.of("orderNo", event.orderId().toString()));
  }
}
