package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.APPROVED;
import static com.kovil.returns.api.ReturnStatus.COMPLETED;
import static com.kovil.returns.api.ReturnStatus.INSPECTION_FAILED;
import static com.kovil.returns.api.ReturnStatus.PICKUP_SCHEDULED;
import static com.kovil.returns.api.ReturnStatus.RECEIVED;
import static com.kovil.returns.api.ReturnStatus.REJECTED;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnExchangeShipped;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller decisions on returns: approve, reject, pickup, receive, inspect. */
@Service
public class SellerReturnService {

  private static final int LIST_LIMIT = 50;
  private static final int LIMIT = 200;

  /**
   * Calendar days are the cheap cutoff; 3 business days is never shorter, so it is a safe filter.
   */
  private static final Duration AUTO_REFUND_CALENDAR_FLOOR = Duration.ofDays(3);

  static final String AUTO_REFUND_NOTE =
      "Auto refund: not confirmed within 3 business days of arrival";

  private final ReturnRepository repo;
  private final ApplicationEventPublisher events;
  private final com.kovil.timedeal.api.TimeDealApi timeDeals;
  private final ReturnQuoteService quotes;
  private final FieldCipher cipher;
  private final Clock clock;

  SellerReturnService(
      ReturnRepository repo,
      ApplicationEventPublisher events,
      com.kovil.timedeal.api.TimeDealApi timeDeals,
      ReturnQuoteService quotes,
      FieldCipher cipher,
      Clock clock) {
    this.cipher = cipher;
    this.repo = repo;
    this.events = events;
    this.timeDeals = timeDeals;
    this.quotes = quotes;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<ReturnView> list(long sellerId, ReturnStatus status) {
    return repo.listForSeller(sellerId, status, LIST_LIMIT).stream().map(ReturnViews::of).toList();
  }

  @Transactional
  public ReturnView approve(long sellerId, UUID id) {
    locked(sellerId, id, APPROVED);
    repo.update(id, ReturnUpdate.to(APPROVED));
    return view(sellerId, id);
  }

  @Transactional
  public ReturnView reject(long sellerId, UUID id, String reason) {
    locked(sellerId, id, REJECTED);
    repo.update(id, new ReturnUpdate(REJECTED, reason, null, null, null, null, null));
    return view(sellerId, id);
  }

  @Transactional
  public ReturnView schedulePickup(long sellerId, UUID id, CarrierCode carrier, String trackingNo) {
    locked(sellerId, id, PICKUP_SCHEDULED);
    repo.update(
        id, new ReturnUpdate(PICKUP_SCHEDULED, null, carrier, trackingNo, null, null, null));
    return view(sellerId, id);
  }

  /** "Confirm return": the goods arrived. Starts the 3-business-day auto-refund clock (S-29). */
  @Transactional
  public ReturnView receive(long sellerId, UUID id) {
    locked(sellerId, id, RECEIVED);
    repo.update(id, ReturnUpdate.to(RECEIVED));
    repo.markReceived(id, clock.instant());
    return view(sellerId, id);
  }

  /**
   * Passed RETURN refunds; passed EXCHANGE records the exchange shipment and adds the replacement
   * line; failed closes it.
   */
  @Transactional
  public ReturnView inspect(long sellerId, UUID id, InspectionRequest req) {
    ReturnStatus next = req.passed() ? COMPLETED : INSPECTION_FAILED;
    ReturnRow row = locked(sellerId, id, next);
    ReturnUpdate update =
        req.passed()
            ? completion(row, req)
            : new ReturnUpdate(INSPECTION_FAILED, null, null, null, req.note(), null, null);
    repo.update(id, update);
    return view(sellerId, id);
  }

  /**
   * Runs once a day-ish: a RECEIVED return the seller did not decide within 3 business days of
   * arrival is refunded automatically. Returns how many were refunded.
   */
  @Transactional
  public int autoRefundOverdue(Instant now) {
    int refunded = 0;
    for (ReturnRow candidate : repo.receivedBefore(now.minus(AUTO_REFUND_CALENDAR_FLOOR), LIMIT)) {
      if (now.isBefore(
          BusinessDays.autoRefundDue(candidate.receivedAt(), BusinessDays.NO_HOLIDAYS))) {
        continue;
      }
      ReturnRow row = locked(candidate.sellerId(), candidate.id(), COMPLETED);
      repo.update(row.id(), refundUpdate(row, AUTO_REFUND_NOTE));
      refunded++;
    }
    return refunded;
  }

  private ReturnUpdate completion(ReturnRow row, InspectionRequest req) {
    if (row.kind() == ReturnKind.EXCHANGE) {
      return exchangeCompletion(row, req);
    }
    return refundUpdate(row, req.note());
  }

  private ReturnUpdate exchangeCompletion(ReturnRow row, InspectionRequest req) {
    if (req.exchangeCarrier() == null || req.exchangeTrackingNo() == null) {
      throw ReturnErrors.invalid("exchange carrier and tracking number are required");
    }
    repo.markExchangeShipment(row.id(), req.exchangeCarrier(), req.exchangeTrackingNo());
    UUID replacement =
        repo.insertReplacementLine(row.orderLineId(), row.exchangeSkuId(), row.qty());
    events.publishEvent(
        new ReturnExchangeShipped(
            row.id(), row.buyerId(), row.orderId(), req.exchangeTrackingNo()));
    return new ReturnUpdate(COMPLETED, null, null, null, req.note(), null, replacement);
  }

  /** Settles the refund: release the time deal, publish the refund request, COMPLETED. */
  private ReturnUpdate refundUpdate(ReturnRow row, String note) {
    ReturnQuoteService.Settled settled =
        quotes.settle(row.orderId(), row.id(), row.orderLineId(), row.qty(), row.sellerId());
    RefundCalculator.Step step = settled.step();
    long skuId = repo.lineFact(row.orderLineId()).skuId();
    if (settled.lineFullyReturned()) {
      timeDeals.releaseLine(row.orderId(), skuId);
    } else {
      timeDeals.releaseQty(row.orderId(), skuId, row.qty());
    }
    events.publishEvent(
        new ReturnRefundRequested(
            row.id(),
            row.orderId(),
            row.sellerOrderId(),
            row.buyerId(),
            step.grossKrw(),
            step.refundKrw(),
            step.recoveryKrw(),
            step.sellerRecoveryKrw(),
            row.reason(),
            clock.instant(),
            RefundAccountCodec.open(cipher, row.refundAccountEnc())));
    return new ReturnUpdate(COMPLETED, null, null, null, note, step.refundKrw(), null);
  }

  /** Row-locks the return for this seller and checks the requested transition. */
  private ReturnRow locked(long sellerId, UUID id, ReturnStatus next) {
    ReturnRow row = repo.lockForSeller(id, sellerId).orElseThrow(ReturnErrors::notFound);
    if (!row.status().canMoveTo(next)) {
      throw ReturnErrors.conflict(ReturnErrors.ILLEGAL_TRANSITION, row.status() + " -> " + next);
    }
    return row;
  }

  private ReturnView view(long sellerId, UUID id) {
    return repo.lockForSeller(id, sellerId)
        .map(ReturnViews::of)
        .orElseThrow(ReturnErrors::notFound);
  }
}
