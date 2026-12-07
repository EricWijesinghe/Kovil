package com.kovil.shipping.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Automatic 구매확정: delivered seller orders older than the window, with no open return, become
 * PURCHASE_CONFIRMED through {@link PurchaseConfirmer}, the same path as the buyer button. One
 * batch per tick. shortcut: a backlog above BATCH_SIZE drains over several ticks, raise the batch
 * if that lags.
 */
@Component
public class PurchaseConfirmationJob {

  private static final Logger LOG = LoggerFactory.getLogger(PurchaseConfirmationJob.class);

  private final PurchaseConfirmer confirmer;
  private final Clock clock;
  private final int autoConfirmDays;

  PurchaseConfirmationJob(
      PurchaseConfirmer confirmer,
      Clock clock,
      @Value("${kovil.shipping.auto-confirm-days:" + ShippingPolicy.DEFAULT_AUTO_CONFIRM_DAYS + "}")
          int autoConfirmDays) {
    this.confirmer = confirmer;
    this.clock = clock;
    this.autoConfirmDays = autoConfirmDays;
  }

  @HeartbeatJob("shipping-purchase-confirm")
  @Scheduled(fixedDelayString = "${kovil.shipping.confirm-interval:PT10M}")
  @Transactional
  public int confirmDue() {
    Instant now = clock.instant();
    int count = confirmer.confirm(null, now.minus(Duration.ofDays(autoConfirmDays)), now).size();
    if (count > 0) {
      LOG.info("auto-confirmed {} seller orders", count);
    }
    return count;
  }
}
