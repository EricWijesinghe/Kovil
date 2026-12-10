package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderStatusApi;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shipping.api.PurchaseConfirmation;
import com.kovil.shipping.api.ShipmentApi;
import com.kovil.shipping.api.ShipmentStatus;
import com.kovil.shipping.api.ShipmentView;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Waybill registration, tracking updates and buyer-scoped listing. */
@Service
class ShipmentService implements ShipmentApi {

  private static final Pattern TRACKING_NO = Pattern.compile("^[A-Za-z0-9-]{4,40}$");

  private final ShipmentRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final PurchaseConfirmer confirmer;
  private final OrderStatusApi orders;

  ShipmentService(
      ShipmentRepository repo,
      ApplicationEventPublisher events,
      Clock clock,
      PurchaseConfirmer confirmer,
      OrderStatusApi orders) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
    this.confirmer = confirmer;
    this.orders = orders;
  }

  @Override
  @Transactional
  public void register(UUID sellerOrderId, CarrierCode carrier, String trackingNo) {
    if (trackingNo == null || !TRACKING_NO.matcher(trackingNo).matches()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "trackingNo format invalid");
    }
    repo.findSellerOrder(sellerOrderId)
        .orElseThrow(() -> new IllegalArgumentException("unknown seller order " + sellerOrderId));
    repo.insertIfAbsent(Ids.newUuidV7(), sellerOrderId, carrier, trackingNo);
  }

  @Override
  public List<ShipmentView> listForOrder(long buyerId, UUID orderId) {
    if (!repo.orderOwnedBy(orderId, buyerId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
    }
    return repo.listForOrder(orderId);
  }

  @Override
  @Transactional
  public PurchaseConfirmation confirmPurchase(long buyerId, UUID orderId) {
    if (!repo.orderOwnedBy(orderId, buyerId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
    }
    int confirmed = confirmer.confirm(orderId, null, clock.instant()).size();
    if (confirmed == 0 && !repo.hasConfirmed(orderId)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "No delivered seller order to confirm");
    }
    return new PurchaseConfirmation(orderId, confirmed);
  }

  /** Applies one carrier snapshot. Delivered waybills also move the seller order forward. */
  @Transactional
  void applySnapshot(ShipmentRow row, TrackingSnapshot snapshot) {
    ShipmentStatus status = ShipmentStatus.from(snapshot.status());
    boolean delivered = status == ShipmentStatus.DELIVERED;
    Instant deliveredAt = delivered ? snapshot.lastEventAt() : null;
    repo.recordPoll(
        row.id(), status, deliveredAt, 0, clock.instant().plus(ShippingPolicy.POLL_INTERVAL));
    repo.insertEvent(row.id(), snapshot.lastEventAt(), status, snapshot.location());
    if (delivered) {
      repo.markSellerOrderDelivered(row.sellerOrderId(), deliveredAt)
          .ifPresent(
              d -> {
                events.publishEvent(
                    new OrderDelivered(d.orderId(), row.sellerOrderId(), deliveredAt, d.buyerId()));
                orders.syncAggregate(d.orderId());
              });
    }
  }

  /** Records a failed carrier call and schedules the next attempt with exponential backoff. */
  void recordFailure(ShipmentRow row) {
    int failures = row.pollFailures() + 1;
    Instant next = clock.instant().plus(ShippingPolicy.backoff(failures));
    repo.recordFailure(row.id(), failures, next);
  }
}
