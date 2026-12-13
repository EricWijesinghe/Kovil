package com.kovil.returns.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.order.api.OrderNumbers;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * S-29 "교환품 보내기": once an EXCHANGE passes inspection (COMPLETED with its replacement line), the
 * seller ships the replacement on a new waybill and the buyer gets the EXCHANGE_SHIPPED notice.
 */
@Service
public class ExchangeShipmentService {

  private final ReturnRepository repo;
  private final NotifyApi notify;
  private final OrderNumbers orderNumbers;
  private final Clock clock;

  ExchangeShipmentService(
      ReturnRepository repo, NotifyApi notify, OrderNumbers orderNumbers, Clock clock) {
    this.repo = repo;
    this.notify = notify;
    this.orderNumbers = orderNumbers;
    this.clock = clock;
  }

  @Transactional
  public ReturnView ship(long sellerId, UUID id, CarrierCode carrier, String trackingNo) {
    ReturnRow row = repo.lockForSeller(id, sellerId).orElseThrow(ReturnErrors::notFound);
    requireShippable(row);
    String tracking = trackingNo.strip();
    if (repo.waybillInUse(carrier, tracking, id)) {
      throw waybillInUse();
    }
    if (!markShipped(id, carrier, tracking, clock.instant())) {
      throw notShippable(row);
    }
    notify.enqueue(
        row.buyerId(),
        NotifyCategory.SERVICE,
        TemplateKey.EXCHANGE_SHIPPED,
        Map.of("orderNo", orderNo(row.orderId()), "trackingNo", tracking));
    return repo.lockForSeller(id, sellerId)
        .map(ReturnViews::of)
        .orElseThrow(ReturnErrors::notFound);
  }

  /** The unique waybill index closes the race between two concurrent exchanges. */
  private boolean markShipped(UUID id, CarrierCode carrier, String tracking, Instant at) {
    try {
      return repo.markExchangeShipped(id, carrier, tracking, at);
    } catch (DuplicateKeyException e) {
      throw waybillInUse();
    }
  }

  private static RuntimeException waybillInUse() {
    return ReturnErrors.conflict(
        ReturnErrors.WAYBILL_IN_USE, "This tracking number is already used for another parcel");
  }

  /** Passed inspection of an exchange, not yet shipped. Everything else is a 409. */
  private static void requireShippable(ReturnRow row) {
    boolean passedExchange =
        row.kind() == ReturnKind.EXCHANGE
            && row.status() == ReturnStatus.COMPLETED
            && row.replacementLineId() != null;
    if (!passedExchange || row.exchangeShippedAt() != null) {
      throw notShippable(row);
    }
  }

  private static RuntimeException notShippable(ReturnRow row) {
    String state = row.exchangeShippedAt() != null ? "already shipped" : row.status().name();
    return ReturnErrors.conflict(
        ReturnErrors.ILLEGAL_TRANSITION, row.kind() + " " + state + " -> EXCHANGE_SHIPPED");
  }

  private String orderNo(UUID orderId) {
    return orderNumbers.orderNoOf(orderId).orElse(orderId.toString());
  }
}
