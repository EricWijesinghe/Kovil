import type { ApiClient } from "./client";

// Backend: AdminRecoController, GET/PUT /v1/admin/reco/weights (A-24). Weights must sum to 1.
export interface RecoWeightsView {
  preference: number;
  season: number;
  recency: number;
  popularity: number;
  exploreEvery: number;
  newExposureDays: number;
}

export const createRecoAdminApi = (api: ApiClient) => ({
  get: () => api.get<RecoWeightsView>("/v1/admin/reco/weights"),
  save: (body: RecoWeightsView) => api.send<RecoWeightsView>("PUT", "/v1/admin/reco/weights", body),
});

export type RecoAdminApi = ReturnType<typeof createRecoAdminApi>;
