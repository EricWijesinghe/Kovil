import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { refreshSession } from "../api/auth";
import { ApiError } from "../api/client";
import type { Me, Role, Session } from "../api/types";
import { refreshStore } from "./refreshStore";
import { refreshNow, restoreSession } from "./restore";

interface SessionApi {
  me: Me | null;
  token: string | undefined;
  hasRole: (role: Role) => boolean;
  start: (session: Session) => void;
  end: () => void;
  /** Re-issues the session so server-side role changes (seller approval) show up. Resolves null on failure. */
  refresh: () => Promise<Session | null>;
  setName: (name: string) => void;
  setNationality: (code: string | null) => void;
}

const SessionCtx = createContext<SessionApi | null>(null);

/** Signed-in user in memory; the refresh token persists (P0-8) so a reload restores the session. */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(null);
  // Wait for the stored token before routes can redirect guests.
  const [ready, setReady] = useState(false);

  useEffect(() => {
    if (ready) return;
    let alive = true;
    void restoreSession(refreshStore, refreshSession, (e) => e instanceof ApiError && e.status === 401)
      .then((restored) => {
        if (alive && restored) setSession(restored);
      })
      .finally(() => {
        if (alive) setReady(true);
      });
    return () => {
      alive = false;
    };
  }, [ready]);

  const start = useCallback((s: Session) => {
    setSession(s);
    if (s.refreshToken) void refreshStore.save(s.refreshToken);
  }, []);
  const end = useCallback(() => {
    setSession(null);
    void refreshStore.clear();
  }, []);
  const refresh = useCallback(async (): Promise<Session | null> => {
    try {
      const next = await refreshNow(refreshStore, refreshSession);
      setSession(next);
      return next;
    } catch {
      // The caller shows the failure and offers a retry; the current session stays as it was.
      return null;
    }
  }, []);
  const setName = useCallback((name: string) => setSession((s) => (s ? { ...s, me: { ...s.me, name } } : s)), []);
  const setNationality = useCallback(
    (nationality: string | null) => setSession((s) => (s ? { ...s, me: { ...s.me, nationality } } : s)),
    [],
  );
  const value = useMemo<SessionApi>(() => ({
    me: session?.me ?? null,
    token: session?.accessToken,
    hasRole: (role) => session?.me.roles.includes(role) ?? false,
    start,
    end,
    refresh,
    setName,
    setNationality,
  }), [session, start, end, refresh, setName, setNationality]);
  if (!ready) return null;
  return <SessionCtx.Provider value={value}>{children}</SessionCtx.Provider>;
}

export function useSession(): SessionApi {
  const ctx = useContext(SessionCtx);
  if (!ctx) throw new Error("useSession must be used inside SessionProvider");
  return ctx;
}
