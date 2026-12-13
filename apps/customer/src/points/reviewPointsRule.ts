/**
 * Review points rule (improvement report 관-02): a share of the paid amount, capped. Mirrors the
 * backend `system.api.ReviewPointsRule`; the server stays the authority and the review form uses
 * the exact figures from GET /v1/me/review-eligibility. Use these defaults only for copy lines
 * that have no order in context (confirm sheet, points how-to-earn rows, checkout earn line).
 */
export interface ReviewPointsRule {
  ratePercent: number;
  maxPoints: number;
  /** Under this paid amount a photo alone does not earn; the text minimum is needed. */
  textOnlyBelowKrw: number;
  /** Body length a text review needs to earn (and the form's minimum). */
  minChars: number;
}

export const DEFAULT_REVIEW_POINTS_RULE: ReviewPointsRule = {
  ratePercent: 5,
  maxPoints: 1_000,
  textOnlyBelowKrw: 10_000,
  minChars: 20,
};

export function reviewPoints(rule: ReviewPointsRule, paidKrw: number, withPhoto: boolean, bodyLength: number): number {
  const textQualifies = bodyLength >= rule.minChars;
  const eligible = textQualifies || (withPhoto && paidKrw >= rule.textOnlyBelowKrw);
  if (!eligible || paidKrw <= 0) return 0;
  return Math.min(Math.floor((paidKrw * rule.ratePercent) / 100), rule.maxPoints);
}

/** Params for the `pointsRule.*` copy keys: `{rate}`% of what you paid, up to `{max}`P. */
export function reviewRuleParams(rule: ReviewPointsRule = DEFAULT_REVIEW_POINTS_RULE): { rate: number; max: string } {
  return { rate: rule.ratePercent, max: rule.maxPoints.toLocaleString("en-US") };
}
