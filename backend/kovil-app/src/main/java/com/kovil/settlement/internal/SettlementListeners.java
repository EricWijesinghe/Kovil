package com.kovil.settlement.internal;

import com.kovil.payment.api.PaymentEvents;
import com.kovil.settlement.api.SettlementInbound;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Consumer side of P3 events. Synchronous, so the ledger write joins the publisher's transaction.
 */
@Component
class SettlementListeners {

  private final SettlementService settlement;

  SettlementListeners(SettlementService settlement) {
    this.settlement = settlement;
  }

  @EventListener
  void onPaymentConfirmed(PaymentEvents.PaymentConfirmed event) {
    settlement.onPaymentConfirmed(event.orderId(), event.paymentId(), event.amountKrw());
  }

  @EventListener
  void onOrderConfirmed(SettlementInbound.OrderConfirmed event) {
    settlement.onOrderConfirmed(event.sellerOrderId());
  }

  @EventListener
  void onOrderDelivered(SettlementInbound.OrderDelivered event) {
    settlement.onOrderDelivered(event.sellerOrderId(), event.deliveredAt());
  }

  @EventListener
  void onSellerOrderCancelled(SettlementInbound.SellerOrderCancelled event) {
    settlement.onSellerOrderCancelled(
        event.sellerOrderId(), event.grossKrw(), event.recoveryKrw(), event.sellerRecoveryKrw());
  }

  @EventListener
  void onMarketingExpense(SettlementInbound.MarketingExpense event) {
    settlement.onMarketingExpense(event.sourceId(), event.amountKrw());
  }

  @EventListener
  void onMarketingExpenseReversed(SettlementInbound.MarketingExpenseReversed event) {
    settlement.onMarketingExpenseReversed(event.sourceId(), event.amountKrw());
  }

  @EventListener
  void onSellerOrderRefunded(SettlementInbound.SellerOrderRefunded event) {
    settlement.onSellerOrderRefunded(
        event.refundId(),
        event.sellerOrderId(),
        event.amountKrw(),
        event.recoveryKrw(),
        event.sellerRecoveryKrw());
  }
}
