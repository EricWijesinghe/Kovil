package com.kovil.shipping.internal;

import com.kovil.order.api.PurchaseAutoConfirmed;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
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
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final int autoConfirmDays;

  PurchaseConfirmationJob(
      PurchaseConfirmer confirmer,
      ApplicationEventPublisher events,
      Clock clock,
      @Value("${kovil.shipping.auto-confirm-days:" + ShippingPolicy.DEFAULT_AUTO_CONFIRM_DAYS + "}")
          int autoConfirmDays) {
    this.confirmer = confirmer;
    this.events = events;
    this.clock = clock;
    this.autoConfirmDays = autoConfirmDays;
  }

  @HeartbeatJob("shipping-purchase-confirm")
  @Scheduled(fixedDelayString = "${kovil.shipping.confirm-interval:PT10M}")
  @Transactional
  public int confirmDue() {
    Instant now = clock.instant();
    List<ShipmentRepository.ConfirmedRef> confirmed =
        confirmer.confirm(null, now.minus(Duration.ofDays(autoConfirmDays)), now);
    confirmed.forEach(
        c ->
            events.publishEvent(
                new PurchaseAutoConfirmed(c.orderId(), c.sellerOrderId(), c.buyerId())));
    int count = confirmed.size();
    if (count > 0) {
      LOG.info("auto-confirmed {} seller orders", count);
    }
    return count;
  }
}
