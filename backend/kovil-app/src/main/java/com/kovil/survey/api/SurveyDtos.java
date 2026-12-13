package com.kovil.survey.api;

import java.util.List;

/** Request and response bodies for the style survey. Money is whole KRW. */
public final class SurveyDtos {

  private SurveyDtos() {}

  /**
   * Survey submit. styles is required (2 to 6 codes). Every other field may be null when the member
   * skipped that step. Budget is both-or-neither. waist is the pants waist in the size system;
   * heightCm is optional (prototype c-quiz-3).
   */
  public record StyleSurveyRequest(
      List<String> styles,
      List<String> categories,
      String sizeSystem,
      String size,
      Long budgetMinKrw,
      Long budgetMaxKrw,
      String waist,
      Integer heightCm) {

    public StyleSurveyRequest(
        List<String> styles,
        List<String> categories,
        String sizeSystem,
        String size,
        Long budgetMinKrw,
        Long budgetMaxKrw) {
      this(styles, categories, sizeSystem, size, budgetMinKrw, budgetMaxKrw, null, null);
    }
  }

  /** Stored answers. Empty lists when a step was skipped. */
  public record StyleSurveyView(
      List<String> styles,
      List<String> categories,
      String sizeSystem,
      String size,
      Long budgetMinKrw,
      Long budgetMaxKrw,
      String waist,
      Integer heightCm) {

    public StyleSurveyView(
        List<String> styles,
        List<String> categories,
        String sizeSystem,
        String size,
        Long budgetMinKrw,
        Long budgetMaxKrw) {
      this(styles, categories, sizeSystem, size, budgetMinKrw, budgetMaxKrw, null, null);
    }
  }

  /**
   * completed is false until the first successful submit; answers is then null. skipped is true
   * once the member chose Skip, so Home and My keep the quiz band until the survey is completed
   * (C-14).
   */
  public record StyleSurveyStatus(boolean completed, StyleSurveyView answers, boolean skipped) {

    public StyleSurveyStatus(boolean completed, StyleSurveyView answers) {
      this(completed, answers, false);
    }
  }

  /** couponIssued is true only on the first completion; later edits never re-issue the coupon. */
  public record SubmitResult(boolean couponIssued) {}
}
