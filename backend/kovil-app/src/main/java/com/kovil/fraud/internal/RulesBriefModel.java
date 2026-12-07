package com.kovil.fraud.internal;

/**
 * Deterministic brief used when no model is available. Renders from the snapshot, not the prompt.
 */
final class RulesBriefModel {

  private RulesBriefModel() {}

  static String render(KpiSnapshot s) {
    return "Orders: %d placed, %d paid, %d cancelled; paid GMV %d KRW. Fraud: %d assessed, %d to review, %d blocked; %d review items open."
        .formatted(
            s.placed(),
            s.paid(),
            s.cancelled(),
            s.paidGmvKrw(),
            s.assessed(),
            s.reviewRequired(),
            s.blocked(),
            s.openReviews());
  }
}
