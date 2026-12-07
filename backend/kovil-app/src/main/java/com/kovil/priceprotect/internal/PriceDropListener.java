package com.kovil.priceprotect.internal;

import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** On a price drop, tells recent buyers of the product they can claim the difference. */
@Component
class PriceDropListener {

  private final PriceProtectionRepository repo;
  private final NotifyApi notify;
  private final Clock clock;

  PriceDropListener(PriceProtectionRepository repo, NotifyApi notify, Clock clock) {
    this.repo = repo;
    this.notify = notify;
    this.clock = clock;
  }

  @EventListener
  void onPriceChanged(ProductPriceChanged event) {
    if (!PriceProtectionPolicy.isDrop(event.oldPriceKrw(), event.newPriceKrw())) {
      return;
    }
    Instant since = PriceProtectionPolicy.windowStart(Instant.now(clock));
    for (long buyerId : repo.dropRecipients(event.productId(), event.newPriceKrw(), since)) {
      notify.enqueue(
          buyerId,
          NotifyCategory.SERVICE,
          TemplateKey.PRICE_PROTECTION_AVAILABLE,
          Map.of("productId", event.productId().toString()));
    }
  }
}
