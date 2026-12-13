import { appLive } from "../config/live";
import { getTurnstileToken } from "./getToken";
import { guarded } from "./token";

export { getTurnstileToken } from "./getToken";
export { TurnstileHost } from "./TurnstileHost";

/** Public site key from GET /v1/config/public (top-level turnstileSiteKey; null when unset). */
async function loadSiteKey(): Promise<string | null | undefined> {
  // A failed refresh falls back to the last snapshot; none at all blocks the request in guarded().
  await appLive.refresh().catch(() => undefined);
  return appLive.getSnapshot()?.turnstileSiteKey;
}

/** The one helper every bot-checked auth call goes through: a fresh token per request, no site key means no request. */
export function withTurnstile<T>(call: (turnstileToken: string) => Promise<T>): Promise<T> {
  return guarded({ siteKey: loadSiteKey, getToken: getTurnstileToken }, call);
}
