package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateRule;
import java.time.Duration;

/**
 * Per-key buckets for auth endpoints. Keys are client IPs or blind indexes, never raw contact data.
 */
final class AuthRateLimits {

  static final RateRule SIGN_IN = new RateRule("auth.signIn", 10, Duration.ofMinutes(1));
  static final RateRule SIGN_UP = new RateRule("auth.signUp", 5, Duration.ofHours(1));
  static final RateRule OTP_SEND = new RateRule("auth.otpSend", 3, Duration.ofMinutes(10));
  static final RateRule OTP_SEND_IP = new RateRule("auth.otpSendIp", 20, Duration.ofHours(1));
  static final RateRule OTP_SEND_DEVICE =
      new RateRule("auth.otpSendDevice", 5, Duration.ofHours(1));

  /** Stricter per-IP bucket for OTP sends from devices without a server-issued id. */
  static final RateRule OTP_SEND_UNVERIFIED_DEVICE =
      new RateRule("auth.otpSendUnverifiedDevice", 5, Duration.ofHours(1));

  /** Shared per-IP bucket for verification and reset mail requests (C-09, C-11). */
  static final RateRule EMAIL_LINK_IP = new RateRule("auth.emailLinkIp", 10, Duration.ofHours(1));

  static final RateRule REFRESH = new RateRule("auth.refresh", 30, Duration.ofMinutes(1));
  static final RateRule STAFF_CHALLENGE =
      new RateRule("auth.staffChallenge", 5, Duration.ofMinutes(1));
  static final RateRule STEP_UP = new RateRule("auth.stepUp", 5, Duration.ofMinutes(5));

  private AuthRateLimits() {}
}
