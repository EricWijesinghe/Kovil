package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.api.PaymentEvents.VirtualAccountReminderDue;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** SERVICE notice to the buyer while a virtual account still awaits its deposit. */
@Component
class VirtualAccountNotifications {

  private final NotifyService notify;

  VirtualAccountNotifications(NotifyService notify) {
    this.notify = notify;
  }

  @EventListener
  void onVirtualAccountReminderDue(VirtualAccountReminderDue event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.VIRTUAL_ACCOUNT_REMINDER,
        Map.of(
            "orderNo", event.orderId().toString(),
            "amount", String.valueOf(event.amountKrw())));
  }
}
