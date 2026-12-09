package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.seller.api.SellerEvents.WarningIssued;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Tells the seller that a warning was recorded and how many they have (S-31). */
@Component
class SellerWarningListener {

  private final NotifyApi notify;

  SellerWarningListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(WarningIssued event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.WARNING_ISSUED,
        Map.of("count", String.valueOf(event.cumulative())));
  }
}
