package com.kovil.fraud.internal;

import org.springframework.stereotype.Component;

/**
 * Deterministic brief used when no model is configured. Renders from the snapshot, not the prompt.
 */
@Component
class RulesBriefModel implements BriefModel {

  @Override
  public String source() {
    return "RULES";
  }

  @Override
  public String summarize(KpiSnapshot s, String redactedPrompt) {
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
