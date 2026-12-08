package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerOrdersPaid;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Tells each seller of a newly paid order to confirm it (SERVICE notice, queued via NotifyApi). */
@Component
class SellerNewOrderListener {

  private final NotifyApi notify;

  SellerNewOrderListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(SellerOrdersPaid event) {
    for (long sellerId : event.sellerIds()) {
      notify.enqueue(
          sellerId,
          NotifyCategory.SERVICE,
          TemplateKey.SELLER_NEW_ORDER,
          Map.of("orderNo", event.orderId().toString()));
    }
  }
}
