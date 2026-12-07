package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls carriers for undelivered waybills. Lease-based claims let instances share the work. */
@Component
class TrackingPoller {

  private static final Logger LOG = LoggerFactory.getLogger(TrackingPoller.class);

  private final ShipmentRepository repo;
  private final ShipmentService service;
  private final CarrierTrackingPort carriers;
  private final Clock clock;

  TrackingPoller(
      ShipmentRepository repo, ShipmentService service, CarrierTrackingPort carriers, Clock clock) {
    this.repo = repo;
    this.service = service;
    this.carriers = carriers;
    this.clock = clock;
  }

  @HeartbeatJob("shipping-tracking-poll")
  @Scheduled(fixedDelayString = "${kovil.shipping.poll-interval:PT1M}")
  public void pollDue() {
    Instant now = clock.instant();
    List<ShipmentRow> due =
        repo.claimDue(now, now.plus(ShippingPolicy.POLL_LEASE), ShippingPolicy.BATCH_SIZE);
    due.forEach(this::pollIsolated);
    if (!due.isEmpty()) {
      LOG.info("tracking poll claimed {} waybills", due.size());
    }
  }

  /** One bad shipment must not block the rows behind it; its lease expires and it is retried. */
  void pollIsolated(ShipmentRow row) {
    try {
      pollOne(row);
    } catch (RuntimeException ex) {
      LOG.error("tracking poll failed for shipment {}", row.id(), ex);
    }
  }

  void pollOne(ShipmentRow row) {
    try {
      TrackingSnapshot snapshot = carriers.track(row.carrier(), row.trackingNo());
      service.applySnapshot(row, snapshot);
    } catch (CarrierUnavailableException ex) {
      LOG.warn("carrier unavailable for shipment {}", row.id(), ex);
      service.recordFailure(row);
    }
  }
}
