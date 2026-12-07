package com.kovil.shipping.internal;

import com.kovil.shipping.api.PurchaseConfirmed;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Single path for 구매확정, manual (buyer) and automatic (job). The repository's status guard makes
 * each seller order transition once, so one PurchaseConfirmed per returned row, in the caller's
 * transaction.
 */
@Component
class PurchaseConfirmer {

  private final ShipmentRepository repo;
  private final ApplicationEventPublisher events;

  PurchaseConfirmer(ShipmentRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  List<ShipmentRepository.ConfirmedRef> confirm(UUID orderId, Instant cutoff, Instant now) {
    List<ShipmentRepository.ConfirmedRef> confirmed =
        repo.confirmDelivered(orderId, cutoff, now, ShippingPolicy.BATCH_SIZE);
    confirmed.forEach(
        c -> events.publishEvent(new PurchaseConfirmed(c.orderId(), c.sellerOrderId(), now)));
    return confirmed;
  }
}
