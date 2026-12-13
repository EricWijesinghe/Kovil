import type { RefreshVault } from "./refreshVault";

// Staff access token lives only in memory (ADR-010). The refresh token is delivered in the body to the native client
// (X-Kovil-Client: native, a header browsers cannot send cross-origin) and kept in the OS keystore through
// `RefreshVault`: this device only, never in backups. No cookie is used, so no WebView or shared cookie jar can see it.

/** Sent on every Manager request: the server returns and accepts the staff refresh token in the body. */
export const NATIVE_CLIENT_HEADERS = { "X-Kovil-Client": "native" } as const;

/** ok: new access token. denied: no stored token or the server refused it (signed out). error: retryable. */
export type Renewal = "ok" | "denied" | "error";

export interface StaffSession {
  accessToken: string;
  refreshToken: string;
}

export interface TokenStore {
  get(): string | null;
  set(token: string | null): void;
  /** Stores a fresh session: access token in memory, refresh token in the vault. */
  begin(session: StaffSession): Promise<void>;
  /** Forgets both tokens. */
  end(): Promise<void>;
  /** Renews with the stored refresh token. Concurrent callers share one request. */
  renew(): Promise<Renewal>;
}

// Only the server's verdict on the refresh token signs out; a proxy 403 or a 400 must not wipe the keystore.
const REFUSED = 401;
const SAVE_ATTEMPTS = 3;

const parseSession = (body: unknown): StaffSession | null => {
  const b = body as { accessToken?: unknown; refreshToken?: unknown } | null;
  return typeof b?.accessToken === "string" && typeof b.refreshToken === "string"
    ? { accessToken: b.accessToken, refreshToken: b.refreshToken }
    : null;
};

export function createTokenStore(apiBase: string, fetchFn: typeof fetch, vault: RefreshVault): TokenStore {
  let token: string | null = null;
  let pending: Promise<Renewal> | null = null;
  // Bumped by begin/end: a renewal that started under an older session must not resurrect it after sign-out.
  let generation = 0;

  const end = async () => {
    generation += 1;
    token = null;
    await vault.clear();
  };

  const saveRotated = async (refreshToken: string): Promise<boolean> => {
    for (let i = 0; i < SAVE_ATTEMPTS; i += 1) {
      try {
        await vault.save(refreshToken);
        return true;
      } catch {
        // retried below; the token itself is never logged
      }
    }
    return false;
  };

  const request = async (): Promise<Renewal> => {
    const started = generation;
    let refreshToken: string | null;
    let res: Response;
    try {
      refreshToken = await vault.load();
      if (!refreshToken) {
        token = null;
        return "denied";
      }
      res = await fetchFn(`${apiBase}/v1/admin/auth/refresh`, {
        method: "POST",
        credentials: "omit",
        headers: { Accept: "application/json", "Content-Type": "application/json", ...NATIVE_CLIENT_HEADERS },
        body: JSON.stringify({ refreshToken }),
      });
    } catch {
      return "error";
    }
    if (started !== generation) return "denied";
    if (res.status === REFUSED) {
      await end().catch(() => undefined);
      return "denied";
    }
    if (!res.ok) return "error";
    const session = parseSession(await res.json().catch(() => null));
    if (!session || started !== generation) return started === generation ? "error" : "denied";
    // The old refresh token is spent server-side. If the rotated one cannot be stored, retrying with the spent one
    // would only trip reuse detection, so end the session cleanly instead.
    if (!(await saveRotated(session.refreshToken))) {
      await end().catch(() => undefined);
      return "denied";
    }
    if (started !== generation) {
      await vault.clear().catch(() => undefined);
      return "denied";
    }
    token = session.accessToken;
    return "ok";
  };

  return {
    get: () => token,
    set: (next) => {
      token = next;
    },
    begin: async (session) => {
      generation += 1;
      await vault.save(session.refreshToken);
      token = session.accessToken;
    },
    end,
    renew: () => {
      pending ??= request().finally(() => {
        pending = null;
      });
      return pending;
    },
  };
}
