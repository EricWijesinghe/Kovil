import { apiRequest } from "./client";

// Shapes follow the survey module (GET/POST /v1/me/style-survey, POST /v1/me/style-survey/skip).
export interface StyleSurveyAnswers {
  styles: string[];
  categories: string[];
  sizeSystem: string | null;
  size: string | null;
  budgetMinKrw: number | null;
  budgetMaxKrw: number | null;
}

export interface StyleSurveyStatus {
  completed: boolean;
  answers: StyleSurveyAnswers | null;
  /** True once the member chose Skip; the Home and My card stays until the survey is completed. */
  skipped: boolean;
}

export interface StyleSurveySubmitResult {
  /** True only on the first completion, when the welcome coupon was added to the wallet. */
  couponIssued: boolean;
}

export const getStyleSurvey = (token: string) =>
  apiRequest<StyleSurveyStatus>("/v1/me/style-survey", { token });

export const submitStyleSurvey = (token: string, body: StyleSurveyAnswers) =>
  apiRequest<StyleSurveySubmitResult>("/v1/me/style-survey", { method: "POST", token, body });

export const skipStyleSurvey = (token: string) =>
  apiRequest<void>("/v1/me/style-survey/skip", { method: "POST", token });
