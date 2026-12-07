package com.kovil.referral.internal;

import static com.kovil.referral.internal.ReferralRules.MIN_QUALIFYING_ORDER_KRW;
import static com.kovil.referral.internal.ReferralRules.REFEREE_REWARD_KRW;
import static com.kovil.referral.internal.ReferralRules.REFERRER_ANNUAL_CAP_KRW;
import static com.kovil.referral.internal.ReferralRules.REFERRER_REWARD_KRW;
import static com.kovil.referral.internal.ReferralRules.YEAR;

import com.kovil.referral.api.ReferralEvents.ReferralRewarded;
import com.kovil.shipping.api.PurchaseConfirmed;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Pays both sides on the referee's first qualifying 구매확정 (same transaction, like SettlementBridge).
 * The referrer's annual cap is enforced under a per-referrer advisory lock.
 */
@Component
class ReferralRewardListener {

  private final ReferralRepository repository;
  private final ApplicationEventPublisher events;

  ReferralRewardListener(ReferralRepository repository, ApplicationEventPublisher events) {
    this.repository = repository;
    this.events = events;
  }

  @EventListener
  void onConfirmed(PurchaseConfirmed event) {
    repository
        .findAttributedForOrder(event.orderId())
        .filter(order -> order.totalKrw() >= MIN_QUALIFYING_ORDER_KRW)
        .ifPresent(order -> reward(order, Instant.now()));
  }

  private void reward(ReferralRepository.AttributedOrder order, Instant now) {
    repository.lockReferrer(order.referrerId());
    long earned = repository.rewardedPointsSince(order.referrerId(), now.minus(YEAR));
    long referrerPoints =
        Math.max(0, Math.min(REFERRER_REWARD_KRW, REFERRER_ANNUAL_CAP_KRW - earned));
    if (repository.markRewarded(order.referralId(), referrerPoints, REFEREE_REWARD_KRW, now) == 0) {
      return;
    }
    events.publishEvent(
        new ReferralRewarded(
            order.referrerId(), order.refereeId(), referrerPoints, REFEREE_REWARD_KRW));
  }
}
