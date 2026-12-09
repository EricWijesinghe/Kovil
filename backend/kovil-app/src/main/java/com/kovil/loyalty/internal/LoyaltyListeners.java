package com.kovil.loyalty.internal;

<<<<<<< HEAD
import com.kovil.community.api.CommunityEvents.PostWithdrawn;
=======
import com.kovil.community.api.CommunityEvents;
>>>>>>> origin/main
import com.kovil.order.api.OrderEvents;
import com.kovil.payment.api.PaymentEvents;
import com.kovil.referral.api.ReferralEvents;
import com.kovil.review.api.ReviewEvents;
import com.kovil.shipping.api.PurchaseConfirmed;
import java.time.Clock;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Synchronous consumers, so the points write joins the publisher's transaction. */
@Component
class LoyaltyListeners {

  private final OrderPointsService orderPoints;
  private final LoyaltyLedger ledger;
  private final LoyaltyService loyalty;
  private final ActivityPoints activity;
  private final LoyaltyPointsProperties props;
  private final Clock clock;

  LoyaltyListeners(
      OrderPointsService orderPoints,
      LoyaltyLedger ledger,
      LoyaltyService loyalty,
      ActivityPoints activity,
      LoyaltyPointsProperties props,
      Clock clock) {
    this.orderPoints = orderPoints;
    this.ledger = ledger;
    this.loyalty = loyalty;
    this.activity = activity;
    this.props = props;
    this.clock = clock;
  }

  @EventListener
  void onReviewPublished(ReviewEvents.ReviewPublished event) {
    activity.earnReview(
        event.userId(), event.orderId(), event.productId(), event.withPhoto(), event.bodyLength());
  }

  @EventListener
  void onReviewDeleted(ReviewEvents.ReviewDeleted event) {
    activity.reclaimReview(event.userId(), event.orderId(), event.productId(), clock.instant());
  }

<<<<<<< HEAD
  /** A post hidden or deleted claws back its OOTD earn in the same transaction (A-13). */
  @EventListener
  void onPostWithdrawn(PostWithdrawn event) {
    activity.reclaimPost(event.authorId(), event.postId());
=======
  /** Deleted or auto-hidden posts give back what they earned inside the window (C-66, A-13). */
  @EventListener
  void onPostRemoved(CommunityEvents.PostRemoved event) {
    activity.reclaimOotd(event.authorId(), event.postId(), clock.instant());
>>>>>>> origin/main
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
    if (props.purchaseAccrualEnabled()) {
      orderPoints.earnForOrder(event.orderId());
    }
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
