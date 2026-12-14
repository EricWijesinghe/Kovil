package com.kovil.returns.internal;

import static com.kovil.returns.api.ReturnStatus.COMPLETED;

import com.kovil.order.api.OrderStatusApi;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * The single refund path for a RETURN whose item is back with the seller: seller inspection pass
 * and the BR-30 auto refund both land here. Runs in the caller's transaction, which must hold the
 * return row lock. The refund event is synchronous (payment refund + settlement reversal), so a
 * failure rolls the completion back.
 */
@Component
class ReturnRefunder {

  private final ReturnRepository repo;
  private final ApplicationEventPublisher events;
  private final TimeDealApi timeDeals;
  private final ReturnQuoteService quotes;
  private final FieldCipher cipher;
  private final OrderStatusApi orders;
  private final Clock clock;

  ReturnRefunder(
      ReturnRepository repo,
      ApplicationEventPublisher events,
      TimeDealApi timeDeals,
      ReturnQuoteService quotes,
      FieldCipher cipher,
      OrderStatusApi orders,
      Clock clock) {
    this.repo = repo;
    this.events = events;
    this.timeDeals = timeDeals;
    this.quotes = quotes;
    this.cipher = cipher;
    this.orders = orders;
    this.clock = clock;
  }

  /** Refunds the row, marks it COMPLETED and rolls the order status up. Returns the cash refund. */
  long refund(ReturnRow row, String note) {
    orders.lockForReturn(row.orderId());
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
    repo.update(row.id(), new ReturnUpdate(COMPLETED, null, null, null, note, refund, null));
    orders.syncAfterReturn(row.orderId(), row.sellerOrderId());
    return refund;
  }
}
