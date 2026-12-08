import type { ApiClient } from "./client";

/** Mirrors RecoSettingsDtos.Settings. Weights w1..w4 sum to exactly 1. */
export interface RecoSettings {
  wPreference: number;
  wSeason: number;
  wNewest: number;
  wPopularity: number;
  exploreRatio: number;
  newProductDays: number;
  sameSellerConsecutive: number;
  popularityCapPct: number;
}

/** Recommendation settings (A-24). The server enforces reco:admin:read and reco:admin:write. */
export const createRecoApi = (client: ApiClient) => ({
  current: () => client.get<RecoSettings>("/v1/admin/reco/settings"),
  save: (settings: RecoSettings) => client.send<RecoSettings>("PUT", "/v1/admin/reco/settings", settings),
});
