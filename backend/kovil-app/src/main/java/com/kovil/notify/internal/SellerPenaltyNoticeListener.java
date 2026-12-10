package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.seller.api.SellerPenaltyEvents.SellerCommissionNoticed;
import com.kovil.seller.api.SellerPenaltyEvents.SellerWarningIssued;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Warning and commission-change notices to sellers (SERVICE notices, AlimTalk when approved). */
@Component
class SellerPenaltyNoticeListener {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");
  private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;

  private final NotifyApi notify;

  SellerPenaltyNoticeListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void onWarning(SellerWarningIssued event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_WARNING,
        Map.of("warningCount", String.valueOf(event.warningsSinceBlock())));
  }

  @ApplicationModuleListener
  void onCommission(SellerCommissionNoticed event) {
    String effective = DATE.format(event.effectiveAt().atZone(KST));
    String rate = event.ratePercent().stripTrailingZeros().toPlainString();
    for (long sellerId : event.sellerIds()) {
      notify.enqueue(
          sellerId,
          NotifyCategory.SERVICE,
          TemplateKey.SELLER_COMMISSION_NOTICE,
          Map.of("rate", rate, "effectiveDate", effective));
    }
  }
}
