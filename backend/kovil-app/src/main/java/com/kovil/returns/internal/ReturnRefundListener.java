package com.kovil.returns.internal;

import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ReturnRefundRequested;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Refunds an inspected return's amount through the payment module. Synchronous, so a PG failure
 * rolls back the return completion. Lives here, not in payment, to keep payment free of returns.
 */
@Component
class ReturnRefundListener {

  private final PaymentApi payments;

  ReturnRefundListener(PaymentApi payments) {
    this.payments = payments;
  }

  @EventListener
  void onReturnRefundRequested(ReturnRefundRequested event) {
    payments.refundPartial(
        event.orderId(), event.amountKrw(), "return " + event.returnId(), event.returnId());
  }
}
