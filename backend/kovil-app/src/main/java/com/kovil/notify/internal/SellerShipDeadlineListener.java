package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineNear;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Reminds the seller of an unshipped group one day before its dispatch deadline. The sellerOrderId
 * variable is unique per (template, seller) in notify_message, so a rescan sends it once.
 */
@Component
class SellerShipDeadlineListener {

  private final NotifyApi notify;

  SellerShipDeadlineListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(SellerShipDeadlineNear event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_SHIP_DEADLINE,
        Map.of(
            "orderNo", event.orderNo(),
            "product", event.productTitle(),
            "sellerOrderId", event.sellerOrderId().toString(),
            "deadline", SellerNewOrderListener.DEADLINE_FORMAT.format(event.shipDeadlineAt())));
  }
}
