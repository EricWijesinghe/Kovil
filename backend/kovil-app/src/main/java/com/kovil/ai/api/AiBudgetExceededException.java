package com.kovil.ai.api;

/** Thrown before any model call once the month's token usage reaches the configured cap. */
public class AiBudgetExceededException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public AiBudgetExceededException(AiFeature feature, long usedTokens, long budgetTokens) {
    super(
        "AI monthly token budget exceeded for "
            + feature
            + ": used "
            + usedTokens
            + " of "
            + budgetTokens);
  }
}
