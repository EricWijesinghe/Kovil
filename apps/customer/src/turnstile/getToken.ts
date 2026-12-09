import { WEB_ORIGIN } from "../share/shareUrl";
import { awaitToken, parseBridgeMessage, TOKEN_TIMEOUT_MS, turnstileFailed } from "./token";

/**
 * Native (iOS/Android): no Turnstile widget in React Native, so TurnstileHost opens the bridge page on
 * kovilstyle.com in a WebView (the widget's hostname must match) and relays its postMessage here.
 */
export interface BridgeRequest {
  readonly url: string;
  readonly origin: string;
  readonly onMessage: (data: string) => void;
  readonly fail: (reason: string) => void;
}

let current: BridgeRequest | null = null;
const listeners = new Set<() => void>();
const publish = (next: BridgeRequest | null) => {
  current = next;
  listeners.forEach((l) => l());
};

export const bridge = {
  get: (): BridgeRequest | null => current,
  subscribe: (listener: () => void): (() => void) => {
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
};

// The page has no copy of its own; the widget localizes itself from the device language.
const BRIDGE_PATH = "/en/turnstile";

/** The bridge page reads the site key from public config itself; the caller has already checked one is set. */
export function getTurnstileToken(_siteKey: string): Promise<string> {
  if (!WEB_ORIGIN) return Promise.reject(turnstileFailed("bridge_unconfigured"));
  current?.fail("superseded");
  return awaitToken((settle) => {
    const req: BridgeRequest = {
      url: `${WEB_ORIGIN}${BRIDGE_PATH}`,
      origin: WEB_ORIGIN,
      onMessage: (data) => {
        const result = parseBridgeMessage(data);
        if (result) settle(result);
      },
      fail: (reason) => settle({ error: reason }),
    };
    publish(req);
    return () => {
      if (current === req) publish(null);
    };
  }, TOKEN_TIMEOUT_MS);
}
