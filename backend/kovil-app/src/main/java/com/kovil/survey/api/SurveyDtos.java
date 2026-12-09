package com.kovil.survey.api;

import java.util.List;

/** Request and response bodies for the style survey. Money is whole KRW. */
public final class SurveyDtos {

  private SurveyDtos() {}

  /**
   * Survey submit. styles is required (2 to 6 codes). Every other field may be null when the member
   * skipped that step. Budget is both-or-neither.
   */
  public record StyleSurveyRequest(
      List<String> styles,
      List<String> categories,
      String sizeSystem,
      String size,
      Long budgetMinKrw,
      Long budgetMaxKrw) {}

  /** Stored answers. Empty lists when a step was skipped. */
  public record StyleSurveyView(
      List<String> styles,
      List<String> categories,
      String sizeSystem,
      String size,
      Long budgetMinKrw,
      Long budgetMaxKrw) {}

  /**
   * completed is false until the first successful submit; answers is then null. skipped is true
   * once the member chose Skip, so Home and My stop prompting until the survey is completed.
   */
  public record StyleSurveyStatus(boolean completed, StyleSurveyView answers, boolean skipped) {}

  /** couponIssued is true only on the first completion; later edits never re-issue the coupon. */
  public record SubmitResult(boolean couponIssued) {}
}
