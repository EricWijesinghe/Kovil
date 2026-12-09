export type SurveyBandKind = "guest" | "survey";

/** Guests see the sign-up coupon band; members see the survey band until the survey is completed. */
export function surveyBandKind(token: string | null | undefined, completed: boolean | undefined): SurveyBandKind | null {
  if (!token) return "guest";
  return completed === false ? "survey" : null;
}
