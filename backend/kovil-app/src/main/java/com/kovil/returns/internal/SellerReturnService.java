package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.APPROVED;
import static com.kovil.returns.api.ReturnStatus.COMPLETED;
import static com.kovil.returns.api.ReturnStatus.INSPECTION_FAILED;
import static com.kovil.returns.api.ReturnStatus.PICKUP_SCHEDULED;
import static com.kovil.returns.api.ReturnStatus.RECEIVED;
import static com.kovil.returns.api.ReturnStatus.REJECTED;

import com.kovil.address.api.CourierAddressPort;
import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.PickupInfoView;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.returns.internal.ReturnRepository.PickupSource;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerReturnTerms;
import com.kovil.shared.crypto.FieldCipher;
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
  private final SellerApi sellers;
  private final ApplicationEventPublisher events;
  private final com.kovil.timedeal.api.TimeDealApi timeDeals;
  private final ReturnQuoteService quotes;
  private final CourierAddressPort courierAddress;
  private final FieldCipher cipher;
  private final Clock clock;

  SellerReturnService(
      ReturnRepository repo,
      SellerApi sellers,
      ApplicationEventPublisher events,
      com.kovil.timedeal.api.TimeDealApi timeDeals,
      ReturnQuoteService quotes,
      CourierAddressPort courierAddress,
      FieldCipher cipher,
      Clock clock) {
    this.cipher = cipher;
    this.repo = repo;
    this.sellers = sellers;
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

  /**
   * Approval needs a return address in store settings; the buyer has nowhere to send the item
   * otherwise.
   */
  @Transactional
  public ReturnView approve(long sellerId, UUID id) {
    locked(sellerId, id, APPROVED);
    SellerReturnTerms terms =
        sellers
            .returnTermsOf(sellerId)
            .filter(t -> !t.returnAddress().isBlank())
            .orElseThrow(
                () -> ReturnErrors.invalid("set a return address in store settings first"));
    repo.update(id, ReturnUpdate.approved(terms.returnAddress(), terms.returnFeeKrw()));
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
