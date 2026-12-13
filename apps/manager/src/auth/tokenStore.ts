// Staff access token lives only in memory (ADR-010). The refresh token is the HttpOnly `kovil_staff_rt` cookie the
// server sets on sign-in; React Native's native HTTP stack (NSURLSession / OkHttp) keeps it in the app's sandboxed
// cookie store, so app code never reads or stores it. Renewal posts to /v1/admin/auth/refresh like the console.
// Invariant: no WebView opens while signed in (Android WebViews share that cookie jar; incognito could clear it).

/** ok: new access token. denied: the server refused the refresh cookie (signed out). error: network or 5xx, retryable. */
export type Renewal = "ok" | "denied" | "error";

export interface TokenStore {
  get(): string | null;
  set(token: string | null): void;
  /** Renews from the refresh cookie. Concurrent callers share one request. */
  renew(): Promise<Renewal>;
}

const DENIED = new Set([400, 401, 403]);

export function createTokenStore(apiBase: string, fetchFn: typeof fetch): TokenStore {
  let token: string | null = null;
  let pending: Promise<Renewal> | null = null;

  const request = async (): Promise<Renewal> => {
    let res: Response;
    try {
      res = await fetchFn(`${apiBase}/v1/admin/auth/refresh`, {
        method: "POST",
        credentials: "include",
        headers: { Accept: "application/json" },
      });
    } catch {
      return "error";
    }
    if (DENIED.has(res.status)) {
      token = null;
      return "denied";
    }
    if (!res.ok) return "error";
    const body = (await res.json().catch(() => null)) as { accessToken?: unknown } | null;
    if (typeof body?.accessToken !== "string") return "error";
    token = body.accessToken;
    return "ok";
  };

  return {
    get: () => token,
    set: (next) => {
      token = next;
    },
    renew: () => {
      pending ??= request().finally(() => {
        pending = null;
      });
      return pending;
    },
  };
}
