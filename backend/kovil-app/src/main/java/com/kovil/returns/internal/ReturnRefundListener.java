package com.kovil.returns.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.settlement.api.SettlementInbound;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Refunds an inspected return's cash through the payment module, then tells settlement the gross
 * returned and the coupon recovery kept. Synchronous, so a PG failure or a settlement failure rolls
 * back the return completion. Lives here, not in payment, to keep payment free of returns.
 */
@Component
class ReturnRefundListener {

  private final PaymentApi payments;
  private final ApplicationEventPublisher events;

  ReturnRefundListener(PaymentApi payments, ApplicationEventPublisher events) {
    this.payments = payments;
    this.events = events;
  }

  @EventListener
  void onReturnRefundRequested(ReturnRefundRequested event) {
    if (event.refundKrw() > 0) {
      payments.refundPartial(
          event.orderId(),
          event.refundKrw(),
          event.recoveryKrw(),
          "return " + event.returnId(),
          event.returnId(),
          event.refundAccount());
    }
    events.publishEvent(
        new SettlementInbound.SellerOrderRefunded(
            event.returnId(),
            event.sellerOrderId(),
            event.grossKrw(),
            event.recoveryKrw(),
            event.sellerRecoveryKrw()));
  }
}
