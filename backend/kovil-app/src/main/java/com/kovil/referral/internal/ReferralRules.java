package com.kovil.referral.internal;

import java.time.Duration;

/**
 * Business thresholds and fraud caps from 07-growth 30.5 (Assumption values, verify before launch).
 */
final class ReferralRules {

  static final Duration NEW_ACCOUNT_WINDOW = Duration.ofDays(7);
  static final Duration DAY = Duration.ofDays(1);
  static final Duration YEAR = Duration.ofDays(365);
  static final long MIN_QUALIFYING_ORDER_KRW = 20_000L;
  static final long REFERRER_REWARD_KRW = 3_000L;
  static final long REFEREE_REWARD_KRW = 3_000L;
  static final long REFERRER_ANNUAL_CAP_KRW = 100_000L;
  static final int MAX_REFERRALS_PER_REFERRER_PER_DAY = 10;
  static final int MAX_ATTRIBUTIONS_PER_IP_PER_DAY = 5;
  static final int MAX_WELCOME_PACKS_PER_IP_PER_DAY = 3;
  static final int MAX_DEVICE_ID_LENGTH = 128;
  static final int CODE_GENERATION_ATTEMPTS = 3;

  private ReferralRules() {}
}
