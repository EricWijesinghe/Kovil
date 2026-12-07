package com.kovil.referral.api;

import jakarta.validation.constraints.Size;

public final class ReferralDtos {

  private ReferralDtos() {}

  /** {@code path} is relative to the storefront origin, e.g. /signup?ref=ABCD2345. */
  public record SummaryView(String code, String path, long rewardedCount, long earnedPoints) {}

  /** Accepts a bare code or a share link containing {@code ref=} or a trailing path segment. */
  public record ClaimRequest(@Size(max = 512) String code) {}

  /** Both flags false means nothing applied. Blocked attributions look identical to ineligible. */
  public record ClaimResult(boolean welcomePackIssued, boolean referralApplied) {}
}
