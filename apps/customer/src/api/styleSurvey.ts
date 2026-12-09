import { apiRequest } from "./client";
import { USE_MOCK } from "./config";

// Shapes follow the survey module (GET/POST /v1/me/style-survey).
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
}

export interface StyleSurveySubmitResult {
  /** True only on the first completion, when the welcome coupon was added to the wallet. */
  couponIssued: boolean;
}

export const getStyleSurvey = (token: string) =>
  USE_MOCK
    ? Promise.resolve<StyleSurveyStatus>({ completed: false, answers: null })
    : apiRequest<StyleSurveyStatus>("/v1/me/style-survey", { token });

export const submitStyleSurvey = (token: string, body: StyleSurveyAnswers) =>
  USE_MOCK
    ? Promise.resolve<StyleSurveySubmitResult>({ couponIssued: true })
    : apiRequest<StyleSurveySubmitResult>("/v1/me/style-survey", { method: "POST", token, body });
