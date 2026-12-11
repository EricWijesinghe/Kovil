package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderEvents.SellerGroupPaid;
import com.kovil.order.api.OrderEvents.SellerOrdersPaid;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Tells each seller of a newly paid order what to confirm and by when (SERVICE notice, via
 * NotifyApi).
 */
@Component
class SellerNewOrderListener {

  static final DateTimeFormatter DEADLINE_FORMAT =
      DateTimeFormatter.ofPattern("MM/dd HH:mm").withZone(ZoneId.of("Asia/Seoul"));

  private final NotifyApi notify;

  SellerNewOrderListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(SellerOrdersPaid event) {
    for (SellerGroupPaid group : event.groups()) {
      notify.enqueue(
          group.sellerId(),
          NotifyCategory.SERVICE,
          TemplateKey.SELLER_NEW_ORDER,
          Map.of(
              "orderNo", event.orderNo(),
              "product", group.productTitle(),
              "option", group.option(),
              "deadline", DEADLINE_FORMAT.format(group.shipDeadlineAt())));
    }
  }
}
