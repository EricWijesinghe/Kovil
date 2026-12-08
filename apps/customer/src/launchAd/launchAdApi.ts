import { API_BASE_URL } from "../api/config";
import { LAUNCH_TIMEOUT_MS, type LaunchQuery, type LaunchResponse, isSafeCreative, launchPath } from "./launchAdLogic";

/** Resolves to one safe creative, or null on 204, error, or timeout. Never throws, so startup never waits on ads. */
export async function fetchLaunchAd(
  query: LaunchQuery,
  timeoutMs: number = LAUNCH_TIMEOUT_MS,
): Promise<LaunchResponse | null> {
  if (!API_BASE_URL) return null;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(`${API_BASE_URL}${launchPath(query)}`, {
      headers: { Accept: "application/json" },
      signal: controller.signal,
    });
    if (res.status !== 200) return null;
    const ad = (await res.json()) as LaunchResponse;
    return isSafeCreative(ad) ? ad : null;
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

/** Fire-and-forget. A lost event is acceptable; the ad must never block on it. */
export function recordLaunchEvent(adId: string, deviceId: string, kind: "IMPRESSION" | "CLICK" | "SKIP" | "CLOSE"): void {
  if (!API_BASE_URL) return;
  void fetch(`${API_BASE_URL}/v1/ads/launch/events`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ adId, deviceId, kind }),
  }).catch(() => undefined);
}
