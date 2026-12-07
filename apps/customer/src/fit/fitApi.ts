import { apiRequest } from "../api/client";

/** Mirrors docs/openapi-pending/fit-profile.yaml (FitProfileRequest / FitProfile / SizeRecommendation). */
export type BodyShape = "SLIM" | "AVERAGE" | "ATHLETIC" | "CURVY" | "PLUS";
export type RecommendationBasis = "USUAL_SIZE" | "CHART_MIDPOINT" | "NO_DATA";

export interface FitProfileRequest {
  bodyOptIn: boolean;
  heightCm: number | null;
  weightKg: number | null;
  bodyShape: BodyShape | null;
  /** Category slug to size label. */
  usualSizes: Record<string, string>;
}

export interface FitProfile {
  bodyOptIn: boolean;
  heightCm: number | null;
  weightKg: number | null;
  bodyShape: BodyShape | null;
  usualSizes: Record<string, string>;
}

export interface SizeRecommendation {
  size: string | null;
  confidencePercent: number | null;
  sampleSize: number;
  basis: RecommendationBasis;
}

export const getFitProfile = (token: string) => apiRequest<FitProfile>("/v1/me/fit-profile", { token });

export const saveFitProfile = (token: string, body: FitProfileRequest) =>
  apiRequest<FitProfile>("/v1/me/fit-profile", { method: "PUT", token, body });

export const deleteFitProfile = (token: string) =>
  apiRequest<void>("/v1/me/fit-profile", { method: "DELETE", token });

export const getSizeRecommendation = (token: string, productId: string, locale?: string) =>
  apiRequest<SizeRecommendation>(`/v1/products/${encodeURIComponent(productId)}/size-recommendation`, {
    token,
    locale,
  });
