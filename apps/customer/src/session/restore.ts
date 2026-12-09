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
