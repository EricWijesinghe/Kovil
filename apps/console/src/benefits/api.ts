import { createApiClient } from "../api/client";
import { env } from "../api/instance";

/** This month's (Seoul) benefit cost next to commission revenue, and translation cost. KRW. */
export interface BenefitsSummary {
  month: string;
  couponCostKrw: number;
  pointsCostKrw: number;
  commissionRevenueKrw: number;
  translatedChars: number;
  translationUnitPriceKrwPer1k: number;
  translationCostKrw: number;
}

const client = createApiClient(env, navigator.language);

export const BENEFITS_QUERY_KEY = ["benefits", "summary"] as const;

export const fetchBenefitsSummary = () => client.get<BenefitsSummary>("/v1/admin/benefits/summary");
