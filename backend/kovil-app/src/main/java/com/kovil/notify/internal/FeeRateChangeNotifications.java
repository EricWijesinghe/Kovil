package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.FeeRateChanged;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Sends each affected seller the fee change notice when a sales or payment rate is saved (A-10).
 */
@Component
class FeeRateChangeNotifications {

  private static final ZoneId SELLER_ZONE = ZoneId.of("Asia/Seoul");

  private final NotifyApi notify;

  FeeRateChangeNotifications(NotifyApi notify) {
    this.notify = notify;
  }

  @EventListener
  void onFeeRateChanged(FeeRateChanged event) {
    String rate = BigDecimal.valueOf(event.rateBp(), 2).stripTrailingZeros().toPlainString();
    String date = event.effectiveFrom().atZone(SELLER_ZONE).toLocalDate().toString();
    Map<String, String> vars = Map.of("scope", event.scope(), "rate", rate, "effectiveDate", date);
    for (long sellerId : event.sellerUserIds()) {
      notify.enqueue(sellerId, NotifyCategory.SERVICE, TemplateKey.FEE_RATE_CHANGED, vars);
    }
  }
}
