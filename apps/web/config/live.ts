import { createLiveClient } from "@kovil/config/live-client";
import type { EventSourceLike, LiveClient } from "@kovil/config/live-client";

/** Customer web live config client. Pass the API origin from the app's env, never a literal. */
export function createWebLiveClient(apiBaseUrl: string): LiveClient {
  const hasEventSource = typeof EventSource !== "undefined";
  return createLiveClient({
    baseUrl: apiBaseUrl.replace(/\/$/, ""),
    audience: "customer",
    createEventSource: hasEventSource
      ? (url) => new EventSource(url, { withCredentials: false }) as unknown as EventSourceLike
      : null,
  });
}
