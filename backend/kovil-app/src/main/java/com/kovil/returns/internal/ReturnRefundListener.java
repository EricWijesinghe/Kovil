package com.kovil.returns.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.settlement.api.SettlementInbound;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Refunds an inspected return's amount through the payment module, then tells settlement to claw
 * back the seller share. Synchronous, so a PG failure or a settlement failure rolls back the return
 * completion. Lives here, not in payment, to keep payment free of returns.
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
    payments.refundPartial(
        event.orderId(), event.amountKrw(), "return " + event.returnId(), event.returnId());
    events.publishEvent(
        new SettlementInbound.SellerOrderRefunded(
            event.returnId(), event.sellerOrderId(), event.amountKrw()));
  }
}
