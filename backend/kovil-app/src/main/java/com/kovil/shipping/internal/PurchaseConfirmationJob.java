package com.kovil.shipping.internal;

import com.kovil.shipping.api.PurchaseConfirmed;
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
 * PURCHASE_CONFIRMED. One batch per tick; the event is published in the same transaction. shortcut:
 * a backlog above BATCH_SIZE drains over several ticks, raise the batch if that lags.
 */
@Component
public class PurchaseConfirmationJob {

  private static final Logger LOG = LoggerFactory.getLogger(PurchaseConfirmationJob.class);

  private final ShipmentRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final int autoConfirmDays;

  PurchaseConfirmationJob(
      ShipmentRepository repo,
      ApplicationEventPublisher events,
      Clock clock,
      @Value("${kovil.shipping.auto-confirm-days:" + ShippingPolicy.DEFAULT_AUTO_CONFIRM_DAYS + "}")
          int autoConfirmDays) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
    this.autoConfirmDays = autoConfirmDays;
  }

  @Scheduled(fixedDelayString = "${kovil.shipping.confirm-interval:PT10M}")
  @Transactional
  public int confirmDue() {
    Instant now = clock.instant();
    Instant cutoff = now.minus(Duration.ofDays(autoConfirmDays));
    List<ShipmentRepository.ConfirmedRef> confirmed =
        repo.confirmDue(now, cutoff, ShippingPolicy.BATCH_SIZE);
    confirmed.forEach(
        c -> events.publishEvent(new PurchaseConfirmed(c.orderId(), c.sellerOrderId(), now)));
    if (!confirmed.isEmpty()) {
      LOG.info("auto-confirmed {} seller orders", confirmed.size());
    }
    return confirmed.size();
  }
}
