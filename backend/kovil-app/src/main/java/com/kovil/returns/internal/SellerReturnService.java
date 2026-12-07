package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.APPROVED;
import static com.kovil.returns.api.ReturnStatus.COMPLETED;
import static com.kovil.returns.api.ReturnStatus.INSPECTION_FAILED;
import static com.kovil.returns.api.ReturnStatus.PICKUP_SCHEDULED;
import static com.kovil.returns.api.ReturnStatus.RECEIVED;
import static com.kovil.returns.api.ReturnStatus.REJECTED;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller decisions on returns: approve, reject, pickup, receive, inspect. */
@Service
public class SellerReturnService {

  private static final int LIST_LIMIT = 50;

  private final ReturnRepository repo;
  private final ApplicationEventPublisher events;
  private final com.kovil.timedeal.api.TimeDealApi timeDeals;
  private final Clock clock;

  SellerReturnService(
      ReturnRepository repo,
      ApplicationEventPublisher events,
      com.kovil.timedeal.api.TimeDealApi timeDeals,
      Clock clock) {
    this.repo = repo;
    this.events = events;
    this.timeDeals = timeDeals;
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

  @Transactional
  public ReturnView receive(long sellerId, UUID id) {
    locked(sellerId, id, RECEIVED);
    repo.update(id, ReturnUpdate.to(RECEIVED));
    return view(sellerId, id);
  }

  /** Passed RETURN refunds; passed EXCHANGE adds the replacement line; failed closes it. */
  @Transactional
  public ReturnView inspect(long sellerId, UUID id, InspectionRequest req) {
    ReturnStatus next = req.passed() ? COMPLETED : INSPECTION_FAILED;
    ReturnRow row = locked(sellerId, id, next);
    ReturnUpdate update =
        req.passed()
            ? completion(row, req.note())
            : new ReturnUpdate(INSPECTION_FAILED, null, null, null, req.note(), null, null);
    repo.update(id, update);
    return view(sellerId, id);
  }

  private ReturnUpdate completion(ReturnRow row, String note) {
    if (row.kind() == ReturnKind.EXCHANGE) {
      UUID replacement =
          repo.insertReplacementLine(row.orderLineId(), row.exchangeSkuId(), row.qty());
      return new ReturnUpdate(COMPLETED, null, null, null, note, null, replacement);
    }
    long amount = repo.refundAmount(row.orderLineId(), row.qty());
    ReturnRepository.LineFact line = repo.lineFact(row.orderLineId());
    if (row.qty() == line.qty()) {
      timeDeals.releaseLine(row.orderId(), line.skuId());
    }
    events.publishEvent(
        new ReturnRefundRequested(
            row.id(),
            row.orderId(),
            row.sellerOrderId(),
            row.buyerId(),
            amount,
            row.reason(),
            clock.instant()));
    return new ReturnUpdate(COMPLETED, null, null, null, note, amount, null);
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
