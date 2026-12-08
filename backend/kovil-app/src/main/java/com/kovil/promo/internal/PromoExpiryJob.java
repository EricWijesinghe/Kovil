package com.kovil.promo.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Publishes expiry events for ended, unused wallet coupons. Push delivery lives elsewhere. */
@Component
class PromoExpiryJob {

  private final PromoService promo;
  private final Clock clock;

  PromoExpiryJob(PromoService promo, Clock clock) {
    this.promo = promo;
    this.clock = clock;
  }

  @HeartbeatJob("promo-expiry-sweep")
  @Scheduled(fixedDelayString = "${kovil.promo.expiry-sweep-interval:PT5M}")
  void run() {
    promo.sweepExpired(clock.instant());
  }
}
