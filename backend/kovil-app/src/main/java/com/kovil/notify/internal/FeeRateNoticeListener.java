package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.FeeChangeScheduled;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** AlimTalk and notice to every approved seller when a fee increase is scheduled (S-34). */
@Component
class FeeRateNoticeListener {

  static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final NotifyApi notify;

  FeeRateNoticeListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(FeeChangeScheduled event) {
    Map<String, String> variables =
        Map.of(
            "rate", percentLabel(event.rateBp()),
            "date", event.effectiveFrom().atZone(SEOUL).toLocalDate().toString());
    for (long sellerId : event.sellerIds()) {
      notify.enqueue(sellerId, NotifyCategory.SERVICE, TemplateKey.FEE_RATE_NOTICE, variables);
    }
  }

  /** Basis points to a percent label without trailing zeros: 400 to "4%", 150 to "1.5%". */
  static String percentLabel(int bp) {
    return BigDecimal.valueOf(bp, 2).stripTrailingZeros().toPlainString() + "%";
  }
}
