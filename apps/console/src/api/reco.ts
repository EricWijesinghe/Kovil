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

/** A home feed tile as the preview shows it (public /v1/feed/home, saved weights). */
export interface RecoPreviewItem {
  id: string;
  title: string;
  thumbnailUrl: string | null;
  source: "RANKED" | "EXPLORATION";
}

export const PREVIEW_LIMIT = 6;

export const createRecoAdminApi = (api: ApiClient) => ({
  get: () => api.get<RecoWeightsView>("/v1/admin/reco/weights"),
  save: (body: RecoWeightsView) => api.send<RecoWeightsView>("PUT", "/v1/admin/reco/weights", body),
  preview: () =>
    api.get<{ items: RecoPreviewItem[] }>("/v1/feed/home", { limit: String(PREVIEW_LIMIT) }).then((page) => page.items),
});

export type RecoAdminApi = ReturnType<typeof createRecoAdminApi>;
