import { createLiveClient } from "@kovil/config/live-client";
import type { EventSourceLike, LiveClient } from "@kovil/config/live-client";
import { API_BASE_URL } from "../api/config";

/**
 * Customer app live config. React Native has no EventSource by default, so this runs on polling
 * (30 s, ETag) and upgrades to SSE only where EventSource exists.
 */
export function createAppLiveClient(): LiveClient {
  const hasEventSource = typeof EventSource !== "undefined";
  return createLiveClient({
    baseUrl: API_BASE_URL,
    audience: "customer",
    createEventSource: hasEventSource
      ? (url) => new EventSource(url) as unknown as EventSourceLike
      : null,
  });
}

/** Shared instance for one-off reads (checkout). Not started: callers refresh() before reading. */
export const appLive: LiveClient = createAppLiveClient();
