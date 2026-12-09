import { apiRequest } from "./client";
import { USE_MOCK } from "./config";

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
  USE_MOCK
    ? Promise.resolve<StyleSurveyStatus>({ completed: false, answers: null, skipped: false })
    : apiRequest<StyleSurveyStatus>("/v1/me/style-survey", { token });

export const submitStyleSurvey = (token: string, body: StyleSurveyAnswers) =>
  USE_MOCK
    ? Promise.resolve<StyleSurveySubmitResult>({ couponIssued: true })
    : apiRequest<StyleSurveySubmitResult>("/v1/me/style-survey", { method: "POST", token, body });

export const skipStyleSurvey = (token: string) =>
  USE_MOCK
    ? Promise.resolve<void>(undefined)
    : apiRequest<void>("/v1/me/style-survey/skip", { method: "POST", token });
