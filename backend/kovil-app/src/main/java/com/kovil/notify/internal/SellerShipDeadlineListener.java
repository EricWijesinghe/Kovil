package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerShipDeadlineNear;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Reminds the seller of an unshipped group one day before its dispatch deadline. Keyed by the
 * seller group, so a rescan of the same group queues nothing new.
 */
@Component
class SellerShipDeadlineListener {

  private final NotifyApi notify;

  SellerShipDeadlineListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(SellerShipDeadlineNear event) {
    notify.enqueueOnce(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_SHIP_DEADLINE,
        Map.of(
            "orderNo", event.orderNo(),
            "product", event.productTitle(),
            "deadline", SellerNewOrderListener.DEADLINE_FORMAT.format(event.shipDeadlineAt())),
        event.sellerOrderId().toString());
  }
}
