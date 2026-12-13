import { apiRequest } from "./client";

// Shapes follow the survey module (GET/POST /v1/me/style-survey, POST /v1/me/style-survey/skip).
export interface StyleSurveyAnswers {
  styles: string[];
  categories: string[];
  sizeSystem: string | null;
  size: string | null;
  budgetMinKrw: number | null;
  budgetMaxKrw: number | null;
  /** Pants waist in the size system (c-quiz-3); null when skipped. */
  waist: string | null;
  /** Optional height in cm. */
  heightCm: number | null;
}

export interface StyleSurveyStatus {
  completed: boolean;
  answers: StyleSurveyAnswers | null;
  /** True once the member chose Skip; Home and My keep the quiz band until the survey is completed (C-14). */
  skipped: boolean;
}

export interface StyleSurveySubmitResult {
  /** True only on the first completion, when the welcome coupon was added to the wallet. */
  couponIssued: boolean;
}

export const getStyleSurvey = (token: string) =>
  apiRequest<StyleSurveyStatus>("/v1/me/style-survey", { token });

/** Records Skip on the quiz (C-14). */
export const skipStyleSurvey = (token: string) =>
  apiRequest<void>("/v1/me/style-survey/skip", { method: "POST", token });

export const submitStyleSurvey = (token: string, body: StyleSurveyAnswers) =>
  apiRequest<StyleSurveySubmitResult>("/v1/me/style-survey", { method: "POST", token, body });
