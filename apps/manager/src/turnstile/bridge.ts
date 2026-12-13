import { WEB_ORIGIN } from "../config/env";
import { awaitToken, parseBridgeMessage, TOKEN_TIMEOUT_MS, turnstileFailed } from "./token";

/**
 * No Turnstile widget exists in React Native, so TurnstileHost opens the shared bridge page on the KOVIL web origin in a
 * WebView (the widget's hostname must match) and relays its postMessage here. Same contract as apps/customer.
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
    return () => {
      listeners.delete(listener);
    };
  },
};

const BRIDGE_PATH = "/en/turnstile";

/** One fresh single-use token per guarded call (the staff challenge). */
export function getTurnstileToken(origin: string = WEB_ORIGIN): Promise<string> {
  if (!origin) return Promise.reject(turnstileFailed("bridge_unconfigured"));
  current?.fail("superseded");
  return awaitToken((settle) => {
    const req: BridgeRequest = {
      url: `${origin}${BRIDGE_PATH}`,
      origin,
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
