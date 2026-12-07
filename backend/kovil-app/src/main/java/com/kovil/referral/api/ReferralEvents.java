package com.kovil.referral.api;

/**
 * Outbound events. Loyalty consumes {@link ReferralRewarded} to credit points; the promo module
 * consumes {@link WelcomePackRequested} to issue the coupon bundle named by {@code bundleKey}.
 */
public final class ReferralEvents {

  public static final String WELCOME_BUNDLE = "WELCOME_V1";

  private ReferralEvents() {}

  public record ReferralRewarded(
      long referrerUserId, long refereeUserId, long referrerPoints, long refereePoints) {}

  public record WelcomePackRequested(long userId, String bundleKey) {}
}
