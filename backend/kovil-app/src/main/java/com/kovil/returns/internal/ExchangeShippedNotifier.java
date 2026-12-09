package com.kovil.returns.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnExchangeShipped;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Tells the buyer the exchange item's tracking number (S-29). */
@Component
class ExchangeShippedNotifier {

  private final NotifyApi notify;

  ExchangeShippedNotifier(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(ReturnExchangeShipped event) {
    notify.enqueue(
        event.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.EXCHANGE_SHIPPED,
        Map.of("orderNo", event.orderId().toString(), "trackingNo", event.trackingNo()));
  }
}
