import { ApiError } from "../api/errors";

/** Long enough for a managed-mode interactive challenge; the user can always retry. */
export const TOKEN_TIMEOUT_MS = 120_000;

export type TokenResult = { token: string } | { error: string };
export type Settle = (result: TokenResult) => void;

/** Same code the backend sends, so the form shows one localized message for every bot-check failure. */
export const turnstileFailed = (detail: string): ApiError => new ApiError(0, "TURNSTILE_FAILED", detail);

/**
 * Bridge contract (apps/web /<locale>/turnstile): the page posts JSON `{type:"turnstile", token}` on
 * success or `{type:"turnstile", error}` on failure. Anything else is ignored.
 */
export function parseBridgeMessage(data: string): TokenResult | null {
  let msg: unknown;
  try {
    msg = JSON.parse(data);
  } catch {
    return null;
  }
  if (typeof msg !== "object" || msg === null || (msg as { type?: unknown }).type !== "turnstile")
    return null;
  const { token, error } = msg as { token?: unknown; error?: unknown };
  if (typeof token === "string" && token.length > 0) return { token };
  if (typeof error === "string" && error.length > 0) return { error };
  return null;
}

/**
 * Runs one challenge: `start` shows the widget and returns its cleanup. The first result wins, later
 * results are dropped, and the widget is torn down exactly once (token, error or timeout).
 */
export function awaitToken(start: (settle: Settle) => () => void, timeoutMs: number): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    let done = false;
    let cleanup: (() => void) | undefined;
    const settle: Settle = (result) => {
      if (done) return;
      done = true;
      clearTimeout(timer);
      cleanup?.();
      if ("token" in result) resolve(result.token);
      else reject(turnstileFailed(result.error));
    };
    const timer = setTimeout(() => settle({ error: "timeout" }), timeoutMs);
    const teardown = start(settle);
    if (done) teardown();
    else cleanup = teardown;
  });
}

export interface GuardDeps {
  siteKey: () => Promise<string | null | undefined>;
  getToken: (siteKey: string) => Promise<string>;
}

/** Every guarded request gets its own fresh token (tokens are single-use). Without a site key, nothing is sent. */
export async function guarded<T>(deps: GuardDeps, call: (turnstileToken: string) => Promise<T>): Promise<T> {
  const key = await deps.siteKey().catch(() => {
    throw turnstileFailed("config_unavailable");
  });
  if (typeof key !== "string" || key.trim() === "") throw turnstileFailed("site_key_missing");
  const token = await deps.getToken(key.trim());
  return call(token);
}
