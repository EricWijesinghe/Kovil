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
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.PickupInfoView;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.returns.internal.ReturnRepository.PickupSource;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerReturnTerms;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller decisions on returns: approve, reject, pickup, receive, inspect. */
@Service
public class SellerReturnService {

  private static final int LIST_LIMIT = 50;

  private final ReturnRepository repo;
  private final SellerApi sellers;
  private final ReturnRefunder refunder;
  private final CourierAddressPort courierAddress;
  private final Clock clock;

  SellerReturnService(
      ReturnRepository repo,
      SellerApi sellers,
      ReturnRefunder refunder,
      CourierAddressPort courierAddress,
      Clock clock) {
    this.repo = repo;
    this.sellers = sellers;
    this.refunder = refunder;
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

  /** 반품 도착 확인: stamps the arrival that starts the 3-business-day auto refund (BR-30). */
  @Transactional
  public ReturnView receive(long sellerId, UUID id) {
    locked(sellerId, id, RECEIVED);
    repo.markReceived(id, clock.instant());
    return view(sellerId, id);
  }

  /** Passed RETURN refunds; passed EXCHANGE adds the replacement line; failed closes it. */
  @Transactional
  public ReturnView inspect(long sellerId, UUID id, InspectionRequest req) {
    ReturnStatus next = req.passed() ? COMPLETED : INSPECTION_FAILED;
    ReturnRow row = locked(sellerId, id, next);
    if (!req.passed()) {
      repo.update(
          id, new ReturnUpdate(INSPECTION_FAILED, null, null, null, req.note(), null, null));
    } else if (row.kind() == ReturnKind.EXCHANGE) {
      repo.update(id, exchangeCompletion(row, req.note()));
    } else {
      refunder.refund(row, req.note());
    }
    return view(sellerId, id);
  }

  private ReturnUpdate exchangeCompletion(ReturnRow row, String note) {
    UUID replacement =
        repo.insertReplacementLine(row.orderLineId(), row.exchangeSkuId(), row.qty());
    return new ReturnUpdate(COMPLETED, null, null, null, note, null, replacement);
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
