package com.kovil.order.internal;

import com.kovil.order.api.OrderPaymentApi;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.payment.api.PaymentEvents.PaymentFailed;
import com.kovil.payment.api.PaymentEvents.VirtualAccountIssued;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Moves an order to PAID once Toss approves it, keeps a waiting-for-deposit order's stock hold
 * alive, and cancels the order when the payment fails.
 */
@Component
class PaymentOrderListeners {

  private final OrderRepository repo;
  private final OrderPaymentApi payments;

  PaymentOrderListeners(OrderRepository repo, OrderPaymentApi payments) {
    this.repo = repo;
    this.payments = payments;
  }

  @ApplicationModuleListener
  void onPaymentConfirmed(PaymentConfirmed event) {
    payments.markPaid(event.orderId());
  }

  @ApplicationModuleListener
  void onVirtualAccountIssued(VirtualAccountIssued event) {
    repo.extendReservation(event.orderId(), event.dueAt());
  }

  @ApplicationModuleListener
  void onPaymentFailed(PaymentFailed event) {
    payments.markPaymentFailed(event.orderId());
  }
}
