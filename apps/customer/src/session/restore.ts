import type { Session } from "../api/types";

/** Storage port for the refresh token: localStorage on web, SecureStore on native (P0-8). */
export interface RefreshStore {
  load: () => Promise<string | null>;
  save: (token: string) => Promise<void>;
  clear: () => Promise<void>;
}

/**
 * Rotates the stored refresh token on app start. Resolves null when signed out.
 * A token the server rejects (isRejected) is cleared; any other failure keeps it so the next launch can retry.
 */
export async function restoreSession(
  store: RefreshStore,
  refresh: (token: string) => Promise<Session>,
  isRejected: (e: unknown) => boolean,
): Promise<Session | null> {
  const stored = await store.load();
  if (stored === null) return null;
  try {
    const next = await refresh(stored);
    if (next.refreshToken) await store.save(next.refreshToken);
    return next;
  } catch (e) {
    if (isRejected(e)) await store.clear();
    return null;
  }
}

/**
 * Re-issues the session now so role changes reach the client (an approved seller application adds SELLER).
 * Uses the stored token when there is one; otherwise the server falls back to its refresh cookie. Throws on failure.
 */
export async function refreshNow(store: RefreshStore, refresh: (token?: string) => Promise<Session>): Promise<Session> {
  const stored = await store.load();
  const next = await refresh(stored ?? undefined);
  if (next.refreshToken) await store.save(next.refreshToken);
  return next;
}
