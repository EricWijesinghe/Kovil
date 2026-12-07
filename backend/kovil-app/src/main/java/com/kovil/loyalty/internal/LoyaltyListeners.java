package com.kovil.loyalty.internal;

import com.kovil.order.api.OrderEvents;
import com.kovil.payment.api.PaymentEvents;
import com.kovil.referral.api.ReferralEvents;
import com.kovil.shipping.api.PurchaseConfirmed;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Synchronous consumers, so the points write joins the publisher's transaction. */
@Component
class LoyaltyListeners {

  private final OrderPointsService orderPoints;
  private final LoyaltyLedger ledger;
  private final LoyaltyService loyalty;

  LoyaltyListeners(OrderPointsService orderPoints, LoyaltyLedger ledger, LoyaltyService loyalty) {
    this.orderPoints = orderPoints;
    this.ledger = ledger;
    this.loyalty = loyalty;
  }

  @EventListener
  void onPointsSpendRequested(OrderEvents.PointsSpendRequested event) {
    loyalty.spendAtCheckout(
        event.buyerId(), event.orderId(), event.pointsKrw(), event.orderTotalKrw());
  }

  @EventListener
  void onPaymentConfirmed(PaymentEvents.PaymentConfirmed event) {
    orderPoints.recordPayment(event.orderId(), event.buyerId(), event.amountKrw());
  }

  @EventListener
  void onPurchaseConfirmed(PurchaseConfirmed event) {
    orderPoints.earnForOrder(event.orderId());
  }

  /** Referral bonus per side; the ledger's (user, kind, source) key makes a replay a no-op. */
  @EventListener
  void onReferralRewarded(ReferralEvents.ReferralRewarded event) {
    String source = "referral:" + event.refereeUserId();
    if (event.referrerPoints() > 0) {
      ledger.earn(
          event.referrerUserId(),
          LoyaltyLedger.EARN_REFERRAL,
          source + ":referrer",
          event.referrerPoints());
    }
    if (event.refereePoints() > 0) {
      ledger.earn(
          event.refereeUserId(),
          LoyaltyLedger.EARN_REFERRAL,
          source + ":referee",
          event.refereePoints());
    }
  }
}
