import { apiRequest } from "../api/client";
import { type BannerCreative, toBanner, type ServeResponse } from "./banner";

export type AdEventKind = "IMPRESSION" | "CLICK";

export async function fetchHomeBanner(locale: string, anonId: string): Promise<BannerCreative | null> {
  const q = new URLSearchParams({ placement: "HOME_BANNER", locale, anonId });
  return toBanner(await apiRequest<ServeResponse | undefined>(`/v1/ads/serve?${q}`));
}

export function recordAdEvent(serveId: string, kind: AdEventKind): Promise<void> {
  return apiRequest<void>("/v1/ads/events", { method: "POST", body: { serveId, kind } });
}
