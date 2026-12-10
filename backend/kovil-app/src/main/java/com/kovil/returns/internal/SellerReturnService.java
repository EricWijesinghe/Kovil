package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.APPROVED;
import static com.kovil.returns.api.ReturnStatus.COMPLETED;
import static com.kovil.returns.api.ReturnStatus.INSPECTION_FAILED;
import static com.kovil.returns.api.ReturnStatus.INSPECTION_PASSED;
import static com.kovil.returns.api.ReturnStatus.PICKUP_SCHEDULED;
import static com.kovil.returns.api.ReturnStatus.RECEIVED;
import static com.kovil.returns.api.ReturnStatus.REJECTED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.PickupInfoView;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.returns.internal.ReturnRepository.PickupSource;
import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller decisions on returns: approve, reject, pickup, receive, inspect. */
@Service
public class SellerReturnService {

  private static final int LIST_LIMIT = 50;
  private static final int AUTO_REFUND_BATCH = 100;

  /**
   * Calendar prefilter wider than 3 business days; BusinessDays.autoRefundDue is the real check.
   */
  private static final Duration AUTO_REFUND_PREFILTER = Duration.ofDays(5);

  static final String AUTO_REFUND_NOTE = "Auto refund: not confirmed within 3 business days";

  private final ReturnRepository repo;
  private final ApplicationEventPublisher events;
  private final com.kovil.timedeal.api.TimeDealApi timeDeals;
  private final ReturnQuoteService quotes;
  private final CourierAddressPort courierAddress;
  private final FieldCipher cipher;
  private final NotifyApi notify;
  private final Clock clock;

  SellerReturnService(
      ReturnRepository repo,
      ApplicationEventPublisher events,
      com.kovil.timedeal.api.TimeDealApi timeDeals,
      ReturnQuoteService quotes,
      CourierAddressPort courierAddress,
      FieldCipher cipher,
      NotifyApi notify,
      Clock clock) {
    this.cipher = cipher;
    this.notify = notify;
    this.repo = repo;
    this.events = events;
    this.timeDeals = timeDeals;
    this.quotes = quotes;
    this.courierAddress = courierAddress;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<ReturnView> list(long sellerId, ReturnStatus status) {
    return repo.listForSeller(sellerId, status, LIST_LIMIT).stream().map(ReturnViews::of).toList();
  }

  /** Copy block for the buyer's pickup, built from the buyer's address book entry. */
  @Transactional(readOnly = true)
  public PickupInfoView pickupInfo(long sellerId, UUID id) {
    ReturnRow row = repo.lockForSeller(id, sellerId).orElseThrow(ReturnErrors::notFound);
    PickupSource src = repo.pickupSource(id, sellerId).orElseThrow(ReturnErrors::notFound);
    CourierAddress to = courierAddress.courierAddress(row.buyerId(), src.addressId());
    return new PickupInfoView(
        PickupInfoText.render(to, src),
        RefundCalculator.buyerShippingKrw(row.reason(), src.shippingKrw()));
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

  /** Stamps the receipt time that starts the 3-business-day auto refund clock. */
  @Transactional
  public ReturnView receive(long sellerId, UUID id) {
    locked(sellerId, id, RECEIVED);
    repo.markReceived(id, clock.instant());
    return view(sellerId, id);
  }

  /**
   * Passed RETURN refunds now. Passed EXCHANGE waits for the replacement shipment. Failed closes
   * it.
   */
  @Transactional
  public ReturnView inspect(long sellerId, UUID id, InspectionRequest req) {
    ReturnRow row = lockRow(sellerId, id);
    if (!req.passed()) {
      requireMove(row, INSPECTION_FAILED);
      repo.update(
          id, new ReturnUpdate(INSPECTION_FAILED, null, null, null, req.note(), null, null));
    } else if (row.kind() == ReturnKind.EXCHANGE) {
      requireMove(row, INSPECTION_PASSED);
      repo.update(
          id, new ReturnUpdate(INSPECTION_PASSED, null, null, null, req.note(), null, null));
    } else {
      requireMove(row, COMPLETED);
      repo.update(id, completion(row, req.note()));
    }
    return view(sellerId, id);
  }

  /** Seller ships the replacement for a passed EXCHANGE: tracking saved, line added, buyer told. */
  @Transactional
  public ReturnView shipExchange(long sellerId, UUID id, CarrierCode carrier, String trackingNo) {
    ReturnRow row = lockRow(sellerId, id);
    requireMove(row, COMPLETED);
    if (row.kind() != ReturnKind.EXCHANGE) {
      throw ReturnErrors.conflict(ReturnErrors.ILLEGAL_TRANSITION, "not an exchange");
    }
    repo.setExchangeShipment(id, carrier, trackingNo);
    UUID replacement =
        repo.insertReplacementLine(row.orderLineId(), row.exchangeSkuId(), row.qty());
    repo.update(id, new ReturnUpdate(COMPLETED, null, null, null, null, null, replacement));
    notify.enqueue(
        row.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.EXCHANGE_SHIPPED,
        Map.of("orderNo", row.orderId().toString(), "trackingNo", trackingNo));
    return view(sellerId, id);
  }

  /** Candidate RETURN rows received long enough ago to maybe be due. Re-checked per row. */
  @Transactional(readOnly = true)
  public List<UUID> autoRefundCandidates(Instant now) {
    return repo.unconfirmedReturnsReceivedBefore(
        now.minus(AUTO_REFUND_PREFILTER), AUTO_REFUND_BATCH);
  }

  /**
   * Refunds a RETURN the seller did not confirm within 3 business days of receipt. Returns false
   * when the row is no longer due or no longer RECEIVED (the seller acted first).
   */
  @Transactional
  public boolean autoRefund(UUID id, Instant now) {
    ReturnRow row = repo.lockById(id).orElse(null);
    if (row == null
        || row.status() != RECEIVED
        || row.kind() != ReturnKind.RETURN
        || row.receivedAt() == null
        || !BusinessDays.autoRefundDue(row.receivedAt(), now, BusinessDays.NO_HOLIDAYS)) {
      return false;
    }
    repo.update(id, completion(row, AUTO_REFUND_NOTE));
    return true;
  }

  private ReturnUpdate completion(ReturnRow row, String note) {
    ReturnQuoteService.Settled settled =
        quotes.settle(row.orderId(), row.id(), row.orderLineId(), row.qty(), row.sellerId());
    RefundCalculator.Step step = settled.step();
    long refund = RefundCalculator.refundAfterShipping(step.refundKrw(), row.reason());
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
            refund,
            step.recoveryKrw(),
            step.sellerRecoveryKrw(),
            row.reason(),
            clock.instant(),
            RefundAccountCodec.open(cipher, row.refundAccountEnc())));
    return new ReturnUpdate(COMPLETED, null, null, null, note, refund, null);
  }

  private ReturnRow lockRow(long sellerId, UUID id) {
    return repo.lockForSeller(id, sellerId).orElseThrow(ReturnErrors::notFound);
  }

  private static void requireMove(ReturnRow row, ReturnStatus next) {
    if (!row.status().canMoveTo(next)) {
      throw ReturnErrors.conflict(ReturnErrors.ILLEGAL_TRANSITION, row.status() + " -> " + next);
    }
  }

  /** Row-locks the return for this seller and checks the requested transition. */
  private ReturnRow locked(long sellerId, UUID id, ReturnStatus next) {
    ReturnRow row = lockRow(sellerId, id);
    requireMove(row, next);
    return row;
  }

  private ReturnView view(long sellerId, UUID id) {
    return repo.lockForSeller(id, sellerId)
        .map(ReturnViews::of)
        .orElseThrow(ReturnErrors::notFound);
  }
}
